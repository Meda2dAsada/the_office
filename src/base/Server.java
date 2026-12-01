package base;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Servidor principal: coordina lo COMPARTIDO entre las dos simulaciones locales.
 * No tiene ventana ni escena propia; cada sede dibuja la suya.
 *
 * Responsabilidades:
 *  1. Estado global. La simulación global está ACTIVA solo si ambas sedes
 *     están conectadas y han anunciado READY. En cualquier otro caso cada sede
 *     es una simulación parcial independiente (WAITING).
 *  2. Traslado de agentes entre sedes (ver TransferRecord): preparar el destino
 *     sin activarlo, esperar confirmación, recibir la autorización del origen
 *     (que ya cerró su hilo) y ordenar la activación en el destino.
 *     Es idempotente por identificador de traslado: reintentar no crea otro agente.
 *
 * Sincronización: todo el estado vive bajo 'lock', y bajo él solo se hacen
 * operaciones no bloqueantes (mapas y send(), que únicamente encola).
 * La red real la hace el hilo escritor de cada conexión.
 */
public class Server {

    private enum State { REQUESTED, PREPARED, COMMITTED, ACTIVATED, ABORTED }

    private static final class TransferRecord {
        final String id;
        final Site from;
        final Site to;
        final List<String> payload;
        State state = State.REQUESTED;

        TransferRecord(String id, Site from, Site to, List<String> payload) {
            this.id = id;
            this.from = from;
            this.to = to;
            this.payload = payload;
        }
    }

    private final int port;

    private volatile ServerSocket serverSocket;
    private volatile boolean stopped = false;

    private final Object lock = new Object();
    private final Map<Site, ClientManager> sites = new EnumMap<>(Site.class);      // synchronized(lock)
    private final Set<Site> ready = EnumSet.noneOf(Site.class);                    // synchronized(lock)
    private final Map<String, TransferRecord> transfers = new LinkedHashMap<>();   // synchronized(lock)
    private boolean active = false;                                                // synchronized(lock)

    public static void main(String[] args) {
        int port = args.length == 0 ? 5000 : Integer.parseInt(args[0]);
        new Server(port).start();
    }

    public Server() {
        this(5000);
    }

    public Server(int port) {
        this.port = port;
    }

    // ------------------------------------------------------------ Conexiones

    /** Bucle de aceptación (bloqueante). Normalmente se ejecuta en su propio hilo. */
    public void start() {
        try (ServerSocket ss = new ServerSocket(port)) {
            serverSocket = ss;

            System.out.println("Servidor principal en el puerto " + port);

            while (!stopped && !ss.isClosed()) {
                try {
                    Socket socket = ss.accept();

                    // Se registra solo después de un handshake válido.
                    new ClientManager(socket, this).start();

                } catch (IOException e) {
                    if (stopped || ss.isClosed()) break;
                    System.out.println("Error aceptando conexión: " + e.getMessage());
                }
            }

        } catch (IOException e) {
            System.out.println("Servidor detenido: " + e.getMessage());
        }
    }

    public void stop() {
        stopped = true;

        ServerSocket ss = serverSocket;
        if (ss != null) {
            try {
                ss.close();
            } catch (IOException e) {
                // No hay nada que hacer.
            }
        }

        List<ClientManager> copy;
        synchronized (lock) {
            copy = new ArrayList<>(sites.values());
            sites.clear();
            ready.clear();
        }
        for (ClientManager manager : copy) {
            manager.close();
        }
    }

    public boolean isListening() {
        ServerSocket ss = serverSocket;
        return ss != null && !ss.isClosed();
    }

    /**
     * Registra la conexión de una sede. Si ya había otra de la misma sede se
     * reemplaza (la anterior puede ser una conexión caída que el servidor aún no detectó).
     * La sede nueva debe anunciar READY de nuevo.
     */
    void register(ClientManager manager) {
        synchronized (lock) {
            Site site = manager.getSite();

            ClientManager old = sites.put(site, manager);
            ready.remove(site);

            if (old != null && old != manager) {
                old.close();
            }

            updateGlobal();
            manager.send(globalMessage());   // la sede nueva siempre conoce el estado actual
        }
    }

    void unregister(ClientManager manager) {
        synchronized (lock) {
            Site site = manager.getSite();

            if (site != null && sites.get(site) == manager) {   // si fue reemplazada, no hay nada que hacer
                sites.remove(site);
                ready.remove(site);
                updateGlobal();
            }
        }
    }

    // ------------------------------------------------------------ Mensajes

    void handle(ClientManager origin, Message m) {
        synchronized (lock) {
            Site site = origin.getSite();

            if (sites.get(site) != origin) return;   // conexión reemplazada: se ignora

            switch (m.type()) {
                case Message.READY:
                    ready.add(site);
                    updateGlobal();
                    flushPending(site);
                    break;

                case Message.NOT_READY:
                    ready.remove(site);
                    updateGlobal();
                    break;

                case Message.T_REQUEST:   onRequest(site, m); break;
                case Message.T_PREPARED:  onPrepared(site, m); break;
                case Message.T_COMMIT:    onCommit(site, m); break;
                case Message.T_ACTIVATED: onActivated(site, m); break;
                case Message.T_ABORT:     onAbort(site, m); break;

                default:
                    error(site, "", "UNKNOWN_TYPE");
            }
        }
    }

    // ------------------------------------------------------------ Estado global

    private void updateGlobal() {
        boolean now = sites.size() == Site.values().length && ready.size() == Site.values().length;

        if (now != active) {
            active = now;
            System.out.println("Simulación global: " + (active ? "ACTIVA" : "en espera"));

            Message message = globalMessage();
            for (ClientManager manager : sites.values()) {
                manager.send(message);
            }
        }
    }

    private Message globalMessage() {
        return Message.of(Message.GLOBAL, active ? "ACTIVE" : "WAITING");
    }

    private boolean isReady(Site site) {
        return sites.containsKey(site) && ready.contains(site);
    }

    // ------------------------------------------------------------ Traslados

    // T_REQUEST|id|destino|datos... : el origen pide preparar al agente en el destino. Idempotente.
    private void onRequest(Site origin, Message m) {
        if (m.size() < 2) {
            error(origin, "", "BAD_REQUEST");
            return;
        }

        String id = m.field(0);
        Site to = Site.fromValue(m.field(1));

        if (id.isEmpty() || to == null || to == origin) {
            error(origin, id, "BAD_REQUEST");
            return;
        }

        TransferRecord r = transfers.get(id);

        if (r == null) {
            if (!active) {   // los traslados solo comienzan con la simulación global activa
                error(origin, id, "NOT_ACTIVE");
                return;
            }
            r = new TransferRecord(id, origin, to, new ArrayList<>(m.fieldsFrom(2)));
            transfers.put(id, r);

        } else if (r.from != origin || r.to != to) {
            error(origin, id, "CONFLICT");
            return;
        }

        // Reintento o primera vez: se responde según el estado vigente del mismo traslado.
        switch (r.state) {
            case REQUESTED:
                sendPrepare(r);
                break;
            case PREPARED:
                send(origin, Message.of(Message.T_PREPARED, id));
                break;
            case COMMITTED:
                sendState(r);
                if (isReady(r.to)) sendActivate(r);
                break;
            default:   // ACTIVATED o ABORTED
                sendState(r);
        }
    }

    // T_PREPARED|id : el destino confirma que el agente está preparado (sin activar).
    private void onPrepared(Site site, Message m) {
        TransferRecord r = recordFor(site, m, true);
        if (r == null) return;

        if (r.state == State.REQUESTED) {
            r.state = State.PREPARED;
        }
        if (r.state == State.PREPARED) {
            send(r.from, Message.of(Message.T_PREPARED, r.id));
        }
    }

    // T_COMMIT|id : el origen ya cerró su hilo y autoriza la continuación en el destino.
    private void onCommit(Site site, Message m) {
        TransferRecord r = recordFor(site, m, false);
        if (r == null) return;

        switch (r.state) {
            case REQUESTED:
                error(site, r.id, "NOT_PREPARED");
                break;
            case PREPARED:
                r.state = State.COMMITTED;
                sendState(r);
                if (isReady(r.to)) sendActivate(r);
                break;
            case COMMITTED:
                sendState(r);
                if (isReady(r.to)) sendActivate(r);
                break;
            default:
                sendState(r);
        }
    }

    // T_ACTIVATED|id : el destino activó su único hilo.
    private void onActivated(Site site, Message m) {
        TransferRecord r = recordFor(site, m, true);
        if (r == null) return;

        if (r.state == State.COMMITTED) {
            r.state = State.ACTIVATED;
        }
        if (r.state == State.ACTIVATED) {
            sendState(r);
        }
    }

    // T_ABORT|id : el origen cancela un traslado que aún no autorizó.
    private void onAbort(Site site, Message m) {
        TransferRecord r = recordFor(site, m, false);
        if (r == null) return;

        if (r.state == State.REQUESTED || r.state == State.PREPARED) {
            r.state = State.ABORTED;
            send(r.to, Message.of(Message.T_ABORT, r.id));
            sendState(r);
        } else if (r.state == State.ABORTED) {
            sendState(r);
        } else {
            error(site, r.id, "ALREADY_COMMITTED");
        }
    }

    /** Busca el traslado y comprueba que lo envía la sede que corresponde (destino o origen). */
    private TransferRecord recordFor(Site sender, Message m, boolean senderIsDestination) {
        if (m.size() < 1) {
            error(sender, "", "BAD_REQUEST");
            return null;
        }

        TransferRecord r = transfers.get(m.field(0));

        if (r == null) {
            error(sender, m.field(0), "UNKNOWN");
            return null;
        }
        if ((senderIsDestination ? r.to : r.from) != sender) {
            error(sender, r.id, "NOT_ALLOWED");
            return null;
        }
        return r;
    }

    /** Una sede acaba de estar lista: se le entrega lo que quedó pendiente para ella. */
    private void flushPending(Site site) {
        for (TransferRecord r : transfers.values()) {
            if (r.to != site) continue;

            if (r.state == State.REQUESTED) {
                sendPrepare(r);
            } else if (r.state == State.COMMITTED) {
                sendActivate(r);   // incluye los datos: sirve aunque el destino haya perdido lo preparado
            }
        }
    }

    private void sendPrepare(TransferRecord r) {
        if (isReady(r.to)) {
            send(r.to, transferMessage(Message.T_PREPARE, r));
        }
    }

    private void sendActivate(TransferRecord r) {
        send(r.to, transferMessage(Message.T_ACTIVATE, r));
    }

    private Message transferMessage(String type, TransferRecord r) {
        List<String> fields = new ArrayList<>();
        fields.add(r.id);
        fields.add(r.from.toString());
        fields.add(r.to.toString());
        fields.addAll(r.payload);
        return Message.of(type, fields);
    }

    private void sendState(TransferRecord r) {
        send(r.from, Message.of(Message.T_STATE, r.id, r.state.name()));
    }

    private void error(Site to, String reference, String reason) {
        send(to, Message.of(Message.ERROR, reference, reason));
    }

    private void send(Site site, Message message) {
        ClientManager manager = sites.get(site);
        if (manager != null) {
            manager.send(message);   // encola: no bloquea
        }
    }

    // ------------------------------------------------------------ Diagnóstico

    public boolean isGlobalActive() {
        synchronized (lock) {
            return active;
        }
    }

    public boolean isConnected(Site site) {
        synchronized (lock) {
            return sites.containsKey(site);
        }
    }

    /** Estado del traslado (REQUESTED, PREPARED, COMMITTED, ACTIVATED, ABORTED) o null si no existe. */
    public String getTransferState(String transferId) {
        synchronized (lock) {
            TransferRecord r = transfers.get(transferId);
            return r == null ? null : r.state.name();
        }
    }
}

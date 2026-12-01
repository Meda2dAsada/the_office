package base;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Conexión de una sede (OFFICE o STREET) con el servidor principal.
 *
 * Hilos:
 *   - hilo de conexión (connect()): conecta, lee mensajes y reconecta tras cada caída.
 *   - hilo escritor (uno por conexión, ver Connection): único que escribe en el socket.
 *   - hilos de los agentes: solo llaman a métodos no bloqueantes (beginTransfer, commit...)
 *     o esperan con wait() (awaitGlobalActive, awaitPrepared).
 *
 * Reconexión: el estado importante (READY y traslados sin terminar) se guarda aquí y se
 * reenvía al reconectar, de modo que nada se pierde en silencio. Todo es idempotente.
 */
public class Client {

    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int RECONNECT_DELAY_MS = 2000;

    private enum Incoming { PREPARED, ACTIVATED }

    private final String host;
    private final int port;
    private final Site site;
    private final SiteListener listener;

    // Protege: ready, globalActive, session y outgoing. También es el monitor de espera.
    // Bajo este candado solo hay operaciones no bloqueantes (send() solo encola).
    private final Object stateLock = new Object();
    private boolean ready = false;
    private boolean globalActive = false;
    private Connection session;                                           // null = sin conexión
    private final Map<String, OutgoingTransfer> outgoing = new LinkedHashMap<>();

    // Traslados que llegan a esta sede: evita preparar/activar dos veces el mismo ID.
    private final Map<String, Incoming> incoming = new ConcurrentHashMap<>();

    private volatile boolean stopped = false;
    private volatile Socket socket;
    private Thread connectionThread;   // synchronized(this)

    public Client(String host, int port, Site site, SiteListener listener) {
        this.host = host;
        this.port = port;
        this.site = Objects.requireNonNull(site, "site");
        this.listener = Objects.requireNonNull(listener, "listener");
    }

    public String getEstadoConexion() {
        if (stopped) return "Conexion detenida";
        return isConnected() ? "Conectado al servidor de Iker"
                : "Desconectado. Reintento en 2 segundos";
    }

    public Site getSite() {
        return site;
    }

    // ------------------------------------------------------------ Ciclo de vida

    /** Arranca connect() en un hilo propio. Si ya está activo, no hace nada. */
    public synchronized void start() {
        if (connectionThread != null && connectionThread.isAlive()) {
            if (!stopped) return;

            try {
                connectionThread.join(5000);   // tras stop(): el hilo anterior debe terminar primero
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }

        stopped = false;
        connectionThread = new Thread(this::connect, "client-connection-" + site);
        connectionThread.setDaemon(true);
        connectionThread.start();
    }

    /** Detiene la reconexión y cierra la conexión actual. */
    public void stop() {
        stopped = true;

        Socket current = socket;
        if (current != null) {
            closeQuietly(current);
        }

        Thread t;
        synchronized (this) {
            t = connectionThread;
        }
        if (t != null) {
            t.interrupt();
        }
    }

    /** Bucle bloqueante: conecta, atiende la sesión y reconecta. */
    public void connect() {
        while (!stopped && !Thread.currentThread().isInterrupted()) {
            Socket current = new Socket();
            socket = current;

            try {
                if (stopped) break;

                current.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
                System.out.println("[" + site + "] conectado a " + host + ":" + port);

                runSession(current);

                System.out.println("[" + site + "] desconectado");

            } catch (IOException e) {
                if (!stopped) {
                    System.out.println("[" + site + "] reintentando conexión con " + host + ":" + port + " en 2 s");
                }

            } finally {
                closeQuietly(current);
            }

            if (stopped) break;

            try {
                Thread.sleep(RECONNECT_DELAY_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private void runSession(Socket s) throws IOException {
        Connection connection = new Connection(s, "client-" + site);
        connection.startWriter();

        synchronized (stateLock) {
            connection.send(Message.of(Message.HELLO, site.toString()).toLine());

            if (ready) {
                connection.send(Message.of(Message.READY).toLine());
            }
            resendUnfinished(connection);

            session = connection;   // desde aquí, send() de otros hilos usa esta conexión
        }

        try {
            String line;

            while ((line = connection.readLine()) != null) {
                Message message = Message.parse(line);

                if (message == null) {
                    System.out.println("[" + site + "] mensaje inválido descartado: " + line);
                    continue;
                }

                try {
                    handle(message);
                } catch (RuntimeException e) {
                    System.out.println("[" + site + "] error procesando " + message.type() + ": " + e);   // no corta la sesión
                }
            }

        } finally {
            synchronized (stateLock) {
                if (session == connection) {
                    session = null;
                }
            }
            connection.close();

            // Sin conexión no se puede saber si la otra sede está activa: simulación parcial.
            setGlobalActive(false);
        }
    }

    // ------------------------------------------------------------ Estado de esta sede

    /**
     * Anuncia que la simulación LOCAL está lista para participar en la global (ventana creada,
     * recursos inicializados...). Se reenvía automáticamente al reconectar.
     */
    public void setReady(boolean value) {
        synchronized (stateLock) {
            ready = value;
            sendLocked(Message.of(value ? Message.READY : Message.NOT_READY));
        }
    }

    public boolean isConnected() {
        synchronized (stateLock) {
            return session != null;
        }
    }

    /** true solo si ambas sedes están conectadas y listas. */
    public boolean isGlobalActive() {
        synchronized (stateLock) {
            return globalActive;
        }
    }

    /** Espera a que la simulación global esté activa (sin ciclo ocupado). */
    public void awaitGlobalActive() throws InterruptedException {
        awaitGlobalActive(0);
    }

    /** Igual, con límite de tiempo (0 = sin límite). Devuelve el estado al terminar la espera. */
    public boolean awaitGlobalActive(long timeoutMs) throws InterruptedException {
        long deadline = timeoutMs > 0 ? System.currentTimeMillis() + timeoutMs : 0;

        synchronized (stateLock) {
            while (!globalActive) {
                if (timeoutMs > 0) {
                    long left = deadline - System.currentTimeMillis();
                    if (left <= 0) return false;
                    stateLock.wait(left);
                } else {
                    stateLock.wait();
                }
            }
            return true;
        }
    }

    private void setGlobalActive(boolean value) {
        synchronized (stateLock) {
            if (globalActive == value) return;
            globalActive = value;
            stateLock.notifyAll();

            if (value) {
                // Los traslados que el servidor pudo rechazar por estar inactivo se reintentan (mismo ID).
                for (OutgoingTransfer t : outgoing.values()) {
                    resendOne(t);
                }
            }
        }

        System.out.println("[" + site + "] simulación global: " + (value ? "ACTIVA" : "en espera"));
        listener.onGlobalState(value);   // fuera del candado
    }

    // ------------------------------------------------------------ Traslados: lado ORIGEN

    /**
     * Inicia el traslado de un agente a la otra sede. No bloquea y es idempotente por transferId.
     * La solicitud se envía en cuanto hay conexión y la simulación global está activa;
     * mientras tanto el traslado queda PENDING.
     */
    public OutgoingTransfer beginTransfer(String transferId, Site to, List<String> payload) {
        TransferData data = new TransferData(transferId, site, to, payload);

        synchronized (stateLock) {
            OutgoingTransfer existing = outgoing.get(transferId);
            if (existing != null) return existing;

            OutgoingTransfer transfer = new OutgoingTransfer(this, data);
            outgoing.put(transferId, transfer);
            resendOne(transfer);
            return transfer;
        }
    }

    boolean awaitPrepared(OutgoingTransfer t, long timeoutMs) throws InterruptedException {
        long deadline = timeoutMs > 0 ? System.currentTimeMillis() + timeoutMs : 0;

        synchronized (stateLock) {
            while (t.state == OutgoingTransfer.State.PENDING) {
                if (timeoutMs > 0) {
                    long left = deadline - System.currentTimeMillis();
                    if (left <= 0) return false;
                    stateLock.wait(left);
                } else {
                    stateLock.wait();
                }
            }

            if (t.state == OutgoingTransfer.State.ABORTED) {
                throw new IllegalStateException("Traslado cancelado: " + t.getData().getTransferId());
            }
            return true;
        }
    }

    void commit(OutgoingTransfer t) {
        synchronized (stateLock) {
            switch (t.state) {
                case PENDING:
                    throw new IllegalStateException("No se puede autorizar un traslado no preparado");
                case ABORTED:
                    throw new IllegalStateException("Traslado cancelado");
                case PREPARED:
                    t.state = OutgoingTransfer.State.COMMITTING;
                    sendLocked(Message.of(Message.T_COMMIT, t.getData().getTransferId()));
                    break;
                default:
                    // COMMITTING / COMMITTED / ACTIVATED: ya autorizado (idempotente)
            }
        }
    }

    void abort(OutgoingTransfer t) {
        synchronized (stateLock) {
            if (t.state == OutgoingTransfer.State.PENDING || t.state == OutgoingTransfer.State.PREPARED) {
                t.state = OutgoingTransfer.State.ABORTED;
                outgoing.remove(t.getData().getTransferId());
                sendLocked(Message.of(Message.T_ABORT, t.getData().getTransferId()));
                stateLock.notifyAll();
            }
        }
    }

    OutgoingTransfer.State stateOf(OutgoingTransfer t) {
        synchronized (stateLock) {
            return t.state;
        }
    }

    // Reenvío (bajo stateLock) ---------------------------------------------

    private void resendUnfinished(Connection connection) {
        for (OutgoingTransfer t : outgoing.values()) {
            sendTo(connection, requestOf(t));
            if (t.state == OutgoingTransfer.State.COMMITTING || t.state == OutgoingTransfer.State.COMMITTED) {
                sendTo(connection, Message.of(Message.T_COMMIT, t.getData().getTransferId()));
            }
        }
    }

    private void resendOne(OutgoingTransfer t) {
        sendLocked(requestOf(t));
        if (t.state == OutgoingTransfer.State.COMMITTING || t.state == OutgoingTransfer.State.COMMITTED) {
            sendLocked(Message.of(Message.T_COMMIT, t.getData().getTransferId()));
        }
    }

    private Message requestOf(OutgoingTransfer t) {
        TransferData d = t.getData();
        List<String> fields = new ArrayList<>();
        fields.add(d.getTransferId());
        fields.add(d.getTo().toString());
        fields.addAll(d.getPayload());
        return Message.of(Message.T_REQUEST, fields);
    }

    // ------------------------------------------------------------ Mensajes recibidos

    private void handle(Message m) {
        switch (m.type()) {
            case Message.GLOBAL:
                if (m.size() == 1) setGlobalActive("ACTIVE".equals(m.field(0)));
                break;

            case Message.T_PREPARE:   onPrepare(m); break;
            case Message.T_ACTIVATE:  onActivate(m); break;
            case Message.T_ABORT:     onAbortReceived(m); break;
            case Message.T_PREPARED:  onPreparedReceived(m); break;
            case Message.T_STATE:     onStateReceived(m); break;

            case Message.ERROR:
                // NOT_ACTIVE y NOT_PREPARED son transitorios: se reintentan solos
                // (al activarse la global / al llegar T_PREPARED). El resto solo se informa.
                System.out.println("[" + site + "] el servidor respondió error: " + m);
                break;

            default:
                System.out.println("[" + site + "] mensaje desconocido: " + m);
        }
    }

    private TransferData dataOf(Message m) {
        // id|origen|destino|datos...
        if (m.size() < 3) return null;

        Site from = Site.fromValue(m.field(1));
        Site to = Site.fromValue(m.field(2));
        if (from == null || to == null || from == to || to != site) return null;

        return new TransferData(m.field(0), from, to, m.fieldsFrom(3));
    }

    // Lado DESTINO: preparar sin activar.
    private void onPrepare(Message m) {
        TransferData data = dataOf(m);
        if (data == null) return;

        if (incoming.get(data.getTransferId()) == null) {
            listener.onTransferPrepare(data);                 // si lanza, no se confirma
            incoming.put(data.getTransferId(), Incoming.PREPARED);
        }
        send(Message.of(Message.T_PREPARED, data.getTransferId()));   // también ante reenvíos
    }

    // Lado DESTINO: activar UN solo hilo.
    private void onActivate(Message m) {
        TransferData data = dataOf(m);
        if (data == null) return;

        String id = data.getTransferId();
        Incoming state = incoming.get(id);

        if (state == null) {
            // El destino perdió lo preparado (p. ej. se reinició): el servidor reenvía los datos y se recupera aquí.
            listener.onTransferPrepare(data);
            incoming.put(id, Incoming.PREPARED);
            state = Incoming.PREPARED;
        }

        if (state == Incoming.PREPARED) {
            listener.onTransferActivate(data);
            incoming.put(id, Incoming.ACTIVATED);
        }
        send(Message.of(Message.T_ACTIVATED, id));
    }

    private void onAbortReceived(Message m) {
        if (m.size() < 1) return;

        String id = m.field(0);

        if (incoming.get(id) == Incoming.PREPARED) {   // un traslado ya activado no se puede deshacer
            incoming.remove(id);
            listener.onTransferAbort(id);
        }
    }

    // Lado ORIGEN: el destino confirmó.
    private void onPreparedReceived(Message m) {
        if (m.size() < 1) return;

        synchronized (stateLock) {
            OutgoingTransfer t = outgoing.get(m.field(0));
            if (t == null) return;

            if (t.state == OutgoingTransfer.State.PENDING) {
                t.state = OutgoingTransfer.State.PREPARED;
                stateLock.notifyAll();

            } else if (t.state == OutgoingTransfer.State.COMMITTING) {
                // El servidor pudo haber perdido el registro: se repite la autorización.
                sendLocked(Message.of(Message.T_COMMIT, t.getData().getTransferId()));
            }
        }
    }

    // Lado ORIGEN: estado informado por el servidor.
    private void onStateReceived(Message m) {
        if (m.size() < 2) return;

        synchronized (stateLock) {
            OutgoingTransfer t = outgoing.get(m.field(0));
            if (t == null) return;

            switch (m.field(1)) {
                case "COMMITTED":
                    if (t.state == OutgoingTransfer.State.COMMITTING) {
                        t.state = OutgoingTransfer.State.COMMITTED;
                    }
                    break;
                case "ACTIVATED":
                    t.state = OutgoingTransfer.State.ACTIVATED;
                    outgoing.remove(m.field(0));   // terminado: ya no hay nada que reintentar
                    break;
                case "ABORTED":
                    t.state = OutgoingTransfer.State.ABORTED;
                    outgoing.remove(m.field(0));
                    break;
                case "PREPARED":
                    if (t.state == OutgoingTransfer.State.PENDING) {
                        t.state = OutgoingTransfer.State.PREPARED;
                    }
                    break;
                default:
                    break;
            }
            stateLock.notifyAll();
        }
    }

    // ------------------------------------------------------------ Envío

    private void send(Message message) {
        synchronized (stateLock) {
            sendLocked(message);
        }
    }

    // Solo encola; si no hay conexión se descarta, porque el estado se reenvía al reconectar.
    private void sendLocked(Message message) {
        if (session != null) {
            session.send(message.toLine());
        }
    }

    private static void sendTo(Connection connection, Message message) {
        connection.send(message.toLine());
    }

    private static void closeQuietly(Socket s) {
        try {
            s.close();
        } catch (IOException e) {
            // No hay nada que hacer.
        }
    }
}

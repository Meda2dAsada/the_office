package base;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Servidor de la matriz. También es el SpritePublisher de los agentes de la matriz.
 *
 * Mantiene el estado vigente de la escena (último Sprite por index) y la lista
 * de clientes, ambos bajo el mismo candado 'lock'. Bajo ese candado SOLO se hacen
 * operaciones no bloqueantes (mapas, invokeLater, offer() a colas), por lo que:
 *   - cada actualización queda en el mismo orden en el estado, en la ventana y
 *     en la cola de cada cliente;
 *   - un cliente nuevo recibe snapshot + actualizaciones posteriores sin huecos
 *     ni reordenamientos;
 *   - un cliente lento no retiene el candado (la escritura de red la hace el
 *     hilo escritor de cada ClientManager, fuera de aquí).
 */
public class Server implements SpritePublisher {

    private final int port;
    private final Window window;

    private volatile ServerSocket serverSocket;
    private volatile boolean stopped = false;

    private final Object lock = new Object();
    private final List<ClientManager> clients = new ArrayList<>();          // synchronized(lock)
    private final Map<Integer, Sprite> state = new LinkedHashMap<>();       // synchronized(lock)

    public Server(Window window) {
        this(5000, window);
    }

    public Server(int port, Window window) {
        this.port = port;
        this.window = window;
    }

    // ------------------------------------------------------------ Conexiones

    /** Bucle de aceptación (bloqueante). Normalmente se ejecuta en su propio hilo. */
    public void start() {
        try (ServerSocket ss = new ServerSocket(port)) {
            serverSocket = ss;

            System.out.println("Server running on port " + port);

            while (!stopped && !ss.isClosed()) {
                try {
                    Socket clientSocket = ss.accept();

                    // El ClientManager se registra solo después de un handshake válido.
                    new ClientManager(clientSocket, this).start();

                } catch (IOException e) {
                    if (stopped || ss.isClosed()) break;
                    System.out.println("Error aceptando conexión: " + e.getMessage());
                }
            }

        } catch (IOException e) {
            System.out.println("Server stopped: " + e.getMessage());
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
            copy = new ArrayList<>(clients);
            clients.clear();
        }
        for (ClientManager client : copy) {
            client.close();   // fuera del candado
        }
    }

    public boolean isListening() {
        ServerSocket ss = serverSocket;
        return ss != null && !ss.isClosed();
    }

    /**
     * Encola la escena actual para el cliente nuevo y lo agrega a la lista, en
     * una sola sección crítica. Cualquier actualización posterior ya lo
     * encontrará registrado y quedará detrás del snapshot en su cola.
     */
    void register(ClientManager manager) {
        synchronized (lock) {
            for (Sprite sprite : state.values()) {
                if (!manager.send(Sprite.toSubmissionFormat(sprite))) {
                    return;   // el cliente se cerró (cola llena); no se registra
                }
            }
            clients.add(manager);
        }
    }

    public void removeClient(ClientManager manager) {
        synchronized (lock) {
            clients.remove(manager);
        }
    }

    public int getClientCount() {
        synchronized (lock) {
            return clients.size();
        }
    }

    // ------------------------------------------------------------ Actualizaciones

    /** Ruta LOCAL (agentes de la matriz): actualiza ventana + estado y distribuye a TODOS los clientes. */
    @Override
    public void publish(Sprite sprite) {
        if (sprite == null) return;
        applyAndDistribute(sprite, null);
    }

    /** Ruta REMOTA (llegó de un cliente): se valida y se distribuye a todos MENOS al emisor. */
    void receiveRemote(Sprite sprite, ClientManager origin) {
        ClientType type = (origin == null) ? null : origin.getClientType();

        if (sprite == null || type == null || !type.canSend()) {
            System.out.println("Actualización remota rechazada");
            return;
        }

        applyAndDistribute(sprite, origin);
    }

    private void applyAndDistribute(Sprite sprite, ClientManager exclude) {
        String message = Sprite.toSubmissionFormat(sprite);

        synchronized (lock) {
            state.put(sprite.getIndex(), sprite);   // estado vigente (para clientes nuevos)
            window.updateSprite(sprite);            // invokeLater: no bloquea

            for (ClientManager client : clients) {
                if (client != exclude) {
                    client.send(message);           // offer() a la cola del cliente: no bloquea
                }
            }
        }
    }

    /** Copia del estado vigente del servidor (pruebas / diagnóstico). */
    public Map<Integer, Sprite> getSceneState() {
        synchronized (lock) {
            return new LinkedHashMap<>(state);
        }
    }
}

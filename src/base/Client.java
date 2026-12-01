package base;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;

/**
 * Conexión saliente de la sucursal hacia la matriz. También es el
 * SpritePublisher de los agentes de la sucursal.
 *
 * Hilos:
 *   - hilo de conexión (connect()): conecta, lee mensajes y reconecta.
 *   - hilo escritor (uno por conexión): único que escribe en el socket.
 *   - hilos de los agentes: solo llaman a publish(), que no toca el socket.
 *
 * Política sin conexión: publish() actualiza la ventana local y guarda el
 * sprite como "estado local más reciente por index". Al (re)conectar se
 * reenvía ese estado, de modo que NADA se pierde en silencio y la memoria
 * está acotada por el número de sprites, no por el de actualizaciones.
 */
public class Client implements SpritePublisher {

    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int RECONNECT_DELAY_MS = 2000;

    private final int port;
    private final String host;
    private final ClientType clientType;
    private final Window window;

    // Protege localState y outbox (y es el monitor de espera del escritor).
    private final Object outboxLock = new Object();
    private final LinkedHashMap<Integer, Sprite> localState = new LinkedHashMap<>(); // lo publicado localmente
    private final LinkedHashMap<Integer, Sprite> outbox = new LinkedHashMap<>();     // pendiente de enviar

    private volatile boolean stopped = false;
    private volatile boolean connected = false;
    private volatile Socket socket;       // conexión actual
    private Thread connectionThread;      // synchronized(this)

    public Client(Window window) {
        this("localhost", 5000, ClientType.DIRECTIONAL, window);
    }

    public Client(String host, int port, ClientType clientType, Window window) {
        this.host = host;
        this.port = port;
        this.clientType = Objects.requireNonNull(clientType, "clientType");
        this.window = Objects.requireNonNull(window, "window");
    }

    // ------------------------------------------------------------ Ciclo de vida

    /** Arranca connect() en un hilo propio. Si ya está activo, no hace nada. */
    public synchronized void start() {
        if (connectionThread != null && connectionThread.isAlive()) {
            if (!stopped) return;   // ya está activo

            // Tras stop(): el hilo anterior debe terminar antes de crear el siguiente.
            try {
                connectionThread.join(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }

        stopped = false;
        connectionThread = new Thread(this::connect, "client-connection");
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

    public boolean isConnected() {
        return connected;
    }

    /** Bucle bloqueante: conecta, atiende la sesión y reconecta tras cada caída. */
    public void connect() {
        while (!stopped && !Thread.currentThread().isInterrupted()) {
            Socket current = new Socket();
            socket = current;

            try {
                if (stopped) break;   // stop() pudo ocurrir justo antes de publicar 'socket'

                current.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
                System.out.println("Connected to " + host + ":" + port);

                runSession(current);

                System.out.println("Disconnected from " + host + ":" + port);

            } catch (IOException e) {
                if (!stopped) {
                    System.out.println("Trying to connect to " + host + ":" + port + ", in 2s");
                }

            } finally {
                connected = false;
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

    // ------------------------------------------------------------ Sesión

    private void runSession(Socket s) throws IOException {
        BufferedReader input = new BufferedReader(
                new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8)
        );
        BufferedWriter output = new BufferedWriter(
                new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8)
        );

        // Handshake (aún no hay escritor: ningún otro hilo usa 'output').
        output.write(clientType.toString());
        output.write('\n');
        output.flush();

        Thread writer = null;

        if (clientType.canSend()) {
            // Todo lo publicado localmente se reenvía en cada conexión (recupera lo pendiente
            // y repone el estado si la matriz se reinició). Es idempotente: reemplaza por index.
            synchronized (outboxLock) {
                outbox.clear();
                outbox.putAll(localState);
            }

            writer = new Thread(() -> writeLoop(s, output), "client-writer");
            writer.setDaemon(true);
            writer.start();
        }

        connected = true;

        try {
            String line;

            while ((line = input.readLine()) != null) {
                try {
                    handleIncoming(line);
                } catch (RuntimeException e) {
                    System.out.println("Error procesando mensaje: " + e);   // no corta la sesión
                }
            }

        } finally {
            connected = false;
            closeQuietly(s);   // libera al escritor si estaba bloqueado en un write

            if (writer != null) {
                writer.interrupt();
                try {
                    writer.join(5000);   // el escritor viejo debe terminar antes de la siguiente sesión
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    private void handleIncoming(String line) {
        Sprite sprite = Sprite.fromSubmissionFormat(line);

        if (sprite == null) {
            System.out.println("Formato de sprite inválido: " + line);
            return;
        }

        // Esta sede es la autoridad de sus propios sprites: la copia que devuelve el
        // servidor en el snapshot inicial podría ser más vieja que la local.
        synchronized (outboxLock) {
            if (localState.containsKey(sprite.getIndex())) return;
        }

        window.updateSprite(sprite);
    }

    // ------------------------------------------------------------ Escritura

    private void writeLoop(Socket s, BufferedWriter output) {
        try {
            while (true) {
                List<Sprite> batch;

                synchronized (outboxLock) {
                    while (outbox.isEmpty()) {
                        outboxLock.wait();           // sin ciclo ocupado
                    }
                    if (s.isClosed()) return;        // sesión terminada: no consumir el outbox de la siguiente

                    batch = new ArrayList<>(outbox.values());
                    outbox.clear();
                }

                // Fuera de outboxLock: la E/S de red nunca retiene el candado de los agentes.
                writeBatch(output, batch);
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

        } catch (IOException e) {
            // Lo no entregado sigue en localState y se reenviará al reconectar.
            System.out.println("Error de escritura, se cerrará la conexión: " + e.getMessage());
            closeQuietly(s);   // despierta al lector, que reiniciará la conexión
        }
    }

    // synchronized sobre el flujo: cada lote se escribe completo y sin intercalarse.
    private static void writeBatch(BufferedWriter output, List<Sprite> batch) throws IOException {
        synchronized (output) {
            for (Sprite sprite : batch) {
                output.write(Sprite.toSubmissionFormat(sprite));
                output.write('\n');
            }
            output.flush();
        }
    }

    // ------------------------------------------------------------ Publicación

    /** Agentes de la sucursal: actualiza la ventana local y encola el envío. No bloquea. */
    @Override
    public void publish(Sprite sprite) {
        Objects.requireNonNull(sprite, "sprite");
        requireCanSend();

        window.updateSprite(sprite);
        sendSprite(sprite);
    }

    /** Registra el sprite como pendiente de envío (sustituye a uno anterior con el mismo index). */
    public void sendSprite(Sprite sprite) {
        Objects.requireNonNull(sprite, "sprite");
        requireCanSend();

        synchronized (outboxLock) {
            localState.put(sprite.getIndex(), sprite);

            outbox.remove(sprite.getIndex());   // reinserta al final: conserva el orden relativo
            outbox.put(sprite.getIndex(), sprite);

            outboxLock.notifyAll();
        }
    }

    private void requireCanSend() {
        if (!clientType.canSend()) {
            throw new IllegalStateException("Un cliente " + clientType + " no puede enviar actualizaciones");
        }
    }

    private static void closeQuietly(Socket s) {
        try {
            s.close();
        } catch (IOException e) {
            // No hay nada que hacer.
        }
    }
}

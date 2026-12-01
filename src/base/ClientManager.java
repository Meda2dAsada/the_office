package base;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Administra UNA conexión entrante. Usa dos hilos:
 *   - este hilo (lector): handshake, lectura y validación de mensajes.
 *   - un hilo escritor: es el único que escribe en el socket, tomando
 *     mensajes de una cola de salida propia de la conexión.
 *
 * Gracias a la cola, Server.publish() nunca espera a un cliente lento: solo
 * encola. Si un cliente se atrasa más de OUTBOUND_CAPACITY mensajes se le
 * desconecta (podrá reconectarse y recibirá la escena completa).
 */
public class ClientManager extends Thread {

    private static final int HANDSHAKE_TIMEOUT_MS = 5000;
    private static final int OUTBOUND_CAPACITY = 5000;

    private final Socket clientSocket;
    private final Server server;

    private final BlockingQueue<String> outbound = new LinkedBlockingQueue<>(OUTBOUND_CAPACITY);
    private final AtomicBoolean closed = new AtomicBoolean(false);

    // Monitor propio para la escritura. No se usa 'this' porque Thread.join()
    // también sincroniza sobre el objeto Thread.
    private final Object outputLock = new Object();
    private BufferedWriter output;   // se asigna antes de arrancar el escritor

    private volatile ClientType clientType;
    private volatile Thread writer;

    public ClientManager(Socket clientSocket, Server server) {
        super("client-manager-" + clientSocket.getRemoteSocketAddress());
        this.clientSocket = clientSocket;
        this.server = server;
        setDaemon(true);
    }

    public ClientType getClientType() {
        return clientType;
    }

    public boolean isClosed() {
        return closed.get();
    }

    @Override
    public void run() {
        try {
            // El handshake tiene tiempo límite para que una conexión muda no ocupe un hilo para siempre.
            clientSocket.setSoTimeout(HANDSHAKE_TIMEOUT_MS);

            BufferedReader input = new BufferedReader(
                    new InputStreamReader(clientSocket.getInputStream(), StandardCharsets.UTF_8)
            );
            output = new BufferedWriter(
                    new OutputStreamWriter(clientSocket.getOutputStream(), StandardCharsets.UTF_8)
            );

            String type = input.readLine();
            ClientType parsed = ClientType.fromValue(type == null ? null : type.trim());

            if (parsed == null) {
                System.out.println("Handshake inválido de " + getName() + ": " + type);
                return;
            }

            clientType = parsed;
            clientSocket.setSoTimeout(0);

            startWriter();

            // Envía la escena actual y queda registrado, de forma atómica (ver Server.register).
            server.register(this);

            String message;

            while ((message = input.readLine()) != null) {
                if (!clientType.canSend()) {
                    // Un cliente DIRECTIONAL legítimo nunca envía: se descarta el mensaje y se corta la conexión.
                    System.out.println("Mensaje rechazado: cliente DIRECTIONAL no puede enviar (" + getName() + ")");
                    return;
                }

                Sprite sprite = Sprite.fromSubmissionFormat(message);

                if (sprite == null) {
                    System.out.println("Mensaje inválido descartado de " + getName() + ": " + message);
                    continue;   // un mensaje malo no termina la conexión
                }

                server.receiveRemote(sprite, this);
            }

        } catch (SocketTimeoutException e) {
            System.out.println("Handshake no recibido a tiempo: " + getName());

        } catch (IOException e) {
            System.out.println("Client disconnected: " + getName());

        } finally {
            close();
            server.removeClient(this);
        }
    }

    /**
     * Encola un mensaje para este cliente. NO bloquea: lo ejecuta el servidor
     * mientras recorre sus conexiones. Devuelve false si la conexión ya no es utilizable.
     */
    public boolean send(String message) {
        if (closed.get()) return false;

        if (!outbound.offer(message)) {
            System.out.println("Cliente demasiado lento, se desconecta: " + getName());
            close();
            return false;
        }
        return true;
    }

    private void startWriter() {
        Thread t = new Thread(this::writeLoop, getName() + "-writer");
        t.setDaemon(true);
        writer = t;
        t.start();
    }

    private void writeLoop() {
        try {
            List<String> batch = new ArrayList<>();

            while (!closed.get()) {
                batch.clear();
                batch.add(outbound.take());   // espera sin consumir CPU
                outbound.drainTo(batch);      // agrupa lo pendiente en un solo flush
                writeLines(batch);
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

        } catch (IOException e) {
            close();
        }
    }

    // synchronized sobre outputLock: dos escrituras nunca se intercalan en el mismo flujo.
    private void writeLines(List<String> lines) throws IOException {
        synchronized (outputLock) {
            for (String line : lines) {
                output.write(line);
                output.write('\n');
            }
            output.flush();
        }
    }

    /**
     * Cierra la conexión. Idempotente y NO toma outputLock: si el escritor está
     * bloqueado en un write, cerrar el socket lo libera con una excepción.
     */
    public void close() {
        if (!closed.compareAndSet(false, true)) return;

        outbound.clear();

        try {
            clientSocket.close();
        } catch (IOException e) {
            // No hay nada que hacer.
        }

        Thread w = writer;
        if (w != null) {
            w.interrupt();
        }
    }
}

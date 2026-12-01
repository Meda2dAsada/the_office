package base;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Un socket con lectura de líneas y envío NO bloqueante.
 *
 *  - Lectura: la hace el hilo dueño de la conexión con readLine().
 *  - Escritura: send() solo encola; un único hilo escritor toma de la cola y
 *    escribe en el socket. Quien llama a send() nunca espera a la red.
 *  - Si la cola se llena (el otro extremo no lee), la conexión se cierra.
 */
final class Connection {

    private static final int OUTBOUND_CAPACITY = 5000;

    private final Socket socket;
    private final String name;
    private final BufferedReader input;
    private final BufferedWriter output;
    private final BlockingQueue<String> outbound = new LinkedBlockingQueue<>(OUTBOUND_CAPACITY);
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final Object outputLock = new Object();   // dos escrituras nunca se intercalan
    private volatile Thread writer;

    Connection(Socket socket, String name) throws IOException {
        this.socket = socket;
        this.name = name;
        this.input = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.output = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
    }

    String readLine() throws IOException {
        return input.readLine();
    }

    void setReadTimeout(int millis) throws IOException {
        socket.setSoTimeout(millis);
    }

    void startWriter() {
        Thread t = new Thread(this::writeLoop, name + "-writer");
        t.setDaemon(true);
        writer = t;
        t.start();
    }

    /** Encola una línea. No bloquea. Devuelve false si la conexión ya no es utilizable. */
    boolean send(String line) {
        if (closed.get()) return false;

        if (!outbound.offer(line)) {
            System.out.println("Cola de salida llena, se cierra la conexión: " + name);
            close();
            return false;
        }
        return true;
    }

    boolean isClosed() {
        return closed.get();
    }

    /** Idempotente. No toma outputLock: cerrar el socket libera a un escritor bloqueado. */
    void close() {
        if (!closed.compareAndSet(false, true)) return;

        outbound.clear();

        try {
            socket.close();
        } catch (IOException e) {
            // No hay nada que hacer.
        }

        Thread w = writer;
        if (w != null) {
            w.interrupt();
        }
    }

    private void writeLoop() {
        try {
            List<String> batch = new ArrayList<>();

            while (!closed.get()) {
                batch.clear();
                batch.add(outbound.take());   // espera sin consumir CPU
                outbound.drainTo(batch);      // agrupa lo pendiente en un solo flush

                synchronized (outputLock) {
                    for (String line : batch) {
                        output.write(line);
                        output.write('\n');
                    }
                    output.flush();
                }
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

        } catch (IOException e) {
            close();
        }
    }
}

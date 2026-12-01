package base;

import java.io.IOException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import simulacion.BandejaPedidos;

/**
 * Administra UNA conexión entrante de una sede en el servidor principal.
 * Hilo lector: handshake (HELLO|sede), validación de mensajes y entrega al servidor.
 * La escritura la hace el hilo escritor de la Connection (cola propia).
 */
public class ClientManager extends Thread {

    private static final int HANDSHAKE_TIMEOUT_MS = 5000;

    private final Connection connection;
    private final Server server;
    private volatile Site site;

    public ClientManager(Socket socket, Server server) throws IOException {
        super("client-manager-" + socket.getRemoteSocketAddress());
        this.connection = new Connection(socket, getName());
        this.server = server;
        setDaemon(true);
    }

    /** Sede que se anunció en el handshake (null mientras no lo haya hecho). */
    public Site getSite() {
        return site;
    }

    @Override
    public void run() {
        try {
            // Una conexión muda no debe ocupar un hilo para siempre.
            connection.setReadTimeout(HANDSHAKE_TIMEOUT_MS);

            String primeraLinea = connection.readLine();
            if ("PEDIDOS".equals(primeraLinea)) {
                atenderPedidos();
                return;
            }
            Message hello = Message.parse(primeraLinea);

            Site announced = (hello != null && Message.HELLO.equals(hello.type()) && hello.size() == 1)
                    ? Site.fromValue(hello.field(0))
                    : null;

            if (announced == null) {
                System.out.println("Handshake inválido de " + getName());
                return;
            }

            site = announced;
            connection.setReadTimeout(0);
            connection.startWriter();

            server.register(this);

            String line;

            while ((line = connection.readLine()) != null) {
                Message message = Message.parse(line);

                if (message == null) {
                    System.out.println("Mensaje inválido descartado de " + site + ": " + line);
                    continue;   // un mensaje malo no termina la conexión
                }

                server.handle(this, message);
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

        } catch (SocketTimeoutException e) {
            System.out.println("Handshake no recibido a tiempo: " + getName());

        } catch (IOException e) {
            System.out.println("Sede desconectada: " + (site != null ? site : getName()));

        } finally {
            connection.close();
            server.unregister(this);
        }
    }

    private void atenderPedidos() throws IOException, InterruptedException {
        connection.setReadTimeout(0);
        connection.startWriter();
        connection.send("Conectado al servidor de Iker");
        String mensaje;
        while ((mensaje = connection.readLine()) != null) {
            BandejaPedidos.atender(mensaje, connection::send);
        }
    }

    /** Encola un mensaje para esta sede. No bloquea. */
    public boolean send(Message message) {
        return connection.send(message.toLine());
    }

    public void close() {
        connection.close();
    }
}

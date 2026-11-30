package simulacion;

import base.ClientType;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

public class CanalPedidos implements AutoCloseable {
    private final Socket socket = new Socket();
    private final BufferedReader entrada;
    private final PrintWriter salida;

    public CanalPedidos(String host, int puerto) throws IOException {
        try {
            socket.connect(new InetSocketAddress(host, puerto), 2000);
            socket.setSoTimeout(5000);
            entrada = new BufferedReader(new InputStreamReader(
                    socket.getInputStream(), StandardCharsets.UTF_8));
            salida = new PrintWriter(new OutputStreamWriter(
                    socket.getOutputStream(), StandardCharsets.UTF_8), true);
            enviar(ClientType.BIDIRECTIONAL.toString());
            leer(); // Saludo del ClientManager de Iker.
        } catch (IOException error) {
            socket.close();
            throw error;
        }
    }

    public void enviar(String mensaje) throws IOException {
        salida.println(mensaje);
        if (salida.checkError()) throw new IOException("No se pudo enviar el pedido");
    }

    public String leer() throws IOException {
        String mensaje = entrada.readLine();
        if (mensaje == null) throw new EOFException("El servidor cerro la conexion");
        return mensaje;
    }

    public void esperarCupo() throws SocketException { socket.setSoTimeout(0); }
    @Override public void close() throws IOException { socket.close(); }
}
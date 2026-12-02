package simulacion.distribucion;

import agentes.ClienteCalle;
import base.*;
import java.util.*;

public class EnlaceCalle implements SiteListener {
    private final Map<String, List<ClienteCalle>> preparados = new HashMap<>();
    private volatile List<ClienteCalle> clientes = List.of();
    private volatile String mensaje = "Esperando la configuracion de la oficina";
    private Client conexion;
    private String jornada = "";
    private Thread coordinador;

    public void setConexion(Client conexion) {
        this.conexion = conexion;
    }

    public Client getConexion() {
        return conexion;
    }

    public List<ClienteCalle> getClientes() {
        return clientes;
    }

    public String getMensaje() {
        return mensaje;
    }

    private void validar(TransferData datos) {
        List<String> p = datos.getPayload();

        if (datos.getFrom() != Site.OFFICE || p.size() < 2
                || (!p.get(0).equals("ABRIR") && !p.get(0).equals("CERRAR"))) {
            throw new IllegalArgumentException("Orden de oficina no valida");
        }
    }

    @Override
    public synchronized void onTransferPrepare(TransferData datos) {
        validar(datos);
        List<String> p = datos.getPayload();

        if (p.get(0).equals("CERRAR")) return;
        if (p.size() != 4) {
            throw new IllegalArgumentException("Falta configuracion");
        }

        int cantidad = Integer.parseInt(p.get(2));
        int demora = Integer.parseInt(p.get(3));

        if (cantidad < 1 || cantidad > 100 || demora < 0 || demora > 30000) {
            throw new IllegalArgumentException("Configuracion no valida");
        }

        if (preparados.containsKey(datos.getTransferId())) return;

        List<ClienteCalle> nuevos = new ArrayList<>();

        for (int i = 1; i <= cantidad; i++) {
            nuevos.add(new ClienteCalle(i, demora, p.get(1), conexion));
        }

        preparados.put(datos.getTransferId(), List.copyOf(nuevos));
    }

    @Override
    public synchronized void onTransferActivate(TransferData datos) {
        validar(datos);
        List<String> p = datos.getPayload();

        if (p.get(0).equals("CERRAR")) {
            if (jornada.equals(p.get(1))) {
                cancelarActual();
                mensaje = "La oficina cerro esta jornada";
            }
            return;
        }

        List<ClienteCalle> grupo = preparados.get(datos.getTransferId());

        if (grupo == null) {
            throw new IllegalStateException("Jornada no preparada");
        }

        cancelarActual();
        preparados.clear();

        clientes = grupo;
        jornada = p.get(1);
        String id = jornada;
        mensaje = "Los clientes se dirigen a la oficina";

        coordinador = new Thread(() -> enviar(id, grupo), "Traslados-calle");
        coordinador.start();
    }

    private void enviar(String id, List<ClienteCalle> grupo) {
        try {
            synchronized (this) {
                if (!jornada.equals(id)) return;
                for (ClienteCalle cliente : grupo) cliente.start();
            }

            for (ClienteCalle cliente : grupo) {
                cliente.join();

                synchronized (this) {
                    if (!jornada.equals(id)) return;

                    if (!cliente.isPreparado()) {
                        throw new IllegalStateException(
                                "Cliente no preparado para el traslado"
                        );
                    }

                    cliente.confirmarTraslado();
                }
            }

            mensaje = "Clientes enviados; la atencion continua en la oficina";

        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();

        } catch (RuntimeException error) {
            mensaje = error.getMessage();

        } finally {
            for (ClienteCalle cliente : grupo) {
                cliente.interrupt();
                cliente.cancelarTraslado();
            }
        }
    }

    private synchronized void cancelarActual() {
        jornada = "";

        if (coordinador != null) coordinador.interrupt();
        for (ClienteCalle cliente : clientes) cliente.interrupt();
    }

    @Override
    public synchronized void onTransferAbort(String id) {
        preparados.remove(id);
    }

    public void apagar() {
        cancelarActual();
        conexion.setReady(false);
        conexion.stop();
    }
}
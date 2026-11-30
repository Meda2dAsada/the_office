package agentes;

import agentes.AgenteOficina;
import simulacion.*;

import java.awt.Point;
import java.io.IOException;
import java.util.function.Consumer;

public class ClienteOficina extends AgenteOficina {
    private final Parametros parametros;
    private final Recepcion recepcion;
    private final Solicitud solicitud;
    private final BandejaResultados resultados;
    private final Consumer<String> fallo;
    private volatile AtencionFinal notificacion;

    public ClienteOficina(int numero, Parametros p, Recepcion recepcion, BandejaResultados resultados, Consumer<String> fallo) {
        super("Cliente", numero, numero);

        parametros = p;
        this.recepcion = recepcion;
        this.resultados = resultados;
        this.fallo = fallo;

        String[] tipos = {"Escuela", "Papeleria", "Particular"};
        solicitud = new Solicitud(numero, tipos[(numero - 1) % tipos.length]);
        colocar(40 + ((numero - 1) % 10) * 30, 80 + ((numero - 1) / 10) * 38);
    }

    public Solicitud getSolicitud() {
        return solicitud;
    }

    public AtencionFinal getNotificacion() {
        return notificacion;
    }

    @Override
    protected void ejecutar() throws InterruptedException {
        try {
            if (!entregarSolicitud()) return;
            notificacion = resultados.esperarNotificacion(solicitud.getPedido(), this);

            String estado = notificacion.getResultado().isAprobado()
                    ? "Recibir confirmacion y comprobante"
                    : "Conocer motivo de rechazo: "
                    + notificacion.getResultado().getMotivo();

            pausar(estado, parametros.getTiempo(5));
            caminar(950, 470, "Caminar hacia la salida");

            cambiarEstado("Finalizado: pedido #" + solicitud.getNumero());

        } catch (IOException | IllegalArgumentException error) {
            if (!isInterrupted()) {
                fallo.accept("Error del cliente: " + error.getMessage());
            }
        } finally {
            mostrar(false);
        }
    }

    private boolean entregarSolicitud() throws InterruptedException {
        try {
            int demora = parametros.getTiempo(3) + solicitud.getNumero() * parametros.getTiempo(0);

            pausar("Esperar llegada: " + solicitud.getTipoCliente(), demora);
            mostrar(true);

            int lugar = recepcion.entrar(solicitud, this);
            caminar(450, 200 + lugar * 50, "Caminar hacia B3");
            recepcion.llegarFila(solicitud);

            if (!solicitud.esperarLlamado(this)) return false;

            Point puesto = solicitud.getDestinoB1();
            caminar(puesto.x, puesto.y, "Caminar hacia B1");
            solicitud.llegarPuesto();

            if (!solicitud.esperarRespuesta(this, parametros.getTiempo(4))) return false;

            caminar(690, puesto.y, "Salir de B1 con el numero del pedido");
            solicitud.salirPuesto();

            int indice = solicitud.getNumero() - 1;

            caminar(50 + (indice % 25) * 36, 540 + (indice / 25) * 28, "Caminar hacia la zona de espera del resultado");
            return true;
        } finally {
            recepcion.retirar(solicitud);
            recepcion.avisarFinRecepcion();
        }
    }
}
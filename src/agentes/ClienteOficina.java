package agentes;

import simulacion.*;
import simulacion.bandejas.BandejaResultados;
import simulacion.negocio.AtencionFinal;
import simulacion.recepcion.Recepcion;
import simulacion.recepcion.Solicitud;

import java.awt.Point;
import java.io.IOException;
import java.util.function.Consumer;

public class ClienteOficina extends AgenteOficina {
    private final boolean desdeCalle;
    private final Parametros parametros;
    private final Recepcion recepcion;
    private final Solicitud solicitud;
    private final BandejaResultados resultados;
    private final Consumer<String> fallo;
    private volatile AtencionFinal notificacion;

    public ClienteOficina(int numero, Parametros p, Recepcion recepcion,
                          BandejaResultados resultados, Consumer<String> fallo) {
        this(
                new Solicitud(
                        numero,
                        new String[]{"Escuela", "Papeleria", "Particular"}
                                [(numero - 1) % 3]
                ),
                p, recepcion, resultados, fallo, false
        );
    }

    public ClienteOficina(Solicitud solicitud, Parametros p, Recepcion recepcion,
                          BandejaResultados resultados, Consumer<String> fallo) {
        this(solicitud, p, recepcion, resultados, fallo, true);
    }

    private ClienteOficina(Solicitud solicitud, Parametros p, Recepcion recepcion,
                           BandejaResultados resultados, Consumer<String> fallo,
                           boolean desdeCalle) {
        super("Cliente", solicitud.getNumero(), solicitud.getNumero());

        parametros = p;
        this.solicitud = solicitud;
        this.recepcion = recepcion;
        this.resultados = resultados;
        this.fallo = fallo;
        this.desdeCalle = desdeCalle;

        colocar(50, 470);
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

            notificacion = resultados.esperarNotificacion(
                    solicitud.getPedido(), this
            );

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
            int demora = solicitud.getNumero() * parametros.getTiempo(0);

            if (!desdeCalle) {
                pausar("Esperar llegada: " + solicitud.getTipoCliente(), demora);
            }

            mostrar(true);

            int lugar = recepcion.entrar(solicitud, this);
            caminar(450, 200 + lugar * 50, "Caminar hacia B3");
            recepcion.llegarFila(solicitud);

            if (!solicitud.esperarLlamado(this)) return false;

            Point puesto = solicitud.getDestinoB1();

            caminar(puesto.x, puesto.y, "Caminar hacia B1");
            solicitud.llegarPuesto();

            if (!solicitud.esperarRespuesta(this, parametros.getTiempo(4))) {
                return false;
            }

            caminar(690, puesto.y, "Salir de B1 con el numero del pedido");
            solicitud.salirPuesto();

            int indice = solicitud.getNumero() - 1;

            caminar(
                    50 + (indice % 25) * 36,
                    540 + (indice / 25) * 28,
                    "Caminar hacia la zona de espera del resultado"
            );

            return true;

        } finally {
            recepcion.retirar(solicitud);
        }
    }
}
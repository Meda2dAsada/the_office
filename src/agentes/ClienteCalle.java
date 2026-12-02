package agentes;

import base.Client;
import base.OutgoingTransfer;
import base.Site;
import simulacion.recepcion.Solicitud;
import java.util.List;

public class ClienteCalle extends AgenteOficina {
    private final Client conexion;
    private final String jornada;
    private final Solicitud solicitud;
    private final int demora;
    private volatile OutgoingTransfer traslado;
    private volatile boolean preparado;

    public ClienteCalle(int numero, int demora, String jornada, Client conexion) {
        super("Cliente", numero, numero);
        this.conexion = conexion;
        this.jornada = jornada;
        this.demora = demora;

        String[] tipos = {"Escuela", "Papeleria", "Particular"};
        solicitud = new Solicitud(numero, tipos[(numero - 1) % tipos.length]);

        colocar(
                60 + ((numero - 1) % 10) * 32,
                80 + ((numero - 1) / 10) * 35
        );
    }

    @Override
    protected void ejecutar() throws InterruptedException {
        try {
            pausar("Esperar llegada a la calle", solicitud.getNumero() * demora);
            mostrar(true);

            caminar(
                    850,
                    260 + (solicitud.getNumero() % 4) * 30,
                    "Caminar hacia la entrada de la oficina"
            );

            cambiarEstado("Esperar que ambas computadoras esten listas");
            conexion.awaitGlobalActive();

            if (isInterrupted()) throw new InterruptedException();

            cambiarEstado("Esperar preparacion en la oficina");

            traslado = conexion.beginTransfer(
                    jornada + ":cliente:" + solicitud.getNumero(),
                    Site.OFFICE,
                    List.of(
                            "CLIENTE",
                            jornada,
                            solicitud.getTipoCliente(),
                            solicitud.getPedido().paraServidor()
                    )
            );

            traslado.awaitPrepared();
            preparado = true;
            cambiarEstado("Preparado para continuar en la oficina");

        } finally {
            mostrar(false);
            if (!preparado && traslado != null) traslado.abort();
        }
    }

    public void confirmarTraslado() {
        if (isAlive() || !preparado) {
            throw new IllegalStateException("El hilo de la calle aun no termino");
        }
        traslado.commit();
    }

    public void cancelarTraslado() {
        if (traslado != null) traslado.abort();
    }

    public boolean isPreparado() {
        return preparado;
    }
    @Override
    public String getEstadoBpmn() {
        if (isTrasladado()) {
            return "Traslado confirmado: continua en la oficina";
        }

        return super.getEstadoBpmn();
    }

    public boolean isTrasladado() {
        return traslado != null
                && traslado.getState() == OutgoingTransfer.State.ACTIVATED;
    }
}
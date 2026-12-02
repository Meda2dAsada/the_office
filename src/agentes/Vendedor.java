package agentes;

import simulacion.*;
import simulacion.bandejas.BandejaRevision;
import simulacion.bandejas.BandejaSolicitudes;
import simulacion.negocio.Cotizacion;
import simulacion.negocio.Pedido;
import simulacion.recursos.Impresora;
import simulacion.recursos.ZonaDescanso;

import java.io.IOException;
import java.util.function.Consumer;

public class Vendedor extends AgenteOficina {
    private final int numero, puestoY;
    private final Parametros parametros;
    private final BandejaSolicitudes solicitudes;
    private final BandejaRevision revision;
    private final Impresora impresora;
    private final ZonaDescanso descanso;
    private final Consumer<String> fallo;

    public Vendedor(int numero, Parametros p, BandejaSolicitudes solicitudes, BandejaRevision revision, Impresora impresora, ZonaDescanso descanso, Consumer<String> fallo) {
        super("Vendedor", numero, p.getClientes() + p.getRecepcionistas() + numero);
        this.numero = numero;
        parametros = p;
        this.solicitudes = solicitudes;
        this.revision = revision;
        this.impresora = impresora;
        this.descanso = descanso;
        this.fallo = fallo;
        puestoY = 130 + (numero - 1) * 30;
        colocar(50, 470);
    }

    @Override
    protected void ejecutar() throws InterruptedException {
        int atendidos = 0;
        try {
            pausar("Esperar hora de llegada", numero * parametros.getTiempo(3));
            mostrar(true);
            caminar(580, puestoY, "Caminar hacia el escritorio");
            confirmarLlegada();
            while (!isInterrupted()) {
                Pedido pedido = solicitudes.retirar(this);
                if (pedido == null) break;

                pausar("Retirar pedido de B4 y avisar a recepcion", parametros.getTiempo(5));
                pausar("Calcular el importe con la lista de precios", parametros.getTiempo(7));

                Cotizacion cotizacion = new Cotizacion(pedido);
                imprimir();
                caminar(580, puestoY, "Caminar de regreso al escritorio");

                revision.insertar(cotizacion, this);
                pausar("Cotizacion y pedido colocados en B5", parametros.getTiempo(5));
                revision.avisar();
                pausar("Avisar al supervisor: pedido entregado en B5", parametros.getTiempo(5));

                atendidos++;
                if (atendidos % 2 == 0 && parametros.getTiempo(6) > 0) descansar();
            }
        } catch (IOException | IllegalArgumentException error) {
            if (!isInterrupted()) fallo.accept("Error del vendedor: " + error.getMessage());
        } finally {
            boolean interrumpido = Thread.interrupted();

            try {
                if (isVisible()) caminar(950, 470, "Caminar hacia la salida");
                cambiarEstado(interrumpido ? "Detenido" : "Finalizado");
            } finally {
                mostrar(false);
                if (interrumpido) Thread.currentThread().interrupt();
            }
        }
    }

    private void imprimir() throws InterruptedException {
        caminar(650 + numero * 24, 60, "Caminar hacia la impresora de la sede");
        impresora.ocupar(this);

        try {
            caminar(550, 60, "Ocupar B2");
            pausar("Ocupar B2 e imprimir la cotizacion", parametros.getTiempo(8));
        } finally {
            impresora.liberar(this);
        }

        pausar("Liberar B2 y avisar a quienes esperan", parametros.getTiempo(5));
    }

    private void descansar() throws InterruptedException {
        int esperaX = 340 + (parametros.getRecepcionistas() + numero) * 24;
        caminar(esperaX, 400, "Caminar hacia la zona de descanso");
        int lugar = descanso.entrar(this);

        try {
            caminar(150 + lugar * 50, 400, "Ocupar un lugar y entrar en B7");
            pausar("Tomar un descanso en B7", parametros.getTiempo(6));
            caminar(esperaX, 400, "Salir de B7");
        } finally {
            descanso.salir(lugar);
        }

        pausar("Liberar el cupo en B7 y avisar", parametros.getTiempo(5));
        caminar(580, puestoY, "Caminar de regreso al escritorio");
    }
}
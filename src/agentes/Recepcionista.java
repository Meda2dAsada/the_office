package agentes;

import simulacion.*;
import simulacion.bandejas.BandejaSolicitudes;
import simulacion.recepcion.Recepcion;
import simulacion.recepcion.Solicitud;
import simulacion.recursos.ZonaDescanso;

import java.io.IOException;
import java.util.function.Consumer;

public class Recepcionista extends AgenteOficina {
    private final int numero, puestoY;
    private final Parametros parametros;
    private final Recepcion recepcion;
    private final BandejaSolicitudes bandeja;
    private final ZonaDescanso descanso;
    private final Consumer<String> fallo;

    public Recepcionista(int numero, Parametros parametros, Recepcion recepcion, BandejaSolicitudes bandeja, ZonaDescanso descanso, Consumer<String> fallo) {
        super("Recepcionista", numero, parametros.getClientes() + numero);
        this.numero = numero;
        this.parametros = parametros;
        this.recepcion = recepcion;
        this.bandeja = bandeja;
        this.descanso = descanso;
        this.fallo = fallo;
        puestoY = 250 + (2 * numero - parametros.getRecepcionistas() - 1) * 20;
        colocar(50, 470);
    }

    @Override
    protected void ejecutar() throws InterruptedException {
        int atendidos = 0;
        try {
            pausar("Esperar hora de llegada", numero * parametros.getTiempo(3));
            mostrar(true);
            caminar(780, puestoY, "Caminar hacia recepcion");
            confirmarLlegada();
            while (!isInterrupted()) {
                Solicitud solicitud = recepcion.siguiente(this);
                if (solicitud == null) break;
                if (!atender(solicitud)) continue;
                bandeja.insertar(solicitud.getPedido(), this);
                pausar("Notificar a vendedores por el servidor", parametros.getTiempo(5));
                bandeja.avisar();
                atendidos++;
                if (atendidos % 2 == 0 && parametros.getTiempo(6) > 0) descansar();
            }
        } catch (IOException error) {
            if (!isInterrupted()) fallo.accept("Error de B4: " + error.getMessage());
        } finally {
            boolean interrumpida = Thread.interrupted();
            try {
                if (isVisible()) caminar(950, 470, "Caminar hacia la salida");
                cambiarEstado(interrumpida ? "Detenido" : "Finalizado");
            } finally {
                mostrar(false);
                if (interrumpida) Thread.currentThread().interrupt();
            }
        }
    }

    private boolean atender(Solicitud solicitud) throws InterruptedException {
        try {
            pausar("Llamar al siguiente cliente: paso de B3 a B1", parametros.getTiempo(5));
            if (!solicitud.esperarLlegada(this)) return false;
            do {
                pausar("Revisar productos y cantidades (B1 ocupado)", parametros.getTiempo(1));
                if (solicitud.getPedido().esValido()) break;
                solicitud.solicitarCorreccion(this);
            } while (!isInterrupted());
            pausar("Registrar productos, cantidades e ID del pedido", parametros.getTiempo(2));
            pausar("Entregar el numero del pedido", parametros.getTiempo(5));
            recepcion.registrar(solicitud);
            solicitud.esperarSalida(this);
            return true;
        } finally {
            solicitud.finalizar(false);
            recepcion.liberarPuesto(solicitud);
        }
    }

    private void descansar() throws InterruptedException {
        caminar(340 + numero * 24, 400, "Caminar hacia la zona de descanso");
        int lugar = descanso.entrar(this);
        try {
            caminar(150 + lugar * 50, 400, "Ocupar un lugar y entrar en B7");
            pausar("Tomar un descanso en B7", parametros.getTiempo(6));
            caminar(340 + numero * 24, 400, "Salir de B7");
        } finally {
            descanso.salir(lugar);
        }
        pausar("Liberar el cupo en B7 y avisar", parametros.getTiempo(5));
        caminar(780, puestoY, "Caminar de regreso a recepcion");
    }
}
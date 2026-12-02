package agentes;

import simulacion.*;
import simulacion.bandejas.BandejaResultados;
import simulacion.bandejas.BandejaRevision;
import simulacion.negocio.Cotizacion;
import simulacion.negocio.ResultadoRevision;
import simulacion.recursos.ZonaDescanso;

import java.io.IOException;
import java.util.function.Consumer;

public class Supervisor extends AgenteOficina {
    private final int numero, puestoY;
    private final Parametros parametros;
    private final BandejaRevision revision;
    private final BandejaResultados resultados;
    private final ZonaDescanso descanso;
    private final Consumer<String> fallo;

    public Supervisor(int numero, Parametros p, BandejaRevision revision, BandejaResultados resultados, ZonaDescanso descanso, Consumer<String> fallo) {
        super("Supervisor", numero, p.getClientes() + p.getRecepcionistas() + p.getVendedores() + numero);
        this.numero = numero;
        parametros = p;
        this.revision = revision;
        this.resultados = resultados;
        this.descanso = descanso;
        this.fallo = fallo;

        puestoY = 150 + (numero - 1) * 28;
        colocar(50, 470);
    }

    @Override
    protected void ejecutar() throws InterruptedException {
        int revisados = 0;

        try {
            pausar("Esperar hora de llegada", numero * parametros.getTiempo(3));
            mostrar(true);
            caminar(900, puestoY, "Caminar hacia el escritorio");
            confirmarLlegada();
            while (!isInterrupted()) {
                Cotizacion cotizacion = revision.retirar(this);
                if (cotizacion == null) break;

                pausar("Retirar pedido de B5 y avisar a vendedores", parametros.getTiempo(5));
                pausar("Sumar cantidades de todos los productos", parametros.getTiempo(9));

                ResultadoRevision resultado = new ResultadoRevision(cotizacion, parametros.getLimiteUnidades());

                String decision = resultado.isAprobado()
                        ? "Marcar pedido como aprobado"
                        : "Marcar rechazado: " + resultado.getMotivo();

                pausar(decision, parametros.getTiempo(5));
                pausar("Guardar decision, motivo e IDs de pedido y cliente", parametros.getTiempo(5));

                resultados.insertar(resultado, this);
                pausar("Pedido y resultado insertados en B6", parametros.getTiempo(5));

                resultados.avisar();
                pausar("Avisar al administrador a traves del servidor", parametros.getTiempo(5));

                revisados++;
                if (revisados % 2 == 0 && parametros.getTiempo(6) > 0) descansar();
            }
        } catch (IOException | IllegalArgumentException error) {
            if (!isInterrupted()) {
                fallo.accept("Error del supervisor: " + error.getMessage());
            }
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

    private void descansar() throws InterruptedException {
        int esperaX = 340 + numero * 28;
        caminar(esperaX, 430, "Caminar hacia la zona de descanso");
        int lugar = descanso.entrar(this);

        try {
            caminar(150 + lugar * 50, 400, "Ocupar un lugar y entrar en B7");
            pausar("Tomar un descanso en B7", parametros.getTiempo(6));
            caminar(esperaX, 430, "Salir de B7");
        } finally {
            descanso.salir(lugar);
        }

        pausar("Liberar el cupo en B7 y avisar", parametros.getTiempo(5));
        caminar(900, puestoY, "Caminar de regreso al escritorio");
    }
}
package agentes;

import simulacion.*;
import simulacion.bandejas.BandejaResultados;
import simulacion.negocio.AtencionFinal;
import simulacion.negocio.Comprobante;
import simulacion.negocio.ResultadoRevision;
import simulacion.recursos.Impresora;
import simulacion.recursos.ZonaDescanso;

import java.io.IOException;
import java.util.function.Consumer;

public class Administrador extends AgenteOficina {
    private final int numero, puestoY;
    private final Parametros parametros;
    private final BandejaResultados resultados;
    private final Impresora impresora;
    private final ZonaDescanso descanso;
    private final Consumer<String> fallo;

    public Administrador(int numero, Parametros p,
                         BandejaResultados resultados, Impresora impresora,
                         ZonaDescanso descanso, Consumer<String> fallo) {
        super("Administrador", numero, p.getClientes() + p.getRecepcionistas() + p.getVendedores() + p.getSupervisores() + numero);

        this.numero = numero;
        parametros = p;
        this.resultados = resultados;
        this.impresora = impresora;
        this.descanso = descanso;
        this.fallo = fallo;

        puestoY = 130 + (numero - 1) * 28;
        colocar(50, 470);
    }

    @Override
    protected void ejecutar() throws InterruptedException {
        int atendidos = 0;

        try {
            pausar("Esperar hora de llegada", numero * parametros.getTiempo(3));
            mostrar(true);
            caminar(350, puestoY, "Caminar hacia el escritorio");
            confirmarLlegada();
            while (!isInterrupted()) {
                ResultadoRevision resultado = resultados.retirar(this);
                if (resultado == null) break;

                pausar("Retirar pedido de B6 y avisar al supervisor", parametros.getTiempo(5));
                pausar("Leer y registrar la decision del supervisor", parametros.getTiempo(10));
                String comprobante = "";

                if (resultado.isAprobado()) {
                    pausar("Elaborar comprobante: numero, productos, cantidades e importe", parametros.getTiempo(11));
                    comprobante = new Comprobante(resultado.getCotizacion()).getTexto();
                    imprimir();
                    caminar(350, puestoY, "Caminar de regreso al escritorio");
                } else {
                    pausar("Registrar motivo de rechazo: " + resultado.getMotivo(), parametros.getTiempo(10));
                }

                AtencionFinal atencion = new AtencionFinal(resultado, comprobante);
                resultados.notificar(atencion, this);
                pausar("Marcar atencion terminada y conservar decision y datos", parametros.getTiempo(10));
                resultados.finalizarAtencion(atencion);
                atendidos++;

                if (atendidos % 2 == 0 && parametros.getTiempo(6) > 0) {
                    descansar();
                }
            }
        } catch (IOException | IllegalArgumentException error) {
            if (!isInterrupted()) {
                fallo.accept("Error del administrador: " + error.getMessage());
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

    private void imprimir() throws InterruptedException {
        caminar(650 + numero * 24, 95, "Caminar hacia la impresora de la sede");
        impresora.ocupar(this);

        try {
            caminar(550, 60, "Ocupar B2");
            pausar("Ocupar B2 e imprimir comprobante", parametros.getTiempo(8));
        } finally {
            impresora.liberar(this);
        }
        pausar("Liberar B2 y avisar a quienes esperan", parametros.getTiempo(5));
    }

    private void descansar() throws InterruptedException {
        int esperaX = 340 + numero * 28;

        caminar(esperaX, 460, "Caminar hacia la zona de descanso");
        int lugar = descanso.entrar(this);

        try {
            caminar(150 + lugar * 50, 400, "Ocupar un lugar y entrar en B7");
            pausar("Tomar un descanso en B7", parametros.getTiempo(6));
            caminar(esperaX, 460, "Salir de B7");
        } finally {
            descanso.salir(lugar);
        }

        pausar("Liberar el cupo en B7 y avisar", parametros.getTiempo(5));
        caminar(350, puestoY, "Caminar de regreso al escritorio");
    }
}
package simulacion;

import agentes.AgenteOficina;

public class Impresora {
    private AgenteOficina usuario;
    private int esperando;

    public synchronized void ocupar(AgenteOficina agente)
            throws InterruptedException {
        while (usuario != null) {
            agente.cambiarEstado("Esperar aviso de B2 (sin ocupar impresora)");
            esperando++;

            try {
                wait();
            } finally {
                esperando--;
            }
        }

        usuario = agente;
    }

    public synchronized void liberar(AgenteOficina agente) {
        if (usuario == agente) {
            usuario = null;
            notifyAll();
        }
    }

    public synchronized int[] getDatos() {
        return new int[]{usuario == null ? 0 : 1, esperando};
    }
}
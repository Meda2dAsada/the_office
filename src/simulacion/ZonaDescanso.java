package simulacion;

import agentes.AgenteOficina;

public class ZonaDescanso {
    private final boolean[] lugares;
    private int ocupados, esperando;

    public ZonaDescanso(int capacidad) {
        lugares = new boolean[capacidad];
    }

    public synchronized int entrar(AgenteOficina agente) throws InterruptedException {
        while (ocupados == lugares.length) {
            agente.cambiarEstado("Esperar cupo en B7 (afuera)");
            esperando++;
            try {
                wait();
            } finally {
                esperando--;
            }
        }
        for (int i = 0; i < lugares.length; i++) {
            if (!lugares[i]) {
                lugares[i] = true;
                ocupados++;
                return i;
            }
        }
        throw new IllegalStateException("No hay lugar libre en B7");
    }

    public synchronized void salir(int lugar) {
        if (lugares[lugar]) {
            lugares[lugar] = false;
            ocupados--;
            notifyAll();
        }
    }

    public synchronized int[] getDatos() {
        return new int[]{ocupados, esperando};
    }
}
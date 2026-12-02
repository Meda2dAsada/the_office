package simulacion.recursos;

import agentes.AgenteOficina;
import java.util.concurrent.Semaphore;

public class ZonaDescanso {
    private final Semaphore cupos;
    private final Semaphore acceso = new Semaphore(1);
    private final boolean[] lugares;
    private int ocupados, esperando;

    public ZonaDescanso(int capacidad) {
        if (capacidad < 1) {
            throw new IllegalArgumentException("B7 debe tener al menos un lugar");
        }
        cupos = new Semaphore(capacidad);
        lugares = new boolean[capacidad];
    }

    public int entrar(AgenteOficina agente) throws InterruptedException {
        if (Thread.interrupted()) throw new InterruptedException();

        if (!cupos.tryAcquire()) {
            agente.cambiarEstado("Esperar cupo en B7 (afuera)");
            actualizarEspera(1);
            try {
                cupos.acquire();
            } finally {
                actualizarEspera(-1);
            }
        }

        acceso.acquireUninterruptibly();
        try {
            for (int i = 0; i < lugares.length; i++) {
                if (!lugares[i]) {
                    lugares[i] = true;
                    ocupados++;
                    return i;
                }
            }
            cupos.release();
            throw new IllegalStateException("No hay lugar libre en B7");
        } finally {
            acceso.release();
        }
    }

    public void salir(int lugar) {
        acceso.acquireUninterruptibly();
        try {
            if (lugares[lugar]) {
                lugares[lugar] = false;
                ocupados--;
                cupos.release();
            }
        } finally {
            acceso.release();
        }
    }

    public int[] getDatos() {
        acceso.acquireUninterruptibly();
        try {
            return new int[]{ocupados, esperando};
        } finally {
            acceso.release();
        }
    }

    private void actualizarEspera(int cambio) {
        acceso.acquireUninterruptibly();
        try {
            esperando += cambio;
        } finally {
            acceso.release();
        }
    }
}
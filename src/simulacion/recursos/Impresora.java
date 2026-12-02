package simulacion.recursos;

import agentes.AgenteOficina;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class Impresora {
    private final ReentrantLock candado = new ReentrantLock(true);
    private final Condition disponible = candado.newCondition();
    private AgenteOficina usuario;
    private int esperando;

    public void ocupar(AgenteOficina agente) throws InterruptedException {
        candado.lockInterruptibly();
        try {
            while (usuario != null) {
                agente.cambiarEstado(
                        "Esperar aviso de B2 (sin ocupar impresora)");
                esperando++;

                try {
                    disponible.await();
                } finally {
                    esperando--;
                }
            }
            usuario = agente;
            agente.cambiarEstado("Ocupar B2");
        } finally {
            candado.unlock();
        }
    }

    public void liberar(AgenteOficina agente) {
        candado.lock();
        try {
            if (usuario == agente) {
                usuario = null;
                disponible.signalAll();
            }
        } finally {
            candado.unlock();
        }
    }

    public int[] getDatos() {
        candado.lock();
        try {
            return new int[]{
                    usuario == null ? 0 : 1,
                    esperando
            };
        } finally {
            candado.unlock();
        }
    }
}
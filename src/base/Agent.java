package base;

/**
 * Agente activo de la simulación. Las subclases implementan work() y usan
 * moveTo / changeAppearance / setOrder; no conocen sockets, clientes ni servidores.
 *
 * work() se invoca en bucle mientras el agente esté vivo, por lo que DEBE
 * bloquearse o esperar (p. ej. con pause()) cuando no tenga trabajo; de lo
 * contrario el bucle consumiría CPU sin descanso.
 */
public abstract class Agent extends SceneObject implements Runnable {

    // Protege solo el ciclo de vida (start/stop). Es un monitor distinto al
    // del estado gráfico, y nunca se mantiene durante work().
    private final Object lifecycleLock = new Object();

    private volatile boolean alive = false;
    private Thread thread;   // protegido por lifecycleLock

    public Agent(Sprite sprite, SpritePublisher publisher) {
        super(sprite, publisher);
    }

    // ---------------------------------------------------------------- Ciclo de vida

    @Override
    public void run() {   // ya NO es synchronized: no retiene el monitor del agente
        try {
            while (alive && !Thread.currentThread().isInterrupted()) {
                work();
            }
        } finally {
            synchronized (lifecycleLock) {
                if (thread == Thread.currentThread()) {
                    alive = false;
                    thread = null;
                }
            }

            // Última acción del hilo, ya marcado como terminado (isRunning() == false).
            try {
                onTerminated();
            } catch (RuntimeException e) {
                System.out.println("Error en onTerminated de " + getClass().getSimpleName() + ": " + e);
            }
        }
    }

    /**
     * Se ejecuta en el propio hilo del agente cuando su bucle termina. Es el lugar
     * para confirmar un traslado: el hilo del origen ya terminó. No debe bloquearse.
     */
    protected void onTerminated() { }

    public abstract void work();

    /** Publica el estado inicial y arranca el hilo. Si ya corre, no hace nada. */
    public void startAgent() {
        synchronized (lifecycleLock) {
            if (thread != null) return;

            alive = true;
            republishSprite();   // para que el agente aparezca en todas las pantallas

            thread = new Thread(this, getClass().getSimpleName() + "-" + getIndex());
            thread.setDaemon(true);
            thread.start();
        }
    }

    /** Solicita la detención: baja la bandera e interrumpe pausas/esperas. */
    public void stopAgent() {
        synchronized (lifecycleLock) {
            alive = false;
            if (thread != null) {
                thread.interrupt();
            }
        }
    }

    public boolean isRunning() {
        return alive;
    }

    /** Espera cooperativa. Devuelve false si fue interrumpido (el agente debería terminar). */
    protected boolean pause(long millis) {
        try {
            Thread.sleep(millis);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    // ---------------------------------------------------------------- API gráfica

    protected void moveTo(float x, float y) {
        modifySprite(current -> current.withPosition(x, y));
    }

    protected void changeAppearance(String path) {
        modifySprite(current -> current.withAppearance(path));
    }

    protected void setOrder(float order) {
        modifySprite(current -> current.withOrder(order));
    }

    protected void publishSprite() {
        republishSprite();
    }
}

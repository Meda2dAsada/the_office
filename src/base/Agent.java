package base;

public abstract class Agent extends SceneObject implements Runnable {
    public boolean alive = false;
    public Agent(Sprite sprite) {
        super(sprite);
    }

    @Override
    public synchronized void run() {
        while (alive) {
            work();
        }
    }

    public abstract void work();

    public void startAgent() {
        alive = true;
        Thread thread = new Thread(this);
        thread.start();
    }
}

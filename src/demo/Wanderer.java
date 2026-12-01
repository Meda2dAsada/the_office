package demo;

import base.Agent;
import base.Sprite;
import base.SpritePublisher;

import java.util.Random;

/**
 * Agente de ejemplo: se mueve al azar. Observa que NO conoce sockets, Client
 * ni Server; solo llama a moveTo().
 */
public class Wanderer extends Agent {

    private final Random random = new Random();
    private final long periodMs;

    public Wanderer(Sprite sprite, SpritePublisher publisher, long periodMs) {
        super(sprite, publisher);
        this.periodMs = periodMs;
    }

    @Override
    public void work() {
        Sprite current = getSprite();

        float x = clamp(current.getX() + (random.nextInt(21) - 10) * 4, 0, 740);
        float y = clamp(current.getY() + (random.nextInt(21) - 10) * 4, 0, 520);

        moveTo(x, y);     // actualiza el estado y lo publica

        pause(periodMs);  // evita el ciclo ocupado
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}

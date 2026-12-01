package office.graphics;

import base.Agent;
import base.Sprite;
import base.SpritePublisher;

import java.awt.Point;
import java.util.List;

/**
 * Agente animado puro sobre {@link base.Agent} que sigue paso a paso las reglas
 * de README_GRAFICA.md:
 *  - Solo publica mediante moveTo, changeAppearance y setOrder (nunca toca Window/Panel).
 *  - Camina en pasos pequeños con pause(50) para animar con fluidez (~20 pasos/s).
 *  - Aplica Y-sorting automático con setOrder(feetY) al moverse.
 */
public class AnimatedOfficeAgent extends Agent {

    private final List<Point> route;
    private final String idleSprite;
    private final String walk1Sprite;
    private final String walk2Sprite;
    private final String workSprite;
    private final float stepPx;
    private final long stepPauseMs;
    private final long stationDwellMs;

    private int waypointIndex = 0;
    private int frameCounter = 0;

    public AnimatedOfficeAgent(int spriteIndex, SpritePublisher publisher,
                               List<Point> route,
                               String idleSprite, String walk1Sprite, String walk2Sprite, String workSprite,
                               float stepPx, long stepPauseMs, long stationDwellMs) {
        super(initialSprite(idleSprite, route.get(0), spriteIndex), publisher);
        this.route = List.copyOf(route);
        this.idleSprite = idleSprite;
        this.walk1Sprite = walk1Sprite;
        this.walk2Sprite = walk2Sprite;
        this.workSprite = workSprite;
        this.stepPx = Math.max(1f, stepPx);
        this.stepPauseMs = Math.max(20L, stepPauseMs);
        this.stationDwellMs = Math.max(100L, stationDwellMs);
    }

    private static Sprite initialSprite(String path, Point feetPos, int index) {
        float x = feetPos.x - SpriteCatalog.CHAR_WIDTH / 2f;
        float y = feetPos.y - SpriteCatalog.CHAR_HEIGHT + 4f;
        return new Sprite(path, x, y, feetPos.y, index);
    }

    @Override
    public void work() {
        Point target = route.get(waypointIndex);
        float targetTopX = target.x - SpriteCatalog.CHAR_WIDTH / 2f;
        float targetTopY = target.y - SpriteCatalog.CHAR_HEIGHT + 4f;

        Sprite cur = getSprite();
        float dx = targetTopX - cur.getX();
        float dy = targetTopY - cur.getY();
        float dist = (float) Math.hypot(dx, dy);

        if (dist <= stepPx) {
            moveTo(targetTopX, targetTopY);
            setOrder(target.y);
            changeAppearance(workSprite);
            if (!pause(stationDwellMs)) return;

            changeAppearance(idleSprite);
            waypointIndex = (waypointIndex + 1) % route.size();
            return;
        }

        float nextX = cur.getX() + (dx / dist) * stepPx;
        float nextY = cur.getY() + (dy / dist) * stepPx;
        float feetY = nextY + SpriteCatalog.CHAR_HEIGHT - 4f;

        moveTo(nextX, nextY);
        setOrder(feetY);
        if (frameCounter++ % 3 == 0) {
            changeAppearance((frameCounter / 3) % 2 == 0 ? walk1Sprite : walk2Sprite);
        }
        pause(stepPauseMs);
    }
}

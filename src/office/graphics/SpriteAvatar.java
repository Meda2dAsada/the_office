package office.graphics;

import base.SceneObject;
import base.Sprite;
import base.SpritePublisher;

/**
 * Entidad gráfica sobre {@link SceneObject} que alinea automáticamente las
 * coordenadas lógicas (centro o pies) a la esquina superior izquierda que usa
 * {@link base.Panel}, aplica depth-sorting por eje Y (setOrder(y)) y publica
 * siempre a través del {@link SpritePublisher} inyectado.
 */
public class SpriteAvatar extends SceneObject {

    public enum Anchor {
        CENTER,
        FEET
    }

    private final int width;
    private final int height;
    private final Anchor anchor;
    private final boolean ySorted;
    private volatile boolean hidden = false;

    public SpriteAvatar(String initialPath, float anchorX, float anchorY,
                        int width, int height, Anchor anchor,
                        float initialOrder, boolean ySorted,
                        int index, SpritePublisher publisher) {
        super(new Sprite(
                initialPath,
                toTopLeftX(anchorX, width),
                toTopLeftY(anchorY, height, anchor),
                ySorted ? anchorY : initialOrder,
                index
        ), publisher);
        this.width = width;
        this.height = height;
        this.anchor = anchor;
        this.ySorted = ySorted;
    }

    /** Crea un avatar estándar de personaje pixel art (36x44) anclado en los pies y ordenado por Y. */
    public static SpriteAvatar forCharacter(String initialPath, float feetX, float feetY,
                                            int index, SpritePublisher publisher) {
        return new SpriteAvatar(
                initialPath, feetX, feetY,
                SpriteCatalog.CHAR_WIDTH, SpriteCatalog.CHAR_HEIGHT,
                Anchor.FEET, feetY, true, index, publisher
        );
    }

    /** Crea un elemento de mobiliario/estación anclado por su centro con order fijo. */
    public static SpriteAvatar forProp(String initialPath, float centerX, float centerY,
                                       int width, int height, float order,
                                       int index, SpritePublisher publisher) {
        return new SpriteAvatar(
                initialPath, centerX, centerY,
                width, height, Anchor.CENTER, order, false, index, publisher
        );
    }

    /** Publica la instantánea actual en la escena distribuida. */
    public void publishNow() {
        republishSprite();
    }

    /** Mueve el sprite a nuevas coordenadas lógicas y actualiza su z-order si aplica. */
    public void moveToAnchor(float anchorX, float anchorY) {
        hidden = false;
        float topLeftX = toTopLeftX(anchorX, width);
        float topLeftY = toTopLeftY(anchorY, height, anchor);
        modifySprite(current -> {
            Sprite moved = current.withPosition(topLeftX, topLeftY);
            return ySorted ? moved.withOrder(anchorY) : moved;
        });
    }

    /**
     * Transición atómica en un solo mensaje de red: actualiza posición, cuadro
     * de animación y orden Y en una sola publicación.
     */
    public void moveAndAnimate(float anchorX, float anchorY, String spritePath) {
        hidden = false;
        float topLeftX = toTopLeftX(anchorX, width);
        float topLeftY = toTopLeftY(anchorY, height, anchor);
        modifySprite(current -> new Sprite(
                spritePath,
                topLeftX,
                topLeftY,
                ySorted ? anchorY : current.getOrder(),
                current.getIndex()
        ));
    }

    /** Cambia el cuadro de animación solo si difiere del actual (evita mensajes redundantes). */
    public void changeAppearance(String spritePath) {
        if (hidden || spritePath == null) return;
        Sprite current = getSprite();
        if (current.getSprite().equals(spritePath)) return;
        modifySprite(s -> s.withAppearance(spritePath));
    }

    /** Cambia el orden de dibujo explícitamente. */
    public void setOrder(float order) {
        modifySprite(s -> s.withOrder(order));
    }

    /**
     * Oculta el sprite en TODAS las pantallas sin modificar el protocolo:
     * lo mueve fuera del área visible y lo cambia a imagen transparente 1x1
     * (ver README_GRAFICA.md, sección 2).
     */
    public void hide() {
        hidden = true;
        modifySprite(current -> new Sprite(
                SpriteCatalog.TRANSPARENT, -100f, -100f, -200f, current.getIndex()
        ));
    }

    public boolean isHidden() {
        return hidden;
    }

    private static float toTopLeftX(float anchorX, int width) {
        return anchorX - width / 2f;
    }

    private static float toTopLeftY(float anchorY, int height, Anchor anchor) {
        return (anchor == Anchor.FEET) ? (anchorY - height + 4f) : (anchorY - height / 2f);
    }
}

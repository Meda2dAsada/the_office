package base;

/**
 * Estado gráfico de un objeto de la escena. Es INMUTABLE: para "cambiar" un
 * sprite se crea otro con {@link #withPosition}, {@link #withAppearance} o
 * {@link #withOrder}. Así, un hilo puede serializarlo o dibujarlo mientras
 * otro prepara la siguiente versión, sin necesidad de bloqueos.
 *
 * Formato de intercambio (sin cambios): ruta//x//y//order//index
 */
public final class Sprite {

    private static final String SEPARATOR = "//";

    private final String sprite;   // ruta de la imagen
    private final float x;
    private final float y;
    private final float order;     // mayor valor = se dibuja encima
    private final int index;       // identidad global (ver SpriteIds)

    public Sprite(String sprite, float x, float y, float order, int index) {
        validatePath(sprite);
        requireFinite(x, "x");
        requireFinite(y, "y");
        requireFinite(order, "order");

        this.sprite = sprite;
        this.x = x;
        this.y = y;
        this.order = order;
        this.index = index;
    }

    // El protocolo usa "//" como separador y una línea por mensaje: la ruta
    // no puede contenerlos, ni terminar en "/" (generaría "///" ambiguo).
    private static void validatePath(String path) {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("La ruta del sprite está vacía");
        }
        if (path.contains(SEPARATOR)) {
            throw new IllegalArgumentException("La ruta no puede contener '//': " + path);
        }
        if (path.endsWith("/")) {
            throw new IllegalArgumentException("La ruta no puede terminar en '/': " + path);
        }
        if (path.indexOf('\n') >= 0 || path.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("La ruta no puede contener saltos de línea");
        }
    }

    private static void requireFinite(float value, String name) {
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            throw new IllegalArgumentException(name + " debe ser un número finito");
        }
    }

    public String getSprite() { return sprite; }
    public float getX() { return x; }
    public float getY() { return y; }
    public float getOrder() { return order; }
    public int getIndex() { return index; }

    // Copias con un campo distinto. El index (identidad) nunca cambia.
    public Sprite withPosition(float newX, float newY) {
        return new Sprite(sprite, newX, newY, order, index);
    }

    public Sprite withAppearance(String newPath) {
        return new Sprite(newPath, x, y, order, index);
    }

    public Sprite withOrder(float newOrder) {
        return new Sprite(sprite, x, y, newOrder, index);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Sprite)) return false;
        Sprite other = (Sprite) o;
        return index == other.index
                && Float.compare(x, other.x) == 0
                && Float.compare(y, other.y) == 0
                && Float.compare(order, other.order) == 0
                && sprite.equals(other.sprite);
    }

    @Override
    public int hashCode() {
        int result = sprite.hashCode();
        result = 31 * result + Float.hashCode(x);
        result = 31 * result + Float.hashCode(y);
        result = 31 * result + Float.hashCode(order);
        result = 31 * result + index;
        return result;
    }

    @Override
    public String toString() {
        return "Sprite(" + toSubmissionFormat(this) + ")";
    }

    public static String toSubmissionFormat(Sprite sprite) {
        // sprite, x, y, zorder, index
        return sprite.sprite + SEPARATOR
                + sprite.x + SEPARATOR
                + sprite.y + SEPARATOR
                + sprite.order + SEPARATOR
                + sprite.index;
    }

    /** Devuelve null si el mensaje es inválido (nunca lanza excepción). */
    public static Sprite fromSubmissionFormat(String format) {
        if (format == null) {
            return null;
        }

        String[] split = format.split(SEPARATOR, -1);

        if (split.length != 5) {
            return null;
        }

        try {
            return new Sprite(
                    split[0],
                    Float.parseFloat(split[1]),
                    Float.parseFloat(split[2]),
                    Float.parseFloat(split[3]),
                    Integer.parseInt(split[4])
            );
        } catch (IllegalArgumentException e) {
            // Incluye NumberFormatException y validaciones del constructor.
            return null;
        }
    }
}

package base;

import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * Objeto de la escena. Separa dos cosas:
 *   - ESTADO gráfico: el Sprite actual (inmutable, protegido por el monitor del objeto).
 *   - MECANISMO de comunicación: un SpritePublisher inyectado por constructor.
 *
 * Ya no existe ninguna referencia estática a Server: cada objeto recibe el
 * publicador que le corresponde (el Server en la matriz, el Client en la sucursal).
 */
public class SceneObject {

    private final SpritePublisher publisher;
    private final int index;   // identidad: no cambia aunque cambie el sprite

    private Sprite sprite;     // protegido por synchronized(this)

    public SceneObject(Sprite sprite, SpritePublisher publisher) {
        this.sprite = Objects.requireNonNull(sprite, "sprite");
        this.publisher = Objects.requireNonNull(publisher, "publisher");
        this.index = sprite.getIndex();
    }

    public final int getIndex() {
        return index;
    }

    /** Instantánea inmutable del estado actual. */
    public final synchronized Sprite getSprite() {
        return sprite;
    }

    /**
     * Transición atómica: calcula el nuevo sprite a partir del actual, lo
     * guarda y lo publica, todo bajo el monitor del objeto.
     *
     * Publicar dentro del monitor es seguro porque SpritePublisher.publish()
     * no hace E/S bloqueante (solo encola), y es necesario para que dos hilos
     * que modifican el mismo objeto no publiquen sus versiones en orden inverso.
     */
    protected final synchronized void modifySprite(UnaryOperator<Sprite> change) {
        Sprite next = Objects.requireNonNull(change.apply(sprite), "nuevo sprite");
        if (next.getIndex() != index) {
            throw new IllegalArgumentException("La identidad (index) de un objeto no puede cambiar");
        }
        sprite = next;
        publisher.publish(next);
    }

    /** Publica el estado actual sin modificarlo. */
    protected final synchronized void republishSprite() {
        publisher.publish(sprite);
    }
}

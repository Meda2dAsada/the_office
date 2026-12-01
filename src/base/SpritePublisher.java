package base;

/**
 * Abstracción que permite a un objeto publicar su representación gráfica sin
 * saber cómo viaja el cambio.
 *
 *  - Matriz   -> {@link Server}: actualiza su ventana y distribuye a los clientes.
 *  - Sucursal -> {@link Client}: actualiza su ventana y envía al servidor.
 *
 * CONTRATO:
 *  - Recibe una instantánea (Sprite es inmutable).
 *  - NO debe bloquearse en operaciones de red: solo actualiza estado en
 *    memoria y encola. Gracias a esto es seguro llamarlo mientras se mantiene
 *    el monitor de un agente, lo que preserva el orden de sus actualizaciones.
 */
@FunctionalInterface
public interface SpritePublisher {
    void publish(Sprite sprite);
}

package base;

/**
 * Lo que la aplicación de una sede implementa para reaccionar a la infraestructura.
 * Los métodos se invocan en el hilo lector del Client: deben ser rápidos y no
 * bloquearse (crear objetos, arrancar hilos, actualizar la ventana).
 *
 * El Client garantiza idempotencia: cada traslado dispara como máximo UNA vez
 * onTransferPrepare y UNA vez onTransferActivate, aunque el servidor reenvíe mensajes.
 */
public interface SiteListener {

    /** La simulación global pasó a estar activa (ambas sedes conectadas y listas) o dejó de estarlo. */
    default void onGlobalState(boolean active) { }

    /**
     * Preparar al agente en esta sede SIN activarlo (sin hilo, sin mostrarlo).
     * Si lanza una excepción, el traslado no se confirma.
     */
    default void onTransferPrepare(TransferData data) { }

    /** El origen ya cerró su hilo y autorizó: activar UN solo hilo con el mismo ID y estado. */
    default void onTransferActivate(TransferData data) { }

    /** El origen canceló el traslado antes de autorizarlo: descartar lo preparado. */
    default void onTransferAbort(String transferId) { }
}

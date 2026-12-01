package base;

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

package base;

/**
 * Manejador, en la sede ORIGEN, de un traslado en curso. Se obtiene con
 * Client.beginTransfer(). Secuencia correcta (diagrama "Traslado entre computadoras"):
 *
 *   1. (el agente ya está detenido y marcado EN_TRASLADO)
 *   2. transfer = client.beginTransfer(id, destino, datos)    // solicita preparar al destino
 *   3. transfer.awaitPrepared()                              // espera la confirmación del MISMO traslado
 *   4. retirar la representación local y terminar el hilo del agente
 *   5. transfer.commit()                                     // ya terminó el hilo: autoriza al destino
 *
 * Si algo falla antes del paso 5 se llama a abort(). Tras una desconexión,
 * el Client reintenta el MISMO identificador; nunca se crea otro traslado.
 */
public final class OutgoingTransfer {

    public enum State { PENDING, PREPARED, COMMITTING, COMMITTED, ACTIVATED, ABORTED }

    private final Client client;
    private final TransferData data;

    State state = State.PENDING;   // protegido por el candado del Client

    OutgoingTransfer(Client client, TransferData data) {
        this.client = client;
        this.data = data;
    }

    public TransferData getData() {
        return data;
    }

    public State getState() {
        return client.stateOf(this);
    }

    /** Espera, sin ciclo ocupado, a que el destino confirme que está preparado. */
    public void awaitPrepared() throws InterruptedException {
        client.awaitPrepared(this, 0);
    }

    /** Igual, con límite de tiempo (0 = sin límite). Devuelve false si venció. */
    public boolean awaitPrepared(long timeoutMs) throws InterruptedException {
        return client.awaitPrepared(this, timeoutMs);
    }

    /** Autoriza la continuación en el destino. Solo después de que el hilo local terminó. No bloquea. */
    public void commit() {
        client.commit(this);
    }

    /** Cancela el traslado (solo antes de commit). No bloquea. */
    public void abort() {
        client.abort(this);
    }
}

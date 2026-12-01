package base;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Datos de un traslado de un agente entre sedes: SOLO datos para continuarlo
 * (identificador, perfil, solicitud, estado...), nunca el objeto Thread.
 * El contenido de 'payload' lo define la aplicación; la infraestructura solo lo transporta.
 */
public final class TransferData {

    private final String transferId;
    private final Site from;
    private final Site to;
    private final List<String> payload;

    public TransferData(String transferId, Site from, Site to, List<String> payload) {
        if (transferId == null || transferId.isEmpty()) {
            throw new IllegalArgumentException("El identificador de traslado está vacío");
        }
        this.transferId = transferId;
        this.from = Objects.requireNonNull(from, "from");
        this.to = Objects.requireNonNull(to, "to");
        if (from == to) {
            throw new IllegalArgumentException("Origen y destino deben ser distintos");
        }
        this.payload = Collections.unmodifiableList(new java.util.ArrayList<>(payload));
    }

    public String getTransferId() { return transferId; }
    public Site getFrom() { return from; }
    public Site getTo() { return to; }
    public List<String> getPayload() { return payload; }

    @Override
    public String toString() {
        return "Transfer(" + transferId + " " + from + "->" + to + " " + payload + ")";
    }
}

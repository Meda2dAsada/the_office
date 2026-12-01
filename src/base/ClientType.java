package base;

public enum ClientType {
    //SPECIAL("special"),
    DIRECTIONAL("directional"),     // solo recibe
    BIDIRECTIONAL("bidirectional"); // recibe y envía

    private final String value;

    ClientType(String value) {
        this.value = value;
    }

    /** Solo BIDIRECTIONAL puede enviar actualizaciones al servidor. */
    public boolean canSend() {
        return this == BIDIRECTIONAL;
    }

    @Override
    public String toString() {
        return this.value;
    }

    public static ClientType fromValue(String value) {
        for (ClientType clientType : ClientType.values()) {
            if (clientType.value.equals(value)) {
                return clientType;
            }
        }
        return null;
    }
}

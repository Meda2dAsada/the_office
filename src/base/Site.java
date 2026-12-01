package base;

/**
 * Las dos simulaciones locales que forman la simulación global.
 * Cada una corre en su propia computadora y tiene su propia escena y ventana.
 */
public enum Site {
    OFFICE("office"),   // A: oficina matriz (interior de la oficina)
    STREET("street");   // B: calle o lobby, de donde llegan los clientes

    private final String value;

    Site(String value) {
        this.value = value;
    }

    public Site other() {
        return this == OFFICE ? STREET : OFFICE;
    }

    @Override
    public String toString() {
        return value;
    }

    /** Devuelve null si el valor no corresponde a ninguna sede. */
    public static Site fromValue(String value) {
        for (Site site : values()) {
            if (site.value.equals(value)) {
                return site;
            }
        }
        return null;
    }
}

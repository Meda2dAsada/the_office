package base;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Generador de identificadores LOCALES de sprite. Cada computadora tiene su propia
 * escena, así que el index de un sprite solo identifica algo dentro de su ventana.
 * La identidad que viaja entre sedes (p. ej. un cliente trasladado) es el ID del
 * agente, no el index del sprite: al llegar a otra sede se le asigna un index local nuevo.
 *
 * Convención: index = siteId * 1_000_000 + contadorLocal (0 = oficina, 1 = calle).
 */
public final class SpriteIds {

    public static final int SITE_RANGE = 1_000_000;
    public static final int OFFICE = 0;
    public static final int STREET = 1;

    private final int siteId;
    private final AtomicInteger counter = new AtomicInteger(0);

    public SpriteIds(int siteId) {
        if (siteId < 0 || siteId >= Integer.MAX_VALUE / SITE_RANGE) {
            throw new IllegalArgumentException("siteId fuera de rango: " + siteId);
        }
        this.siteId = siteId;
    }

    public int next() {
        int n = counter.getAndIncrement();
        if (n >= SITE_RANGE) {
            throw new IllegalStateException("Se agotó el rango de índices de la sede " + siteId);
        }
        return siteId * SITE_RANGE + n;
    }

    public static int siteOf(int index) {
        return index / SITE_RANGE;
    }
}

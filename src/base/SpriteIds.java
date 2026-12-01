package base;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Generador de identificadores de sprite sin colisiones entre computadoras.
 *
 * Convención: index = siteId * 1_000_000 + contadorLocal
 *   - siteId 0 = matriz, 1 = sucursal (cada sede nueva usa otro valor).
 *   - Cada sede solo genera índices dentro de su propio rango, así que dos
 *     sedes no pueden crear el mismo índice sin coordinarse.
 *   - Cabe en un int y no cambia el protocolo ruta//x//y//order//index.
 */
public final class SpriteIds {

    public static final int SITE_RANGE = 1_000_000;
    public static final int HEADQUARTERS = 0;
    public static final int BRANCH = 1;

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

package office.graphics;

import base.Sprite;
import base.SpriteIds;
import base.SpritePublisher;

/**
 * Publica desde la Matriz el plano base de la oficina (order = -100) y todo
 * el mobiliario / estaciones B1-B7 (order bajo).
 *
 * También mantiene referencias a las estaciones interactivas (impresora B2,
 * bandejas B4/B5/B6 y puerta de acceso a sucursal) para reflejar su estado
 * en vivo en todas las pantallas conectadas usando únicamente SpritePublisher.
 */
public final class OfficeScenePublisher {

    private final SpritePublisher publisher;
    private final SpriteIds ids;

    private SpriteAvatar printerProp;
    private SpriteAvatar b4TrayProp;
    private SpriteAvatar b5TrayProp;
    private SpriteAvatar b6TrayProp;
    private SpriteAvatar branchDoorProp;

    private boolean published = false;

    public OfficeScenePublisher(SpritePublisher publisher, SpriteIds ids) {
        this.publisher = publisher;
        this.ids = ids;
    }

    /**
     * Publica una sola vez el plano y el mobiliario de fábrica desde la Matriz.
     * El servidor conserva este estado y lo entrega en el snapshot inicial a
     * cualquier sucursal que se conecte o reconecte.
     */
    public synchronized void publishStaticScene() {
        if (published) return;
        published = true;

        // 1. Plano de fondo (order = -100)
        publisher.publish(new Sprite(SpriteCatalog.OFFICE_BG, 0f, 0f, -100f, ids.next()));

        // 2. Alfombra y postes de fila B3 (order = -80, debajo de personajes)
        publishStaticProp(SpriteCatalog.QUEUE_MAT, 145f, 108f, 92, 56, -80f);

        // 3. Puerta de elevador / Acceso a Sucursal (dinámica, order = -70)
        branchDoorProp = createAndPublishProp(SpriteCatalog.BRANCH_DOOR_IDLE, 706f, 62f, 76, 42, -70f);

        // 4. Mobiliario estático (order = -45 a -35)
        publishStaticProp(SpriteCatalog.WAIT_CHAIRS, 188f, 198f, 116, 42, -45f);
        publishStaticProp(SpriteCatalog.DESK_RECEPTION, 276f, 108f, 42, 90, -40f);
        publishStaticProp(SpriteCatalog.DESK_SELLER, 526f, 102f, 96, 54, -40f);
        publishStaticProp(SpriteCatalog.DESK_SUPERVISOR, 368f, 344f, 96, 56, -40f);
        publishStaticProp(SpriteCatalog.DESK_ADMIN, 368f, 476f, 92, 54, -40f);
        publishStaticProp(SpriteCatalog.REST_LOUNGE, 680f, 346f, 152, 58, -45f);

        // 5. Estaciones dinámicas: bandejas B4, B5, B6 e impresora B2
        b4TrayProp = createAndPublishProp(SpriteCatalog.TRAY_EMPTY, 398f, 92f, 48, 38, -40f);
        b5TrayProp = createAndPublishProp(SpriteCatalog.TRAY_EMPTY, 526f, 232f, 48, 38, -40f);
        b6TrayProp = createAndPublishProp(SpriteCatalog.TRAY_EMPTY, 526f, 360f, 48, 38, -40f);
        printerProp = createAndPublishProp(SpriteCatalog.PRINTER_IDLE, 704f, 212f, 64, 54, -35f);

        // 6. Plantas decorativas en esquinas
        publishStaticProp(SpriteCatalog.PLANT, 32f, 168f, 30, 38, -35f);
        publishStaticProp(SpriteCatalog.PLANT, 212f, 316f, 30, 38, -35f);
        publishStaticProp(SpriteCatalog.PLANT, 206f, 522f, 30, 38, -35f);
        publishStaticProp(SpriteCatalog.PLANT, 750f, 156f, 30, 38, -35f);
        publishStaticProp(SpriteCatalog.PLANT, 750f, 266f, 30, 38, -35f);
    }

    /**
     * Actualiza la apariencia visual de impresora B2, bandejas B4/B5/B6 y
     * puerta de sucursal. Solo envía mensajes de red cuando cambia el estado visual.
     */
    public void updateDynamicProps(boolean printerBusy,
                                   int b4Count, int b4Cap,
                                   int b5Count, int b5Cap,
                                   int b6Count, int b6Cap,
                                   boolean branchConnected) {
        if (!published) return;

        printerProp.changeAppearance(printerBusy ? SpriteCatalog.PRINTER_BUSY : SpriteCatalog.PRINTER_IDLE);
        b4TrayProp.changeAppearance(traySpriteFor(b4Count, b4Cap));
        b5TrayProp.changeAppearance(traySpriteFor(b5Count, b5Cap));
        b6TrayProp.changeAppearance(traySpriteFor(b6Count, b6Cap));
        branchDoorProp.changeAppearance(branchConnected ? SpriteCatalog.BRANCH_DOOR_ACTIVE : SpriteCatalog.BRANCH_DOOR_IDLE);
    }

    private static String traySpriteFor(int count, int cap) {
        if (count <= 0) return SpriteCatalog.TRAY_EMPTY;
        if (count >= Math.max(1, cap)) return SpriteCatalog.TRAY_FULL;
        return SpriteCatalog.TRAY_LOW;
    }

    private void publishStaticProp(String path, float cx, float cy, int w, int h, float order) {
        publisher.publish(new Sprite(path, cx - w / 2f, cy - h / 2f, order, ids.next()));
    }

    private SpriteAvatar createAndPublishProp(String path, float cx, float cy, int w, int h, float order) {
        SpriteAvatar prop = SpriteAvatar.forProp(path, cx, cy, w, h, order, ids.next(), publisher);
        prop.publishNow();
        return prop;
    }
}

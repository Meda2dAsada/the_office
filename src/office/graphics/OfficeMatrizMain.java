package office.graphics;

import office.model.OfficeLayout;

import java.util.List;

/**
 * Launcher gráfico independiente para la Matriz (ventana Window 800x600).
 * Sigue literalmente el flujo de README_GRAFICA.md:
 *   Window (EDT) -> precarga sprites/ -> Server -> fondo/mobiliario -> agentes Matriz.
 *
 * Uso: java -cp out office.graphics.OfficeMatrizMain [puerto]
 */
public final class OfficeMatrizMain {

    public static void main(String[] args) {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 5000;

        DistributedGraphicsSession session =
                DistributedGraphicsSession.startMatriz("The Office WTC - Matriz (Pixel Art)", port, true);

        // Agentes animados de la Matriz (índices SpriteIds.HEADQUARTERS)
        new AnimatedOfficeAgent(
                session.nextSpriteId(), session.getPublisher(),
                List.of(OfficeLayout.RECEPTIONIST_DESK, OfficeLayout.B4_TRAY, OfficeLayout.RECEPTIONIST_DESK, OfficeLayout.B7_REST),
                SpriteCatalog.RECEPTIONIST_IDLE, SpriteCatalog.RECEPTIONIST_WALK1,
                SpriteCatalog.RECEPTIONIST_WALK2, SpriteCatalog.RECEPTIONIST_WORK,
                4f, 50L, 1200L
        ).startAgent();

        new AnimatedOfficeAgent(
                session.nextSpriteId(), session.getPublisher(),
                List.of(OfficeLayout.SELLER_DESK, OfficeLayout.B4_TRAY, OfficeLayout.SELLER_DESK, OfficeLayout.B2_PRINTER, OfficeLayout.B5_TRAY),
                SpriteCatalog.SELLER_IDLE, SpriteCatalog.SELLER_WALK1,
                SpriteCatalog.SELLER_WALK2, SpriteCatalog.SELLER_WORK,
                4f, 50L, 1100L
        ).startAgent();

        new AnimatedOfficeAgent(
                session.nextSpriteId(), session.getPublisher(),
                List.of(OfficeLayout.SUPERVISOR_DESK, OfficeLayout.B5_TRAY, OfficeLayout.SUPERVISOR_DESK, OfficeLayout.B6_TRAY, OfficeLayout.B7_REST),
                SpriteCatalog.SUPERVISOR_IDLE, SpriteCatalog.SUPERVISOR_WALK1,
                SpriteCatalog.SUPERVISOR_WALK2, SpriteCatalog.SUPERVISOR_WORK,
                3.5f, 55L, 1400L
        ).startAgent();

        new AnimatedOfficeAgent(
                session.nextSpriteId(), session.getPublisher(),
                List.of(OfficeLayout.ADMIN_DESK, OfficeLayout.B6_TRAY, OfficeLayout.B2_PRINTER, OfficeLayout.ADMIN_DESK),
                SpriteCatalog.ADMIN_IDLE, SpriteCatalog.ADMIN_WALK1,
                SpriteCatalog.ADMIN_WALK2, SpriteCatalog.ADMIN_WORK,
                3.8f, 55L, 1200L
        ).startAgent();

        new AnimatedOfficeAgent(
                session.nextSpriteId(), session.getPublisher(),
                List.of(OfficeLayout.ENTRANCE, OfficeLayout.B3_QUEUE, OfficeLayout.B1_RECEPTION, OfficeLayout.CLIENT_WAIT_AREA, OfficeLayout.EXIT),
                SpriteCatalog.CLIENT_A_IDLE, SpriteCatalog.CLIENT_A_WALK1,
                SpriteCatalog.CLIENT_A_WALK2, SpriteCatalog.CLIENT_A_OK,
                4f, 50L, 1000L
        ).startAgent();
    }
}

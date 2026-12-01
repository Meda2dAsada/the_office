package office.graphics;

import office.model.OfficeLayout;

import java.util.List;

/**
 * Launcher gráfico independiente para la Sucursal (ventana Window 800x600).
 * Sigue literalmente el flujo de README_GRAFICA.md:
 *   Window (EDT) -> precarga sprites/ -> Client BIDIRECTIONAL -> agentes Sucursal.
 *
 * No publica el fondo: recibe la oficina completa desde la Matriz al conectar
 * y comparte sus propios agentes (Dwight + Cliente Sucursal) con la Matriz.
 *
 * Uso: java -cp out office.graphics.OfficeSucursalMain [host] [puerto]
 */
public final class OfficeSucursalMain {

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 5000;

        DistributedGraphicsSession session =
                DistributedGraphicsSession.startSucursal("The Office WTC - Sucursal (Pixel Art)", host, port, true);

        // Vendedor de Sucursal (Dwight, índices SpriteIds.BRANCH)
        new AnimatedOfficeAgent(
                session.nextSpriteId(), session.getPublisher(),
                List.of(OfficeLayout.BRANCH_GATE, OfficeLayout.SELLER_DESK, OfficeLayout.B2_PRINTER, OfficeLayout.B5_TRAY, OfficeLayout.B7_REST),
                SpriteCatalog.SELLER_BRANCH_IDLE, SpriteCatalog.SELLER_BRANCH_WALK1,
                SpriteCatalog.SELLER_BRANCH_WALK2, SpriteCatalog.SELLER_BRANCH_WORK,
                4f, 50L, 1100L
        ).startAgent();

        // Cliente adicional originado en Sucursal
        new AnimatedOfficeAgent(
                session.nextSpriteId(), session.getPublisher(),
                List.of(OfficeLayout.ENTRANCE, OfficeLayout.B3_QUEUE, OfficeLayout.B1_RECEPTION, OfficeLayout.CLIENT_WAIT_AREA, OfficeLayout.EXIT),
                SpriteCatalog.CLIENT_B_IDLE, SpriteCatalog.CLIENT_B_WALK1,
                SpriteCatalog.CLIENT_B_WALK2, SpriteCatalog.CLIENT_B_WAIT,
                4f, 55L, 1100L
        ).startAgent();
    }
}

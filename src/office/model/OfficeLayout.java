package office.model;

import java.awt.Point;

/**
 * Coordenadas logicas (sobre el area util 784x561 de base.Panel / base.Window)
 * de las estaciones y zonas de la oficina "The Office WTC".
 */
public final class OfficeLayout {
    public static final int CANVAS_WIDTH = 784;
    public static final int CANVAS_HEIGHT = 561;

    public static final Point ENTRANCE = new Point(48, 108);
    public static final Point B3_QUEUE = new Point(145, 108);
    public static final Point B1_RECEPTION = new Point(242, 108);
    public static final Point CLIENT_WAIT_AREA = new Point(188, 232);
    public static final Point EXIT = new Point(58, 486);

    public static final Point RECEPTIONIST_DESK = new Point(314, 108);
    public static final Point B4_TRAY = new Point(398, 118);

    public static final Point SELLER_DESK = new Point(526, 144);
    public static final Point B2_PRINTER = new Point(668, 228);
    public static final Point B5_TRAY = new Point(526, 256);

    public static final Point SUPERVISOR_DESK = new Point(368, 384);
    public static final Point B6_TRAY = new Point(526, 384);
    public static final Point ADMIN_DESK = new Point(368, 514);

    public static final Point B7_REST = new Point(682, 428);
    public static final Point BRANCH_GATE = new Point(706, 116);

    private OfficeLayout() {}
}

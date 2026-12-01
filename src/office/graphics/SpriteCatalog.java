package office.graphics;

import java.util.List;

/**
 * Catálogo centralizado de rutas relativas de sprites (sin '//' ni '/' final)
 * y dimensiones estándar para "The Office WTC".
 *
 * Todas las rutas se resuelven desde el directorio de trabajo (sprites/...)
 * o como recurso empaquetado si se ejecuta desde un .jar.
 */
public final class SpriteCatalog {

    // Dimensiones estándar del plano y de los personajes (pixel art 2x)
    public static final int BG_WIDTH = 784;
    public static final int BG_HEIGHT = 561;

    public static final int CHAR_WIDTH = 36;
    public static final int CHAR_HEIGHT = 44;

    // Fondo principal (publicado por la Matriz con order = -100)
    public static final String OFFICE_BG = "sprites/office_bg.png";

    // Transparente 1x1 para ocultar sprites finalizados en todas las pantallas
    public static final String TRANSPARENT = "sprites/transparent.png";

    // Mobiliario y estaciones (order bajo, publicado por la Matriz)
    public static final String DESK_RECEPTION = "sprites/desk_reception.png";
    public static final String QUEUE_MAT = "sprites/queue_mat.png";
    public static final String WAIT_CHAIRS = "sprites/wait_chairs.png";
    public static final String DESK_SELLER = "sprites/desk_seller.png";
    public static final String DESK_SUPERVISOR = "sprites/desk_supervisor.png";
    public static final String DESK_ADMIN = "sprites/desk_admin.png";
    public static final String REST_LOUNGE = "sprites/rest_lounge.png";
    public static final String PLANT = "sprites/plant.png";

    // Estaciones con estado dinámico (actualizadas por la Matriz vía SpritePublisher)
    public static final String PRINTER_IDLE = "sprites/printer_idle.png";
    public static final String PRINTER_BUSY = "sprites/printer_busy.png";

    public static final String TRAY_EMPTY = "sprites/tray_empty.png";
    public static final String TRAY_LOW = "sprites/tray_low.png";
    public static final String TRAY_FULL = "sprites/tray_full.png";

    public static final String BRANCH_DOOR_IDLE = "sprites/branch_door_idle.png";
    public static final String BRANCH_DOOR_ACTIVE = "sprites/branch_door_active.png";

    // Clientes (3 perfiles: Escuela = a, Papelería = b, Particular = c)
    public static final String CLIENT_A_IDLE = "sprites/client_a_idle.png";
    public static final String CLIENT_A_WALK1 = "sprites/client_a_walk1.png";
    public static final String CLIENT_A_WALK2 = "sprites/client_a_walk2.png";
    public static final String CLIENT_A_WAIT = "sprites/client_a_wait.png";
    public static final String CLIENT_A_OK = "sprites/client_a_ok.png";
    public static final String CLIENT_A_NO = "sprites/client_a_no.png";

    public static final String CLIENT_B_IDLE = "sprites/client_b_idle.png";
    public static final String CLIENT_B_WALK1 = "sprites/client_b_walk1.png";
    public static final String CLIENT_B_WALK2 = "sprites/client_b_walk2.png";
    public static final String CLIENT_B_WAIT = "sprites/client_b_wait.png";
    public static final String CLIENT_B_OK = "sprites/client_b_ok.png";
    public static final String CLIENT_B_NO = "sprites/client_b_no.png";

    public static final String CLIENT_C_IDLE = "sprites/client_c_idle.png";
    public static final String CLIENT_C_WALK1 = "sprites/client_c_walk1.png";
    public static final String CLIENT_C_WALK2 = "sprites/client_c_walk2.png";
    public static final String CLIENT_C_WAIT = "sprites/client_c_wait.png";
    public static final String CLIENT_C_OK = "sprites/client_c_ok.png";
    public static final String CLIENT_C_NO = "sprites/client_c_no.png";

    // Recepcionista (Pam)
    public static final String RECEPTIONIST_IDLE = "sprites/receptionist_idle.png";
    public static final String RECEPTIONIST_WALK1 = "sprites/receptionist_walk1.png";
    public static final String RECEPTIONIST_WALK2 = "sprites/receptionist_walk2.png";
    public static final String RECEPTIONIST_WORK = "sprites/receptionist_work.png";
    public static final String RECEPTIONIST_REST = "sprites/receptionist_rest.png";

    // Vendedor Matriz (Jim)
    public static final String SELLER_IDLE = "sprites/seller_idle.png";
    public static final String SELLER_WALK1 = "sprites/seller_walk1.png";
    public static final String SELLER_WALK2 = "sprites/seller_walk2.png";
    public static final String SELLER_WORK = "sprites/seller_work.png";
    public static final String SELLER_PRINT = "sprites/seller_print.png";
    public static final String SELLER_REST = "sprites/seller_rest.png";

    // Vendedor Sucursal (Dwight)
    public static final String SELLER_BRANCH_IDLE = "sprites/seller_branch_idle.png";
    public static final String SELLER_BRANCH_WALK1 = "sprites/seller_branch_walk1.png";
    public static final String SELLER_BRANCH_WALK2 = "sprites/seller_branch_walk2.png";
    public static final String SELLER_BRANCH_WORK = "sprites/seller_branch_work.png";
    public static final String SELLER_BRANCH_PRINT = "sprites/seller_branch_print.png";
    public static final String SELLER_BRANCH_REST = "sprites/seller_branch_rest.png";

    // Supervisor (Michael)
    public static final String SUPERVISOR_IDLE = "sprites/supervisor_idle.png";
    public static final String SUPERVISOR_WALK1 = "sprites/supervisor_walk1.png";
    public static final String SUPERVISOR_WALK2 = "sprites/supervisor_walk2.png";
    public static final String SUPERVISOR_WORK = "sprites/supervisor_work.png";
    public static final String SUPERVISOR_REST = "sprites/supervisor_rest.png";

    // Administrador (Angela)
    public static final String ADMIN_IDLE = "sprites/admin_idle.png";
    public static final String ADMIN_WALK1 = "sprites/admin_walk1.png";
    public static final String ADMIN_WALK2 = "sprites/admin_walk2.png";
    public static final String ADMIN_WORK = "sprites/admin_work.png";
    public static final String ADMIN_PRINT = "sprites/admin_print.png";
    public static final String ADMIN_REST = "sprites/admin_rest.png";

    // Agente Distribuido (Sucursal / Coordinador de Red)
    public static final String BRANCH_IDLE = "sprites/branch_idle.png";
    public static final String BRANCH_ACTIVE = "sprites/branch_active.png";
    public static final String BRANCH_OFFLINE = "sprites/branch_offline.png";

    // Alias retrocompatible para demos originales (demo/MatrizMain, demo/SucursalMain)
    public static final String DEMO_PERSON = "sprites/person.png";

    private static final List<String> ALL_PATHS = List.of(
            OFFICE_BG, TRANSPARENT,
            DESK_RECEPTION, QUEUE_MAT, WAIT_CHAIRS, DESK_SELLER, DESK_SUPERVISOR, DESK_ADMIN,
            REST_LOUNGE, PLANT,
            PRINTER_IDLE, PRINTER_BUSY,
            TRAY_EMPTY, TRAY_LOW, TRAY_FULL,
            BRANCH_DOOR_IDLE, BRANCH_DOOR_ACTIVE,
            CLIENT_A_IDLE, CLIENT_A_WALK1, CLIENT_A_WALK2, CLIENT_A_WAIT, CLIENT_A_OK, CLIENT_A_NO,
            CLIENT_B_IDLE, CLIENT_B_WALK1, CLIENT_B_WALK2, CLIENT_B_WAIT, CLIENT_B_OK, CLIENT_B_NO,
            CLIENT_C_IDLE, CLIENT_C_WALK1, CLIENT_C_WALK2, CLIENT_C_WAIT, CLIENT_C_OK, CLIENT_C_NO,
            RECEPTIONIST_IDLE, RECEPTIONIST_WALK1, RECEPTIONIST_WALK2, RECEPTIONIST_WORK, RECEPTIONIST_REST,
            SELLER_IDLE, SELLER_WALK1, SELLER_WALK2, SELLER_WORK, SELLER_PRINT, SELLER_REST,
            SELLER_BRANCH_IDLE, SELLER_BRANCH_WALK1, SELLER_BRANCH_WALK2, SELLER_BRANCH_WORK, SELLER_BRANCH_PRINT, SELLER_BRANCH_REST,
            SUPERVISOR_IDLE, SUPERVISOR_WALK1, SUPERVISOR_WALK2, SUPERVISOR_WORK, SUPERVISOR_REST,
            ADMIN_IDLE, ADMIN_WALK1, ADMIN_WALK2, ADMIN_WORK, ADMIN_PRINT, ADMIN_REST,
            BRANCH_IDLE, BRANCH_ACTIVE, BRANCH_OFFLINE,
            DEMO_PERSON
    );

    private SpriteCatalog() {
    }

    /** Lista inmutable de todas las rutas para precargarlas al arrancar. */
    public static List<String> allPaths() {
        return ALL_PATHS;
    }

    public static String clientSprite(char variant, String pose) {
        return "sprites/client_" + variant + "_" + pose + ".png";
    }
}

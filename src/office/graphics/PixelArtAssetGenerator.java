package office.graphics;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Generador determinista de assets Pixel Art 2D top-down con temática
 * "The Office WTC" (Dunder Mifflin) para la carpeta sprites/.
 *
 * Todas las imágenes se generan en RGBA nítido con dimensiones exactas
 * calibradas al área útil de base.Panel (784x561).
 */
public final class PixelArtAssetGenerator {

    // Paleta coherente 16-bit office
    private static final Color OUTLINE = new Color(30, 36, 51);
    private static final Color SHADOW = new Color(22, 28, 42, 85);

    // Muros y estructura
    private static final Color WALL_TOP = new Color(52, 63, 84);
    private static final Color WALL_TOP_HI = new Color(76, 91, 118);
    private static final Color WALL_FACE = new Color(218, 213, 202);
    private static final Color WALL_BASE = new Color(152, 146, 134);
    private static final Color GLASS_FILL = new Color(158, 208, 232);
    private static final Color GLASS_SHINE = new Color(219, 244, 255);
    private static final Color GLASS_FRAME = new Color(75, 89, 110);

    // Pisos
    private static final Color LOBBY_A = new Color(236, 229, 216);
    private static final Color LOBBY_B = new Color(228, 219, 205);
    private static final Color LOBBY_GROUT = new Color(209, 199, 183);

    private static final Color CARPET_A = new Color(199, 206, 214);
    private static final Color CARPET_B = new Color(190, 198, 207);
    private static final Color CARPET_DOT = new Color(181, 189, 199);

    private static final Color WOOD_A = new Color(198, 151, 103);
    private static final Color WOOD_B = new Color(184, 136, 89);
    private static final Color WOOD_GRAIN = new Color(158, 110, 68);

    private static final Color KITCHEN_A = new Color(235, 230, 218);
    private static final Color KITCHEN_B = new Color(178, 192, 184);

    // Colores icónicos The Office
    private static final Color DUNDER_BLUE = new Color(27, 79, 156);
    private static final Color DUNDER_BLUE_DARK = new Color(19, 55, 112);
    private static final Color DUNDER_BLUE_HI = new Color(56, 117, 204);

    // Madera de muebles
    private static final Color OAK_TOP = new Color(214, 174, 126);
    private static final Color OAK_SHADE = new Color(179, 138, 92);
    private static final Color OAK_DARK = new Color(135, 99, 62);

    private static final Color MAHOGANY_TOP = new Color(142, 74, 52);
    private static final Color MAHOGANY_SHADE = new Color(108, 52, 36);
    private static final Color MAHOGANY_HI = new Color(172, 98, 72);

    private static final Color DESK_BEIGE = new Color(214, 205, 186);
    private static final Color DESK_BEIGE_SHADE = new Color(178, 169, 150);

    // Fuente pixel art 5x7 para letreros nítidos sin blur
    private static final Map<Character, String[]> FONT_5X7 = buildFont();

    public static void main(String[] args) throws IOException {
        File dir = new File("sprites");
        generateAll(dir);
        System.out.println("Generados " + SpriteCatalog.allPaths().size() + " sprites en " + dir.getAbsolutePath());
    }

    public static void generateAll(File spritesDir) throws IOException {
        if (!spritesDir.exists() && !spritesDir.mkdirs()) {
            throw new IOException("No se pudo crear directorio: " + spritesDir.getAbsolutePath());
        }

        // 1. Fondo y transparente
        save(new File(spritesDir, "office_bg.png"), createOfficeBackground());
        save(new File(spritesDir, "transparent.png"), new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB));

        // 2. Mobiliario y estaciones
        save(new File(spritesDir, "desk_reception.png"), createReceptionDesk());
        save(new File(spritesDir, "queue_mat.png"), createQueueMat());
        save(new File(spritesDir, "wait_chairs.png"), createWaitChairs());
        save(new File(spritesDir, "desk_seller.png"), createSellerDesk());
        save(new File(spritesDir, "desk_supervisor.png"), createSupervisorDesk());
        save(new File(spritesDir, "desk_admin.png"), createAdminDesk());
        save(new File(spritesDir, "rest_lounge.png"), createRestLounge());
        save(new File(spritesDir, "plant.png"), createPlant());

        save(new File(spritesDir, "printer_idle.png"), createPrinter(false));
        save(new File(spritesDir, "printer_busy.png"), createPrinter(true));

        save(new File(spritesDir, "tray_empty.png"), createTray(0));
        save(new File(spritesDir, "tray_low.png"), createTray(1));
        save(new File(spritesDir, "tray_full.png"), createTray(2));

        save(new File(spritesDir, "branch_door_idle.png"), createBranchDoor(false));
        save(new File(spritesDir, "branch_door_active.png"), createBranchDoor(true));

        // 3. Personajes animados (36x44 px, pixel art 2x)
        // Clientes: Escuela (a), Papelería (b), Particular (c)
        CharacterPalette clientA = new CharacterPalette(
                new Color(55, 42, 34), new Color(242, 200, 168),
                new Color(44, 114, 212), new Color(245, 204, 72),
                new Color(140, 118, 88), new Color(46, 52, 66),
                false, false, false, false);
        CharacterPalette clientB = new CharacterPalette(
                new Color(92, 60, 38), new Color(224, 174, 138),
                new Color(26, 148, 138), new Color(235, 240, 245),
                new Color(52, 74, 108), new Color(44, 42, 48),
                false, false, false, false);
        CharacterPalette clientC = new CharacterPalette(
                new Color(128, 56, 38), new Color(246, 208, 178),
                new Color(196, 62, 72), new Color(242, 232, 218),
                new Color(48, 58, 86), new Color(56, 42, 38),
                false, false, false, false);

        generateClientSet(spritesDir, 'a', clientA);
        generateClientSet(spritesDir, 'b', clientB);
        generateClientSet(spritesDir, 'c', clientC);

        // Recepcionista (Pam Beesly: cardigan rosa, cola de caballo castaña)
        CharacterPalette pam = new CharacterPalette(
                new Color(142, 82, 46), new Color(248, 212, 184),
                new Color(222, 118, 148), new Color(248, 242, 236),
                new Color(74, 82, 102), new Color(88, 56, 52),
                false, true, false, false);
        generateStaffSet(spritesDir, "receptionist", pam, false);

        // Vendedor Matriz (Jim Halpert: camisa blanca, corbata azul marino)
        CharacterPalette jim = new CharacterPalette(
                new Color(96, 64, 42), new Color(244, 204, 172),
                new Color(236, 240, 246), new Color(34, 68, 138),
                new Color(62, 68, 82), new Color(48, 38, 34),
                false, false, false, true);
        generateStaffSet(spritesDir, "seller", jim, true);
        // Compatibilidad con demo/MatrizMain y demo/SucursalMain
        save(new File(spritesDir, "person.png"), createCharacter(jim, Pose.IDLE, Badge.NONE));

        // Vendedor Sucursal (Dwight Schrute: camisa mostaza, lentes, corbata oscura)
        CharacterPalette dwight = new CharacterPalette(
                new Color(112, 82, 44), new Color(242, 202, 168),
                new Color(216, 176, 54), new Color(84, 54, 34),
                new Color(70, 64, 56), new Color(42, 36, 32),
                true, false, false, true);
        generateStaffSet(spritesDir, "seller_branch", dwight, true);

        // Supervisor (Michael Scott: traje gris oscuro, corbata roja)
        CharacterPalette michael = new CharacterPalette(
                new Color(52, 42, 38), new Color(240, 198, 164),
                new Color(62, 68, 84), new Color(204, 48, 56),
                new Color(44, 48, 60), new Color(32, 32, 38),
                false, false, false, true);
        generateStaffSet(spritesDir, "supervisor", michael, false);

        // Administrador (Angela Martin: chongo rubio, cardigan gris salvia)
        CharacterPalette angela = new CharacterPalette(
                new Color(224, 194, 96), new Color(248, 214, 188),
                new Color(118, 146, 134), new Color(245, 242, 232),
                new Color(60, 66, 76), new Color(54, 48, 52),
                false, false, true, false);
        generateStaffSet(spritesDir, "admin", angela, true);

        // Agente Sucursal / Red (uniforme cian técnico)
        CharacterPalette branch = new CharacterPalette(
                new Color(44, 48, 58), new Color(236, 194, 160),
                new Color(22, 128, 158), new Color(110, 224, 246),
                new Color(42, 52, 68), new Color(34, 38, 46),
                true, false, false, false);
        save(new File(spritesDir, "branch_idle.png"), createCharacter(branch, Pose.IDLE, Badge.WAIT));
        save(new File(spritesDir, "branch_active.png"), createCharacter(branch, Pose.WORK, Badge.SIGNAL_OK));
        save(new File(spritesDir, "branch_offline.png"), createCharacter(branch, Pose.IDLE, Badge.SIGNAL_OFF));
    }

    private static void generateClientSet(File dir, char v, CharacterPalette p) throws IOException {
        save(new File(dir, "client_" + v + "_idle.png"), createCharacter(p, Pose.IDLE, Badge.NONE));
        save(new File(dir, "client_" + v + "_walk1.png"), createCharacter(p, Pose.WALK1, Badge.NONE));
        save(new File(dir, "client_" + v + "_walk2.png"), createCharacter(p, Pose.WALK2, Badge.NONE));
        save(new File(dir, "client_" + v + "_wait.png"), createCharacter(p, Pose.IDLE, Badge.WAIT));
        save(new File(dir, "client_" + v + "_ok.png"), createCharacter(p, Pose.WORK, Badge.APPROVED));
        save(new File(dir, "client_" + v + "_no.png"), createCharacter(p, Pose.IDLE, Badge.REJECTED));
    }

    private static void generateStaffSet(File dir, String prefix, CharacterPalette p, boolean hasPrint) throws IOException {
        save(new File(dir, prefix + "_idle.png"), createCharacter(p, Pose.IDLE, Badge.NONE));
        save(new File(dir, prefix + "_walk1.png"), createCharacter(p, Pose.WALK1, Badge.NONE));
        save(new File(dir, prefix + "_walk2.png"), createCharacter(p, Pose.WALK2, Badge.NONE));
        save(new File(dir, prefix + "_work.png"), createCharacter(p, Pose.WORK, Badge.WORK));
        save(new File(dir, prefix + "_rest.png"), createCharacter(p, Pose.WORK, Badge.COFFEE));
        if (hasPrint) {
            save(new File(dir, prefix + "_print.png"), createCharacter(p, Pose.WORK, Badge.PRINT));
        }
    }

    // =========================================================================
    // 1. FONDO: PLANO PIXEL ART 2D DE "THE OFFICE WTC" (784 x 561)
    // =========================================================================

    private static BufferedImage createOfficeBackground() {
        PixelCanvas c = new PixelCanvas(SpriteCatalog.BG_WIDTH, SpriteCatalog.BG_HEIGHT, 1);

        // Base exterior oscura
        c.fillRect(0, 0, SpriteCatalog.BG_WIDTH, SpriteCatalog.BG_HEIGHT, WALL_TOP);

        // --- PISOS POR HABITACION ---
        // Lobby + Recepcion + Pasillo Salida (izquierda)
        drawTiledFloor(c, 12, 38, 336, 254, 16, LOBBY_A, LOBBY_B, LOBBY_GROUT);
        drawTiledFloor(c, 12, 292, 224, 257, 16, LOBBY_A, LOBBY_B, LOBBY_GROUT);

        // Bullpen Ventas + Copiadora + Contabilidad (centro y arriba-derecha)
        drawCarpetFloor(c, 348, 38, 424, 254);
        drawCarpetFloor(c, 236, 424, 348, 125);
        drawCarpetFloor(c, 470, 292, 114, 132);

        // Oficina de Michael / Supervisor (piso madera roble)
        drawWoodFloor(c, 236, 292, 234, 132);

        // Break Room B7 (piso ajedrez cocina)
        drawCheckeredFloor(c, 584, 292, 188, 257, 16, KITCHEN_A, KITCHEN_B);

        // --- GUIAS SUTILES DE FLUJO EN EL PISO ---
        drawDottedPath(c, 58, 108, 236, 108, new Color(172, 162, 146));       // Entrada -> B3 -> B1
        drawDottedPath(c, 326, 108, 494, 108, new Color(162, 170, 182));      // Recepcion -> B4 -> Ventas
        drawDottedPath(c, 526, 152, 526, 360, new Color(162, 170, 182));      // Ventas -> B5 -> B6
        drawDottedPath(c, 560, 232, 668, 232, new Color(162, 170, 182));      // Bullpen -> B2 Impresora
        drawDottedPath(c, 526, 378, 412, 378, new Color(162, 170, 182));      // B6 -> Supervisor
        drawDottedPath(c, 526, 396, 426, 484, new Color(162, 170, 182));      // B6 -> Admin
        drawDottedPath(c, 158, 240, 68, 466, new Color(172, 162, 146));       // Espera -> Salida

        // --- DETALLES FIJOS DE HABITACIONES (MESITA B7, ALFOMBRAS, PUERTAS) ---
        // Alfombra bienvenida Entrada
        c.fillRect(14, 86, 28, 44, new Color(68, 86, 114));
        c.drawRect(14, 86, 28, 44, OUTLINE);
        c.fillRect(18, 90, 20, 36, new Color(92, 114, 148));

        // Alfombra verde Salida
        c.fillRect(14, 462, 28, 48, new Color(46, 128, 86));
        c.drawRect(14, 462, 28, 48, OUTLINE);
        c.fillRect(18, 466, 20, 40, new Color(72, 164, 112));

        // Alfombra elegante en oficina de Michael
        c.fillRect(284, 322, 164, 78, new Color(128, 56, 62));
        c.drawRect(284, 322, 164, 78, new Color(92, 36, 42));
        c.drawRect(288, 326, 156, 70, new Color(188, 148, 82));

        // Sofa acogedor + mesita en parte inferior de B7 Break Room
        drawBreakRoomCouch(c, 608, 486);

        // --- BARRA DE TITULO ARQUITECTONICA SUPERIOR (y: 0..38) ---
        c.fillRect(0, 0, SpriteCatalog.BG_WIDTH, 34, WALL_TOP);
        c.fillRect(0, 0, SpriteCatalog.BG_WIDTH, 3, WALL_TOP_HI);
        c.fillRect(0, 34, SpriteCatalog.BG_WIDTH, 4, OUTLINE);

        // Ventanas decorativas en pared norte
        for (int wx : new int[]{38, 122, 412, 504}) {
            c.fillRect(wx, 7, 56, 18, GLASS_FRAME);
            c.fillRect(wx + 2, 9, 52, 14, GLASS_FILL);
            c.fillRect(wx + 6, 11, 14, 4, GLASS_SHINE);
            c.fillRect(wx + 27, 9, 2, 14, GLASS_FRAME);
        }

        // Letrero central "THE OFFICE WTC" estilo Dunder Mifflin (centrado con holgura)
        c.fillRect(204, 4, 198, 26, DUNDER_BLUE_DARK);
        c.fillRect(206, 6, 194, 22, DUNDER_BLUE);
        c.drawRect(204, 4, 198, 26, OUTLINE);
        c.fillRect(208, 8, 190, 2, DUNDER_BLUE_HI);
        drawPixelText(c, "THE OFFICE WTC", 220, 12, 2, Color.WHITE, DUNDER_BLUE_DARK);

        // Letrero secundario derecha "PAPELERIA"
        c.fillRect(584, 6, 168, 22, new Color(36, 46, 64));
        c.drawRect(584, 6, 168, 22, WALL_TOP_HI);
        drawPixelText(c, "MATRIZ - SUCURSAL", 596, 13, 1, new Color(196, 214, 240), OUTLINE);

        // --- LETRERO AZUL DETRAS DE RECEPCION (ESTILO PAM / DUNDER MIFFLIN) ---
        c.fillRect(236, 38, 104, 22, WALL_FACE);
        c.fillRect(244, 41, 88, 16, DUNDER_BLUE);
        c.drawRect(244, 41, 88, 16, OUTLINE);
        drawPixelText(c, "THE OFFICE", 258, 46, 1, Color.WHITE, DUNDER_BLUE_DARK);

        // --- MUROS INTERIORES Y DIVISIONES DE VIDRIO ---
        // Borde perimetral interior
        c.fillRect(0, 34, 12, SpriteCatalog.BG_HEIGHT - 34, WALL_TOP);
        c.fillRect(SpriteCatalog.BG_WIDTH - 12, 34, 12, SpriteCatalog.BG_HEIGHT - 34, WALL_TOP);
        c.fillRect(0, SpriteCatalog.BG_HEIGHT - 12, SpriteCatalog.BG_WIDTH, 12, WALL_TOP);
        c.drawRect(12, 38, SpriteCatalog.BG_WIDTH - 24, SpriteCatalog.BG_HEIGHT - 50, OUTLINE);

        // Puerta de Entrada (pared izquierda)
        drawGlassDoorVertical(c, 2, 84, 48, new Color(72, 166, 232));
        // Puerta de Salida (pared izquierda inferior)
        drawGlassDoorVertical(c, 2, 462, 48, new Color(68, 188, 114));

        // Division Lobby | Bullpen (x = 344..352) con pasos abiertos en y=74..150 y y=214..274
        drawPartitionVertical(c, 344, 38, 36, false);
        drawPartitionVertical(c, 344, 150, 64, true);
        drawPartitionVertical(c, 344, 274, 22, false);

        // Division horizontal entre Lobby/Espera y Pasillo (y = 288..296) dejando paso amplio a Salida
        drawPartitionHorizontal(c, 234, 288, 118, true);

        // Oficina de Michael (vidrio estilo The Office!)
        // Pared izquierda oficina (x = 232, y = 288..428)
        drawPartitionVertical(c, 232, 288, 140, true);
        // Pared superior oficina (y = 288, x = 232..424), puerta en 424..470
        drawPartitionHorizontal(c, 232, 288, 192, true);
        // Pared derecha oficina (x = 466, y = 288..348 y y = 400..428), puerta en 348..400
        drawPartitionVertical(c, 466, 288, 60, true);
        drawPartitionVertical(c, 466, 400, 28, true);
        // Pared inferior oficina (y = 422, x = 232..474) separando de Contabilidad
        drawPartitionHorizontal(c, 232, 422, 242, false);

        // Division baja de cubículo de Contabilidad (x = 232, y = 426..549)
        drawPartitionVertical(c, 232, 426, 86, false);

        // Division Break Room B7 (x = 580, y = 288..384 y y = 458..549), puerta amplia en 384..458
        drawPartitionVertical(c, 580, 288, 96, false);
        drawPartitionVertical(c, 580, 458, 91, false);
        drawPartitionHorizontal(c, 580, 288, 192, false);

        // --- PLACAS PIXEL ART DE ZONAS (100% LEGIBLES EN AMBAS PANTALLAS) ---
        drawZonePlaque(c, 20, 48, "ENTRADA", new Color(46, 114, 184));
        drawZonePlaque(c, 108, 48, "B3 FILA", new Color(184, 128, 34));
        drawZonePlaque(c, 214, 158, "B1 RECEPCION", new Color(176, 62, 112));
        drawZonePlaque(c, 144, 254, "ESPERA RESULTADO", new Color(76, 94, 122));
        drawZonePlaque(c, 20, 520, "SALIDA", new Color(42, 138, 86));

        drawZonePlaque(c, 360, 54, "B4 SOLICITUDES", new Color(84, 86, 168));
        drawZonePlaque(c, 488, 54, "VENTAS", new Color(108, 68, 178));
        drawZonePlaque(c, 664, 140, "ACCESO SEDE", new Color(24, 126, 152));
        drawZonePlaque(c, 650, 260, "B2 IMPRESORA", new Color(186, 64, 64));
        drawZonePlaque(c, 484, 266, "B5 REVISION", new Color(84, 86, 168));

        drawZonePlaque(c, 262, 300, "OFICINA SUPERVISOR", new Color(188, 96, 36));
        drawZonePlaque(c, 478, 396, "B6 RESULTADOS", new Color(84, 86, 168));
        drawZonePlaque(c, 268, 434, "CONTABILIDAD ADMIN", new Color(32, 132, 98));
        drawZonePlaque(c, 624, 298, "B7 DESCANSO", new Color(128, 72, 166));

        return c.image;
    }

    private static void drawTiledFloor(PixelCanvas c, int x, int y, int w, int h, int tile,
                                       Color a, Color b, Color grout) {
        for (int py = y; py < y + h; py++) {
            for (int px = x; px < x + w; px++) {
                boolean border = ((px - x) % tile == 0) || ((py - y) % tile == 0);
                if (border) {
                    c.setPixel(px, py, grout);
                } else {
                    boolean alt = (((px - x) / tile) + ((py - y) / tile)) % 2 == 0;
                    c.setPixel(px, py, alt ? a : b);
                }
            }
        }
    }

    private static void drawCarpetFloor(PixelCanvas c, int x, int y, int w, int h) {
        for (int py = y; py < y + h; py++) {
            for (int px = x; px < x + w; px++) {
                boolean tileAlt = (((px - x) / 24) + ((py - y) / 24)) % 2 == 0;
                Color base = tileAlt ? CARPET_A : CARPET_B;
                if (((px + py * 3) % 7 == 0) && ((px * 5 + py) % 4 == 0)) {
                    c.setPixel(px, py, CARPET_DOT);
                } else {
                    c.setPixel(px, py, base);
                }
            }
        }
    }

    private static void drawWoodFloor(PixelCanvas c, int x, int y, int w, int h) {
        for (int py = y; py < y + h; py++) {
            int plankRow = (py - y) / 10;
            boolean seamY = (py - y) % 10 == 0;
            int offset = (plankRow % 2) * 24;
            for (int px = x; px < x + w; px++) {
                boolean seamX = ((px - x + offset) % 48 == 0);
                if (seamY || seamX) {
                    c.setPixel(px, py, WOOD_GRAIN);
                } else {
                    boolean alt = ((px - x + offset) / 48 + plankRow) % 2 == 0;
                    c.setPixel(px, py, alt ? WOOD_A : WOOD_B);
                }
            }
        }
    }

    private static void drawCheckeredFloor(PixelCanvas c, int x, int y, int w, int h, int tile, Color a, Color b) {
        for (int py = y; py < y + h; py++) {
            for (int px = x; px < x + w; px++) {
                boolean alt = (((px - x) / tile) + ((py - y) / tile)) % 2 == 0;
                c.setPixel(px, py, alt ? a : b);
            }
        }
    }

    private static void drawDottedPath(PixelCanvas c, int x1, int y1, int x2, int y2, Color col) {
        int dx = x2 - x1;
        int dy = y2 - y1;
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        for (int i = 0; i <= steps; i++) {
            if ((i / 6) % 2 == 0) {
                int px = x1 + dx * i / Math.max(1, steps);
                int py = y1 + dy * i / Math.max(1, steps);
                c.fillRect(px - 1, py - 1, 2, 2, col);
            }
        }
    }

    private static void drawPartitionVertical(PixelCanvas c, int x, int y, int h, boolean glass) {
        if (glass) {
            c.fillRect(x, y, 8, h, GLASS_FRAME);
            c.fillRect(x + 2, y + 2, 4, Math.max(0, h - 4), GLASS_FILL);
            for (int gy = y + 6; gy < y + h - 8; gy += 16) {
                c.fillRect(x + 2, gy, 2, 6, GLASS_SHINE);
            }
        } else {
            c.fillRect(x, y, 8, h, OUTLINE);
            c.fillRect(x + 1, y + 1, 6, Math.max(0, h - 2), WALL_TOP);
            c.fillRect(x + 2, y + 1, 2, Math.max(0, h - 2), WALL_TOP_HI);
        }
    }

    private static void drawPartitionHorizontal(PixelCanvas c, int x, int y, int w, boolean glass) {
        if (glass) {
            c.fillRect(x, y, w, 8, GLASS_FRAME);
            c.fillRect(x + 2, y + 2, Math.max(0, w - 4), 4, GLASS_FILL);
            for (int gx = x + 8; gx < x + w - 12; gx += 22) {
                c.fillRect(gx, y + 2, 8, 2, GLASS_SHINE);
            }
        } else {
            c.fillRect(x, y, w, 10, OUTLINE);
            c.fillRect(x + 1, y + 1, Math.max(0, w - 2), 4, WALL_TOP);
            c.fillRect(x + 1, y + 5, Math.max(0, w - 2), 4, WALL_BASE);
        }
    }

    private static void drawGlassDoorVertical(PixelCanvas c, int x, int y, int h, Color accent) {
        c.fillRect(x, y, 12, h, OUTLINE);
        c.fillRect(x + 2, y + 2, 8, h - 4, accent);
        c.fillRect(x + 4, y + 4, 4, h - 8, GLASS_SHINE);
        c.fillRect(x + 2, y + h / 2 - 1, 8, 2, OUTLINE);
    }

    private static void drawBreakRoomCouch(PixelCanvas c, int x, int y) {
        // Sofá de tela terracota + mesita redonda de café
        c.fillRect(x + 2, y + 2, 92, 34, SHADOW);
        c.fillRect(x, y, 92, 34, OUTLINE);
        c.fillRect(x + 2, y + 2, 88, 30, new Color(164, 86, 74));
        // Respaldo y cojines
        c.fillRect(x + 4, y + 20, 84, 10, new Color(132, 64, 54));
        c.fillRect(x + 10, y + 4, 24, 16, new Color(188, 108, 92));
        c.fillRect(x + 36, y + 4, 24, 16, new Color(188, 108, 92));
        c.fillRect(x + 62, y + 4, 20, 16, new Color(188, 108, 92));
        // Brazos
        c.fillRect(x + 2, y + 2, 8, 28, new Color(138, 68, 58));
        c.fillRect(x + 82, y + 2, 8, 28, new Color(138, 68, 58));

        // Mesita lateral con planta pequeña
        int tx = x + 102;
        int ty = y + 4;
        c.fillRect(tx, ty, 32, 28, OUTLINE);
        c.fillRect(tx + 2, ty + 2, 28, 24, OAK_TOP);
        c.fillRect(tx + 4, ty + 4, 24, 20, OAK_SHADE);
        // Taza sobre mesita
        c.fillRect(tx + 8, ty + 8, 8, 8, OUTLINE);
        c.fillRect(tx + 10, ty + 10, 4, 4, Color.WHITE);
        // Donas / plato
        c.fillRect(tx + 18, ty + 14, 8, 8, new Color(242, 242, 246));
        c.fillRect(tx + 20, ty + 16, 4, 4, new Color(216, 134, 168));
    }

    private static void drawZonePlaque(PixelCanvas c, int x, int y, String text, Color accent) {
        int textW = measureText(text, 1);
        int w = textW + 14;
        int h = 15;
        c.fillRect(x + 1, y + 1, w, h, SHADOW);
        c.fillRect(x, y, w, h, OUTLINE);
        c.fillRect(x + 1, y + 1, w - 2, h - 2, new Color(36, 44, 60));
        c.fillRect(x + 1, y + 1, 4, h - 2, accent);
        drawPixelText(c, text, x + 8, y + 4, 1, Color.WHITE, OUTLINE);
    }

    // =========================================================================
    // 2. MOBILIARIO Y ESTACIONES (2x PIXEL ART)
    // =========================================================================

    private static BufferedImage createReceptionDesk() {
        // 42x90 px (21x45 lógico @2x) — Mostrador vertical de Pam mirando a la izquierda
        PixelCanvas c = new PixelCanvas(21, 45, 2);
        c.fillRect(2, 2, 18, 42, SHADOW);
        // Cuerpo madera curvado
        c.fillRect(1, 1, 17, 42, OUTLINE);
        c.fillRect(2, 2, 15, 40, OAK_TOP);
        // Borde frontal elevado (lado cliente izquierda)
        c.fillRect(2, 2, 5, 40, MAHOGANY_TOP);
        c.fillRect(3, 3, 2, 38, MAHOGANY_HI);
        c.fillRect(7, 2, 1, 40, OUTLINE);
        // Superficie interior de trabajo (derecha)
        c.fillRect(8, 3, 9, 38, DESK_BEIGE);
        c.fillRect(8, 39, 9, 3, DESK_BEIGE_SHADE);

        // Monitor + teclado
        c.fillRect(9, 14, 6, 10, OUTLINE);
        c.fillRect(10, 15, 4, 8, new Color(64, 142, 206));
        c.fillRect(11, 16, 1, 4, new Color(164, 224, 255));
        c.fillRect(15, 16, 2, 6, new Color(84, 92, 108));

        // Teléfono oficina
        c.fillRect(10, 5, 5, 6, OUTLINE);
        c.fillRect(11, 6, 3, 4, new Color(56, 62, 74));

        // Frasco de dulces rosa (detalle clásico del escritorio de Pam!)
        c.fillRect(4, 30, 5, 6, OUTLINE);
        c.fillRect(5, 31, 3, 4, new Color(242, 144, 178));
        c.fillRect(5, 31, 1, 2, Color.WHITE);

        // Vaso con lápices
        c.fillRect(11, 33, 4, 4, OUTLINE);
        c.fillRect(12, 34, 2, 2, new Color(242, 204, 68));
        return c.image;
    }

    private static BufferedImage createQueueMat() {
        // 92x56 px (46x28 lógico @2x) — Alfombra y postes con cuerda de fila B3
        PixelCanvas c = new PixelCanvas(46, 28, 2);
        // Tapete guía azul marino
        c.fillRect(2, 5, 42, 18, OUTLINE);
        c.fillRect(3, 6, 40, 16, new Color(66, 86, 118));
        c.fillRect(4, 7, 38, 14, new Color(82, 104, 140));
        // Flechas sutiles hacia la derecha ->
        Color arrow = new Color(138, 166, 204);
        for (int ax : new int[]{10, 21, 32}) {
            c.fillRect(ax, 13, 5, 2, arrow);
            c.fillRect(ax + 3, 11, 2, 6, arrow);
            c.fillRect(ax + 5, 13, 1, 2, arrow);
        }

        // Cuerdas borgoña arriba y abajo
        Color rope = new Color(184, 48, 64);
        Color ropeHi = new Color(224, 96, 108);
        c.fillRect(4, 3, 38, 2, rope);
        c.fillRect(4, 3, 38, 1, ropeHi);
        c.fillRect(4, 23, 38, 2, rope);
        c.fillRect(4, 23, 38, 1, ropeHi);

        // Postes dorados en las esquinas
        Color brass = new Color(226, 186, 74);
        Color brassDark = new Color(168, 128, 36);
        int[][] posts = {{2, 1}, {22, 1}, {41, 1}, {2, 21}, {22, 21}, {41, 21}};
        for (int[] p : posts) {
            c.fillRect(p[0], p[1], 4, 5, OUTLINE);
            c.fillRect(p[0] + 1, p[1] + 1, 2, 3, brass);
            c.setPixel(p[0] + 2, p[1] + 3, brassDark);
        }
        return c.image;
    }

    private static BufferedImage createWaitChairs() {
        // 116x42 px (58x21 lógico @2x) — 3 sillas de espera + mesita con revistas
        PixelCanvas c = new PixelCanvas(58, 21, 2);
        // 3 sillas acolchadas azul petróleo
        for (int i = 0; i < 3; i++) {
            int sx = 2 + i * 14;
            c.fillRect(sx + 1, 3, 12, 16, SHADOW);
            c.fillRect(sx, 2, 12, 15, OUTLINE);
            // Respaldo
            c.fillRect(sx + 1, 3, 10, 4, new Color(56, 86, 124));
            // Asiento
            c.fillRect(sx + 1, 7, 10, 9, new Color(78, 116, 162));
            c.fillRect(sx + 2, 8, 8, 6, new Color(96, 138, 186));
        }
        // Mesita de café con revistas
        c.fillRect(45, 5, 12, 13, SHADOW);
        c.fillRect(44, 4, 12, 12, OUTLINE);
        c.fillRect(45, 5, 10, 10, OAK_TOP);
        c.fillRect(47, 7, 5, 4, new Color(222, 76, 86));
        c.fillRect(48, 9, 5, 4, new Color(242, 208, 76));
        return c.image;
    }

    private static BufferedImage createSellerDesk() {
        // 96x54 px (48x27 lógico @2x) — Escritorio de Ventas (Jim / Dwight) + engrapadora en gelatina!
        PixelCanvas c = new PixelCanvas(48, 27, 2);
        c.fillRect(2, 3, 45, 23, SHADOW);
        c.fillRect(1, 1, 45, 23, OUTLINE);
        c.fillRect(2, 2, 43, 21, DESK_BEIGE);
        c.fillRect(2, 20, 43, 3, DESK_BEIGE_SHADE);

        // Divisoria central pequeña entre escritorios
        c.fillRect(23, 2, 2, 18, new Color(138, 146, 158));

        // Monitor izquierdo (Jim)
        c.fillRect(5, 4, 12, 9, OUTLINE);
        c.fillRect(6, 5, 10, 7, new Color(46, 54, 68));
        c.fillRect(7, 6, 8, 5, new Color(82, 174, 224));
        c.fillRect(8, 7, 3, 2, new Color(184, 234, 255));
        // Teclado
        c.fillRect(6, 15, 10, 3, OUTLINE);
        c.fillRect(7, 16, 8, 1, new Color(224, 228, 234));

        // Taza y hojas (izquierda)
        c.fillRect(18, 13, 4, 4, OUTLINE);
        c.fillRect(19, 14, 2, 2, new Color(64, 138, 212));

        // Monitor derecho (Dwight)
        c.fillRect(28, 4, 12, 9, OUTLINE);
        c.fillRect(29, 5, 10, 7, new Color(46, 54, 68));
        c.fillRect(30, 6, 8, 5, new Color(92, 198, 134));
        c.fillRect(29, 15, 10, 3, OUTLINE);
        c.fillRect(30, 16, 8, 1, new Color(224, 228, 234));

        // Engrapadora en gelatina amarilla! (Easter egg The Office!)
        c.fillRect(40, 12, 4, 5, OUTLINE);
        c.fillRect(41, 13, 2, 3, new Color(245, 212, 54));
        c.setPixel(41, 14, new Color(68, 72, 82));

        // Teléfono
        c.fillRect(40, 4, 4, 6, OUTLINE);
        c.fillRect(41, 5, 2, 4, new Color(56, 62, 74));
        return c.image;
    }

    private static BufferedImage createSupervisorDesk() {
        // 96x56 px (48x28 lógico @2x) — Escritorio de caoba de Michael + taza Boss + Dundie
        PixelCanvas c = new PixelCanvas(48, 28, 2);
        c.fillRect(2, 3, 45, 24, SHADOW);
        c.fillRect(1, 1, 45, 24, OUTLINE);
        c.fillRect(2, 2, 43, 22, MAHOGANY_TOP);
        c.fillRect(2, 2, 43, 2, MAHOGANY_HI);
        c.fillRect(2, 21, 43, 3, MAHOGANY_SHADE);

        // Tapete ejecutivo de cuero verde oscuro
        c.fillRect(13, 8, 22, 12, OUTLINE);
        c.fillRect(14, 9, 20, 10, new Color(42, 96, 72));

        // Monitor + teclado
        c.fillRect(18, 3, 12, 8, OUTLINE);
        c.fillRect(19, 4, 10, 6, new Color(76, 152, 212));
        c.fillRect(20, 5, 4, 2, new Color(188, 234, 255));
        c.fillRect(19, 13, 10, 3, new Color(48, 54, 66));

        // Taza blanca "World's Best Boss"
        c.fillRect(37, 13, 5, 5, OUTLINE);
        c.fillRect(38, 14, 3, 3, Color.WHITE);
        c.setPixel(39, 15, new Color(46, 98, 184));

        // Premio Dundie dorado!
        c.fillRect(6, 5, 5, 8, OUTLINE);
        c.fillRect(7, 6, 3, 4, new Color(246, 204, 64));
        c.fillRect(7, 10, 3, 2, new Color(118, 72, 42));

        // Carpeta roja de revisiones
        c.fillRect(5, 15, 6, 5, OUTLINE);
        c.fillRect(6, 16, 4, 3, new Color(214, 68, 72));
        return c.image;
    }

    private static BufferedImage createAdminDesk() {
        // 92x54 px (46x27 lógico @2x) — Escritorio de Contabilidad (Angela)
        PixelCanvas c = new PixelCanvas(46, 27, 2);
        c.fillRect(2, 3, 43, 23, SHADOW);
        c.fillRect(1, 1, 43, 23, OUTLINE);
        c.fillRect(2, 2, 41, 21, OAK_TOP);
        c.fillRect(2, 20, 41, 3, OAK_SHADE);

        // Monitor contable (hoja de cálculo verde)
        c.fillRect(16, 3, 14, 9, OUTLINE);
        c.fillRect(17, 4, 12, 7, new Color(42, 50, 62));
        c.fillRect(18, 5, 10, 5, new Color(78, 178, 126));
        c.fillRect(19, 6, 8, 1, new Color(184, 242, 208));
        c.fillRect(19, 8, 6, 1, new Color(184, 242, 208));

        // Libro contable / facturas
        c.fillRect(4, 12, 10, 8, OUTLINE);
        c.fillRect(5, 13, 8, 6, new Color(242, 240, 232));
        c.fillRect(9, 13, 1, 6, new Color(182, 186, 194));

        // Calculadora
        c.fillRect(32, 13, 6, 7, OUTLINE);
        c.fillRect(33, 14, 4, 5, new Color(68, 76, 92));
        c.fillRect(34, 15, 2, 1, new Color(148, 224, 174));

        // Figurita de gato blanco (detalle de Angela!)
        c.fillRect(36, 4, 5, 6, OUTLINE);
        c.fillRect(37, 5, 3, 4, new Color(248, 246, 242));
        c.setPixel(38, 6, new Color(224, 146, 166));
        return c.image;
    }

    private static BufferedImage createPrinter(boolean busy) {
        // 64x54 px (32x27 lógico @2x) — Copiadora/Impresora B2 Xerox
        PixelCanvas c = new PixelCanvas(32, 27, 2);
        c.fillRect(3, 4, 27, 22, SHADOW);
        // Cuerpo principal copiadora
        c.fillRect(2, 2, 26, 22, OUTLINE);
        c.fillRect(3, 3, 24, 20, new Color(220, 224, 232));
        c.fillRect(3, 17, 24, 6, new Color(172, 180, 194));

        // Bandeja superior escáner
        c.fillRect(5, 4, 18, 9, OUTLINE);
        c.fillRect(6, 5, 16, 7, new Color(188, 196, 208));
        c.fillRect(7, 6, 14, 5, busy ? new Color(118, 236, 248) : new Color(138, 148, 166));

        // Panel de control + LED
        c.fillRect(24, 4, 3, 10, new Color(56, 64, 78));
        c.fillRect(25, 5, 1, 2, busy ? new Color(255, 196, 48) : new Color(58, 214, 112));
        c.fillRect(25, 9, 1, 3, new Color(140, 154, 176));

        // Bandejas de papel inferiores
        c.fillRect(6, 18, 18, 2, new Color(122, 130, 144));
        c.fillRect(6, 21, 18, 2, new Color(122, 130, 144));

        // Hoja impresa saliendo cuando está ocupada!
        if (busy) {
            c.fillRect(10, 12, 10, 8, OUTLINE);
            c.fillRect(11, 13, 8, 6, Color.WHITE);
            c.fillRect(12, 14, 6, 1, new Color(76, 132, 212));
            c.fillRect(12, 16, 5, 1, new Color(126, 138, 158));
            c.fillRect(12, 18, 4, 1, new Color(126, 138, 158));
        }
        return c.image;
    }

    private static BufferedImage createTray(int fillLevel) {
        // 48x38 px (24x19 lógico @2x) — Mesa auxiliar con bandeja B4/B5/B6
        PixelCanvas c = new PixelCanvas(24, 19, 2);
        c.fillRect(2, 3, 21, 15, SHADOW);
        // Mesita
        c.fillRect(1, 1, 21, 16, OUTLINE);
        c.fillRect(2, 2, 19, 14, OAK_TOP);
        c.fillRect(2, 14, 19, 2, OAK_DARK);

        // Bandeja metálica oscura
        c.fillRect(4, 3, 15, 11, OUTLINE);
        c.fillRect(5, 4, 13, 9, new Color(72, 82, 98));
        c.fillRect(6, 5, 11, 7, new Color(54, 62, 76));

        if (fillLevel >= 1) {
            // Hojas dentro de la bandeja
            c.fillRect(7, 6, 9, 5, Color.WHITE);
            c.fillRect(8, 7, 6, 1, new Color(118, 148, 204));
            c.fillRect(8, 9, 5, 1, new Color(158, 168, 184));
        }
        if (fillLevel >= 2) {
            // Pila alta de documentos + carpeta amarilla + indicador rojo
            c.fillRect(6, 4, 10, 6, OUTLINE);
            c.fillRect(7, 5, 8, 4, new Color(252, 246, 216));
            c.fillRect(8, 6, 6, 1, new Color(204, 82, 76));
            c.fillRect(8, 8, 5, 1, new Color(76, 128, 206));
            // Punto indicador lleno
            c.fillRect(17, 2, 4, 4, OUTLINE);
            c.fillRect(18, 3, 2, 2, new Color(236, 76, 72));
        }
        return c.image;
    }

    private static BufferedImage createRestLounge() {
        // 152x58 px (76x29 lógico @2x) — Barra de cocina B7: expendedora, cafetera, garrafón
        PixelCanvas c = new PixelCanvas(76, 29, 2);

        // Sombras individuales por aparato (deja ver el piso ajedrez entre ellos)
        c.fillRect(2, 3, 20, 25, SHADOW);
        c.fillRect(24, 6, 34, 21, SHADOW);
        c.fillRect(60, 4, 15, 23, SHADOW);

        // Máquina expendedora de snacks (izquierda)
        c.fillRect(1, 1, 20, 26, OUTLINE);
        c.fillRect(2, 2, 18, 24, new Color(184, 56, 64));
        c.fillRect(4, 4, 11, 14, new Color(46, 56, 74));
        // Snacks de colores en vitrina
        c.fillRect(5, 6, 3, 2, new Color(246, 208, 68));
        c.fillRect(9, 6, 4, 2, new Color(76, 186, 112));
        c.fillRect(5, 10, 4, 2, new Color(236, 124, 62));
        c.fillRect(10, 10, 3, 2, new Color(92, 166, 232));
        c.fillRect(5, 14, 8, 2, new Color(224, 112, 168));
        c.fillRect(4, 20, 11, 4, new Color(34, 40, 52));
        c.fillRect(16, 8, 2, 5, new Color(214, 220, 230));

        // Barra / mostrador con cafetera y microondas (centro)
        c.fillRect(23, 4, 34, 22, OUTLINE);
        c.fillRect(24, 5, 32, 20, new Color(228, 224, 214));
        c.fillRect(24, 21, 32, 4, OAK_SHADE);

        // Cafetera + jarra de café
        c.fillRect(26, 7, 10, 11, OUTLINE);
        c.fillRect(27, 8, 8, 9, new Color(56, 60, 72));
        c.fillRect(29, 11, 4, 5, new Color(118, 68, 42));
        c.setPixel(34, 9, new Color(236, 74, 68)); // LED encendido

        // Microondas
        c.fillRect(39, 7, 15, 11, OUTLINE);
        c.fillRect(40, 8, 13, 9, new Color(204, 210, 218));
        c.fillRect(41, 9, 8, 7, new Color(42, 48, 60));
        c.fillRect(50, 10, 2, 5, new Color(116, 126, 140));

        // Garrafón / Water cooler clásico de The Office (derecha)
        c.fillRect(59, 2, 15, 24, OUTLINE);
        c.fillRect(60, 12, 13, 13, new Color(236, 240, 246));
        c.fillRect(61, 3, 11, 10, new Color(102, 192, 238));
        c.fillRect(63, 5, 3, 6, new Color(194, 238, 255));
        c.fillRect(63, 16, 3, 2, new Color(64, 138, 224));
        c.fillRect(67, 16, 3, 2, new Color(214, 68, 68));
        return c.image;
    }

    private static BufferedImage createBranchDoor(boolean active) {
        // 76x42 px (38x21 lógico @2x) — Puertas de elevador / acceso a Sucursal
        PixelCanvas c = new PixelCanvas(38, 21, 2);
        c.fillRect(1, 1, 36, 19, OUTLINE);
        c.fillRect(2, 2, 34, 17, new Color(96, 108, 124));

        if (active) {
            // Puertas semi-abiertas con luz verde/cálida de conexión activa
            c.fillRect(4, 5, 8, 14, new Color(158, 170, 186));
            c.fillRect(26, 5, 8, 14, new Color(158, 170, 186));
            c.fillRect(12, 5, 14, 14, new Color(224, 244, 232));
            c.fillRect(14, 7, 10, 10, new Color(128, 224, 172));
        } else {
            // Puertas metálicas cerradas
            c.fillRect(4, 5, 14, 14, new Color(166, 178, 194));
            c.fillRect(20, 5, 14, 14, new Color(154, 166, 182));
            c.fillRect(18, 5, 2, 14, OUTLINE);
        }

        // Indicador luminoso superior
        c.fillRect(15, 2, 8, 3, OUTLINE);
        c.fillRect(16, 2, 6, 2, active ? new Color(64, 228, 122) : new Color(236, 164, 52));
        return c.image;
    }

    private static BufferedImage createPlant() {
        // 30x38 px (15x19 lógico @2x) — Maceta con ficus
        PixelCanvas c = new PixelCanvas(15, 19, 2);
        c.fillRect(3, 12, 10, 6, SHADOW);
        // Maceta terracota
        c.fillRect(4, 11, 7, 7, OUTLINE);
        c.fillRect(5, 12, 5, 5, new Color(188, 104, 68));
        c.fillRect(4, 11, 7, 2, new Color(214, 126, 86));
        // Follaje pixelado
        Color leafDark = new Color(36, 108, 62);
        Color leafMid = new Color(56, 152, 84);
        Color leafHi = new Color(98, 198, 112);
        c.fillRect(2, 4, 11, 8, OUTLINE);
        c.fillRect(4, 2, 7, 10, OUTLINE);
        c.fillRect(3, 5, 9, 6, leafDark);
        c.fillRect(5, 3, 5, 8, leafMid);
        c.fillRect(4, 5, 4, 4, leafMid);
        c.fillRect(8, 4, 3, 4, leafHi);
        c.fillRect(5, 3, 2, 2, leafHi);
        return c.image;
    }

    // =========================================================================
    // 3. PERSONAJES PIXEL ART ANIMADOS (36 x 44 px = 18x22 lógico @2x)
    // =========================================================================

    private enum Pose { IDLE, WALK1, WALK2, WORK }
    private enum Badge { NONE, WAIT, WORK, PRINT, COFFEE, APPROVED, REJECTED, SIGNAL_OK, SIGNAL_OFF }

    private record CharacterPalette(
            Color hair,
            Color skin,
            Color shirt,
            Color accent,
            Color pants,
            Color shoes,
            boolean glasses,
            boolean ponytail,
            boolean bun,
            boolean tie
    ) {}

    private static BufferedImage createCharacter(CharacterPalette p, Pose pose, Badge badge) {
        PixelCanvas c = new PixelCanvas(18, 22, 2);
        int bob = (pose == Pose.WALK1 || pose == Pose.WALK2) ? -1 : 0;

        // Sombra ovalada suave en el suelo
        c.fillRect(5, 19, 8, 3, SHADOW);
        c.fillRect(4, 20, 10, 1, SHADOW);

        // --- PIERNAS Y ZAPATOS ---
        int leftLegY = (pose == Pose.WALK1) ? 16 : 17;
        int rightLegY = (pose == Pose.WALK2) ? 16 : 17;

        // Pierna izquierda
        c.fillRect(5, 15 + bob, 4, 3, OUTLINE);
        c.fillRect(6, 15 + bob, 2, 3, p.pants);
        c.fillRect(5, leftLegY, 4, 3, OUTLINE);
        c.fillRect(6, leftLegY + 1, 2, 1, p.shoes);

        // Pierna derecha
        c.fillRect(9, 15 + bob, 4, 3, OUTLINE);
        c.fillRect(10, 15 + bob, 2, 3, p.pants);
        c.fillRect(9, rightLegY, 4, 3, OUTLINE);
        c.fillRect(10, rightLegY + 1, 2, 1, p.shoes);

        // --- TORSO (CAMISA / TRAJE) ---
        int ty = 12 + bob;
        c.fillRect(4, ty, 10, 5, OUTLINE);
        c.fillRect(5, ty + 1, 8, 3, p.shirt);
        c.fillRect(5, ty + 3, 8, 1, darken(p.shirt, 0.86f));

        if (p.tie) {
            c.fillRect(8, ty + 1, 2, 1, Color.WHITE);
            c.fillRect(8, ty + 2, 2, 2, p.accent);
        } else {
            c.fillRect(8, ty + 1, 2, 3, p.accent);
        }

        // --- BRAZOS ---
        int leftArmY = (pose == Pose.WORK) ? ty : (pose == Pose.WALK2 ? ty + 1 : ty + 2);
        int rightArmY = (pose == Pose.WORK) ? ty : (pose == Pose.WALK1 ? ty + 1 : ty + 2);

        c.fillRect(3, leftArmY, 2, 4, OUTLINE);
        c.fillRect(3, leftArmY + 1, 1, 2, p.shirt);
        c.setPixel(3, leftArmY + 3, p.skin);

        c.fillRect(13, rightArmY, 2, 4, OUTLINE);
        c.fillRect(14, rightArmY + 1, 1, 2, p.shirt);
        c.setPixel(14, rightArmY + 3, p.skin);

        // Carpeta / papel en las manos en pose WORK
        if (pose == Pose.WORK && (badge == Badge.WORK || badge == Badge.PRINT || badge == Badge.APPROVED)) {
            c.fillRect(6, ty + 2, 6, 4, OUTLINE);
            c.fillRect(7, ty + 3, 4, 2, Color.WHITE);
        }

        // --- CABEZA REDONDEADA Y CABELLO (deja 1px libre debajo del globo) ---
        int hy = 6 + bob;
        // Chongo superior (Angela)
        if (p.bun) {
            c.fillRect(7, hy - 1, 4, 2, OUTLINE);
            c.fillRect(8, hy - 1, 2, 1, p.hair);
        }
        // Cola de caballo lateral visible (Pam)
        if (p.ponytail) {
            c.fillRect(13, hy + 2, 3, 5, OUTLINE);
            c.fillRect(14, hy + 3, 1, 3, p.hair);
            c.setPixel(14, hy + 3, brighten(p.hair, 1.15f));
        }

        // Contorno cabeza redondeada (esquinas superiores suavizadas)
        c.fillRect(5, hy, 8, 1, OUTLINE);
        c.fillRect(4, hy + 1, 10, 6, OUTLINE);
        // Rostro
        c.fillRect(5, hy + 2, 8, 4, p.skin);
        c.fillRect(5, hy + 5, 8, 1, darken(p.skin, 0.92f));
        // Mejillas sutiles
        c.setPixel(5, hy + 4, darken(p.skin, 0.90f));
        c.setPixel(12, hy + 4, darken(p.skin, 0.90f));
        // Cabello superior y lados
        c.fillRect(5, hy + 1, 8, 2, p.hair);
        c.fillRect(5, hy + 2, 1, 2, p.hair);
        c.fillRect(12, hy + 2, 1, 2, p.hair);
        c.fillRect(6, hy + 1, 3, 1, brighten(p.hair, 1.20f));

        // Ojos / Lentes
        if (p.glasses) {
            c.fillRect(6, hy + 3, 3, 2, new Color(64, 72, 88));
            c.fillRect(9, hy + 3, 3, 2, new Color(64, 72, 88));
            c.setPixel(7, hy + 4, new Color(188, 236, 255));
            c.setPixel(10, hy + 4, new Color(188, 236, 255));
            c.setPixel(6, hy + 4, OUTLINE);
            c.setPixel(11, hy + 4, OUTLINE);
        } else {
            c.setPixel(7, hy + 4, OUTLINE);
            c.setPixel(10, hy + 4, OUTLINE);
        }

        // --- INSIGNIA / GLOBO FLOTANTE SOBRE LA CABEZA (filas 0..4, separado de hy=6) ---
        drawBadge(c, badge);

        return c.image;
    }

    private static void drawBadge(PixelCanvas c, Badge badge) {
        if (badge == Badge.NONE) return;

        // Fondo globo mini (filas 0..5)
        switch (badge) {
            case WAIT -> {
                c.fillRect(4, 0, 10, 5, OUTLINE);
                c.fillRect(5, 1, 8, 3, Color.WHITE);
                c.setPixel(6, 2, new Color(72, 96, 138));
                c.setPixel(9, 2, new Color(72, 96, 138));
                c.setPixel(11, 2, new Color(72, 96, 138));
            }
            case WORK -> {
                c.fillRect(5, 0, 8, 5, OUTLINE);
                c.fillRect(6, 1, 6, 3, new Color(255, 242, 178));
                c.fillRect(7, 2, 4, 1, new Color(64, 118, 204));
            }
            case PRINT -> {
                c.fillRect(4, 0, 10, 5, OUTLINE);
                c.fillRect(5, 1, 8, 3, new Color(86, 212, 242));
                c.fillRect(7, 1, 4, 2, Color.WHITE);
            }
            case COFFEE -> {
                c.fillRect(5, 0, 8, 5, OUTLINE);
                c.fillRect(6, 1, 6, 3, new Color(246, 238, 224));
                c.fillRect(7, 2, 4, 2, new Color(138, 76, 42));
                c.setPixel(12, 2, Color.WHITE);
            }
            case APPROVED -> {
                c.fillRect(5, 0, 8, 5, OUTLINE);
                c.fillRect(6, 1, 6, 3, new Color(44, 186, 98));
                c.setPixel(7, 2, Color.WHITE);
                c.setPixel(8, 3, Color.WHITE);
                c.setPixel(9, 2, Color.WHITE);
                c.setPixel(10, 1, Color.WHITE);
            }
            case REJECTED -> {
                c.fillRect(5, 0, 8, 5, OUTLINE);
                c.fillRect(6, 1, 6, 3, new Color(216, 58, 66));
                c.setPixel(7, 1, Color.WHITE);
                c.setPixel(10, 1, Color.WHITE);
                c.setPixel(8, 2, Color.WHITE);
                c.setPixel(9, 2, Color.WHITE);
                c.setPixel(7, 3, Color.WHITE);
                c.setPixel(10, 3, Color.WHITE);
            }
            case SIGNAL_OK -> {
                c.fillRect(4, 0, 10, 5, OUTLINE);
                c.fillRect(5, 1, 8, 3, new Color(34, 178, 108));
                c.fillRect(6, 3, 1, 1, Color.WHITE);
                c.fillRect(8, 2, 1, 2, Color.WHITE);
                c.fillRect(10, 1, 1, 3, Color.WHITE);
            }
            case SIGNAL_OFF -> {
                c.fillRect(4, 0, 10, 5, OUTLINE);
                c.fillRect(5, 1, 8, 3, new Color(224, 138, 44));
                c.setPixel(8, 1, Color.WHITE);
                c.setPixel(8, 2, Color.WHITE);
                c.setPixel(8, 3, Color.WHITE);
            }
            default -> { }
        }
    }

    // =========================================================================
    // UTILIDADES DE PIXEL ART Y FUENTE BITMAP 5x7
    // =========================================================================

    private static Color darken(Color c, float factor) {
        return new Color(
                Math.max(0, Math.round(c.getRed() * factor)),
                Math.max(0, Math.round(c.getGreen() * factor)),
                Math.max(0, Math.round(c.getBlue() * factor)),
                c.getAlpha()
        );
    }

    private static Color brighten(Color c, float factor) {
        return new Color(
                Math.min(255, Math.round(c.getRed() * factor)),
                Math.min(255, Math.round(c.getGreen() * factor)),
                Math.min(255, Math.round(c.getBlue() * factor)),
                c.getAlpha()
        );
    }

    private static void save(File file, BufferedImage img) throws IOException {
        ImageIO.write(img, "png", file);
    }

    private static final class PixelCanvas {
        final BufferedImage image;
        final int scale;

        PixelCanvas(int logicalW, int logicalH, int scale) {
            this.scale = scale;
            this.image = new BufferedImage(logicalW * scale, logicalH * scale, BufferedImage.TYPE_INT_ARGB);
        }

        void setPixel(int x, int y, Color col) {
            int argb = col.getRGB();
            int alpha = col.getAlpha();
            for (int dy = 0; dy < scale; dy++) {
                for (int dx = 0; dx < scale; dx++) {
                    int px = x * scale + dx;
                    int py = y * scale + dy;
                    if (px < 0 || py < 0 || px >= image.getWidth() || py >= image.getHeight()) continue;
                    if (alpha == 255) {
                        image.setRGB(px, py, argb);
                    } else if (alpha > 0) {
                        image.setRGB(px, py, blend(image.getRGB(px, py), col));
                    }
                }
            }
        }

        void fillRect(int x, int y, int w, int h, Color col) {
            for (int py = y; py < y + h; py++) {
                for (int px = x; px < x + w; px++) {
                    setPixel(px, py, col);
                }
            }
        }

        void drawRect(int x, int y, int w, int h, Color col) {
            fillRect(x, y, w, 1, col);
            fillRect(x, y + h - 1, w, 1, col);
            fillRect(x, y, 1, h, col);
            fillRect(x + w - 1, y, 1, h, col);
        }

        private static int blend(int dstArgb, Color src) {
            int da = (dstArgb >>> 24) & 0xFF;
            int dr = (dstArgb >>> 16) & 0xFF;
            int dg = (dstArgb >>> 8) & 0xFF;
            int db = dstArgb & 0xFF;

            float sa = src.getAlpha() / 255f;
            float inv = 1f - sa;
            int outA = Math.min(255, Math.round(src.getAlpha() + da * inv));
            if (outA == 0) return 0;
            int outR = Math.min(255, Math.round((src.getRed() * sa + dr * (da / 255f) * inv) / (outA / 255f)));
            int outG = Math.min(255, Math.round((src.getGreen() * sa + dg * (da / 255f) * inv) / (outA / 255f)));
            int outB = Math.min(255, Math.round((src.getBlue() * sa + db * (da / 255f) * inv) / (outA / 255f)));
            return (outA << 24) | (outR << 16) | (outG << 8) | outB;
        }
    }

    private static int measureText(String text, int scale) {
        if (text == null || text.isEmpty()) return 0;
        return text.length() * (6 * scale) - scale;
    }

    private static void drawPixelText(PixelCanvas c, String text, int x, int y, int scale, Color fg, Color shadow) {
        int cursorX = x;
        String upper = text.toUpperCase();
        for (int i = 0; i < upper.length(); i++) {
            String[] glyph = FONT_5X7.getOrDefault(upper.charAt(i), FONT_5X7.get(' '));
            for (int r = 0; r < glyph.length; r++) {
                String row = glyph[r];
                for (int col = 0; col < row.length(); col++) {
                    if (row.charAt(col) == '#') {
                        if (shadow != null) {
                            c.fillRect(cursorX + col * scale + 1, y + r * scale + 1, scale, scale, shadow);
                        }
                        c.fillRect(cursorX + col * scale, y + r * scale, scale, scale, fg);
                    }
                }
            }
            cursorX += 6 * scale;
        }
    }

    private static Map<Character, String[]> buildFont() {
        Map<Character, String[]> f = new HashMap<>();
        f.put(' ', new String[]{".....",".....",".....",".....",".....",".....","....."});
        f.put('-', new String[]{".....",".....",".....","#####",".....",".....","....."});
        f.put('0', new String[]{".###.","#...#","#..##","#.#.#","##..#","#...#",".###."});
        f.put('1', new String[]{"..#..",".###.","..#..","..#..","..#..","..#..",".###."});
        f.put('2', new String[]{".###.","#...#","....#","..##.",".#...","#....","#####"});
        f.put('3', new String[]{".###.","#...#","....#","..##.","....#","#...#",".###."});
        f.put('4', new String[]{"...#.","..##.",".#.#.","#..#.","#####","...#.","...#."});
        f.put('5', new String[]{"#####","#....","####.","....#","....#","#...#",".###."});
        f.put('6', new String[]{".###.","#....","####.","#...#","#...#","#...#",".###."});
        f.put('7', new String[]{"#####","....#","...#.","..#..",".#...",".#...",".#..."});
        f.put('A', new String[]{".###.","#...#","#...#","#####","#...#","#...#","#...#"});
        f.put('B', new String[]{"####.","#...#","#...#","####.","#...#","#...#","####."});
        f.put('C', new String[]{".###.","#...#","#....","#....","#....","#...#",".###."});
        f.put('D', new String[]{"####.","#...#","#...#","#...#","#...#","#...#","####."});
        f.put('E', new String[]{"#####","#....","#....","####.","#....","#....","#####"});
        f.put('F', new String[]{"#####","#....","#....","####.","#....","#....","#...."});
        f.put('G', new String[]{".###.","#...#","#....","#..##","#...#","#...#",".###."});
        f.put('H', new String[]{"#...#","#...#","#...#","#####","#...#","#...#","#...#"});
        f.put('I', new String[]{".###.","..#..","..#..","..#..","..#..","..#..",".###."});
        f.put('L', new String[]{"#....","#....","#....","#....","#....","#....","#####"});
        f.put('M', new String[]{"#...#","##.##","#.#.#","#...#","#...#","#...#","#...#"});
        f.put('N', new String[]{"#...#","##..#","#.#.#","#..##","#...#","#...#","#...#"});
        f.put('O', new String[]{".###.","#...#","#...#","#...#","#...#","#...#",".###."});
        f.put('P', new String[]{"####.","#...#","#...#","####.","#....","#....","#...."});
        f.put('R', new String[]{"####.","#...#","#...#","####.","#.#..","#..#.","#...#"});
        f.put('S', new String[]{".####","#....","#....",".###.","....#","....#","####."});
        f.put('T', new String[]{"#####","..#..","..#..","..#..","..#..","..#..","..#.."});
        f.put('U', new String[]{"#...#","#...#","#...#","#...#","#...#","#...#",".###."});
        f.put('V', new String[]{"#...#","#...#","#...#","#...#","#...#",".#.#.","..#.."});
        f.put('W', new String[]{"#...#","#...#","#...#","#...#","#.#.#","##.##","#...#"});
        f.put('Z', new String[]{"#####","....#","...#.","..#..",".#...","#....","#####"});
        return f;
    }
}

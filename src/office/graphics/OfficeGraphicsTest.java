package office.graphics;

import base.Panel;
import base.Sprite;
import base.Window;
import office.model.OfficeLayout;

import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Prueba integral de la parte gráfica distribuida según README_GRAFICA.md:
 * 1) Verifica existencia, dimensiones y validez de protocolo de todos los sprites.
 * 2) Levanta Matriz y Sucursal reales (TCP) y comprueba escena idéntica en ambas ventanas.
 * 3) Verifica actualización dinámica de impresora B2, bandejas B4/B5/B6, puerta y ocultado de sprites.
 * 4) Opcionalmente exporta una captura renderizada de base.Panel si se pasa ruta por argumento.
 */
public final class OfficeGraphicsTest {

    private static int failures = 0;

    public static void main(String[] args) throws Exception {
        String previewOutPath = args.length > 0 ? args[0] : null;
        int port = 5066;

        // 1. Verificar assets en disco y compatibilidad con protocolo ruta//x//y//order//index
        boolean allAssetsExist = true;
        boolean allProtocolValid = true;
        for (String path : SpriteCatalog.allPaths()) {
            File f = new File(path);
            if (!f.isFile()) {
                System.out.println("  Falta archivo: " + path);
                allAssetsExist = false;
                continue;
            }
            BufferedImage img = ImageIO.read(f);
            if (img == null) {
                System.out.println("  Imagen inválida: " + path);
                allAssetsExist = false;
            }
            Sprite s = new Sprite(path, 12.5f, 34.5f, 10f, 7);
            Sprite parsed = Sprite.fromSubmissionFormat(Sprite.toSubmissionFormat(s));
            if (!s.equals(parsed)) {
                System.out.println("  Fallo protocolo en ruta: " + path);
                allProtocolValid = false;
            }
        }
        BufferedImage bg = ImageIO.read(new File(SpriteCatalog.OFFICE_BG));
        BufferedImage chr = ImageIO.read(new File(SpriteCatalog.RECEPTIONIST_IDLE));
        check("1  Todos los 67 sprites existen y son PNG válidos", allAssetsExist);
        check("1b Todas las rutas pasan protocolo ruta//x//y//order//index", allProtocolValid);
        check("1c Fondo office_bg.png mide exactamente 784x561",
                bg != null && bg.getWidth() == Panel.SCENE_WIDTH && bg.getHeight() == Panel.SCENE_HEIGHT);
        check("1d Personajes miden 36x44 px",
                chr != null && chr.getWidth() == SpriteCatalog.CHAR_WIDTH && chr.getHeight() == SpriteCatalog.CHAR_HEIGHT);

        // 2. Levantar Matriz y Sucursal sin ventanas emergentes (headless-friendly con Panel real)
        DistributedGraphicsSession matriz =
                DistributedGraphicsSession.startMatriz("TEST-Office-Matriz", port, false);
        check("2  Matriz inicia servidor de sprites", waitUntil(matriz::isNetworkReady, 3000));

        // Poblar personajes de Matriz en sus estaciones
        SpriteAvatar pam = SpriteAvatar.forCharacter(
                SpriteCatalog.RECEPTIONIST_WORK, OfficeLayout.RECEPTIONIST_DESK.x, OfficeLayout.RECEPTIONIST_DESK.y,
                matriz.nextSpriteId(), matriz.getPublisher());
        pam.publishNow();

        SpriteAvatar jim = SpriteAvatar.forCharacter(
                SpriteCatalog.SELLER_WORK, OfficeLayout.SELLER_DESK.x, OfficeLayout.SELLER_DESK.y,
                matriz.nextSpriteId(), matriz.getPublisher());
        jim.publishNow();

        SpriteAvatar michael = SpriteAvatar.forCharacter(
                SpriteCatalog.SUPERVISOR_WORK, OfficeLayout.SUPERVISOR_DESK.x, OfficeLayout.SUPERVISOR_DESK.y,
                matriz.nextSpriteId(), matriz.getPublisher());
        michael.publishNow();

        SpriteAvatar angela = SpriteAvatar.forCharacter(
                SpriteCatalog.ADMIN_WORK, OfficeLayout.ADMIN_DESK.x, OfficeLayout.ADMIN_DESK.y,
                matriz.nextSpriteId(), matriz.getPublisher());
        angela.publishNow();

        SpriteAvatar clientA = SpriteAvatar.forCharacter(
                SpriteCatalog.CLIENT_A_WAIT, OfficeLayout.B3_QUEUE.x, OfficeLayout.B3_QUEUE.y,
                matriz.nextSpriteId(), matriz.getPublisher());
        clientA.publishNow();

        SpriteAvatar clientB = SpriteAvatar.forCharacter(
                SpriteCatalog.CLIENT_B_OK, OfficeLayout.CLIENT_WAIT_AREA.x, OfficeLayout.CLIENT_WAIT_AREA.y,
                matriz.nextSpriteId(), matriz.getPublisher());
        clientB.publishNow();

        SpriteAvatar clientC = SpriteAvatar.forCharacter(
                SpriteCatalog.CLIENT_C_IDLE, OfficeLayout.B1_RECEPTION.x, OfficeLayout.B1_RECEPTION.y,
                matriz.nextSpriteId(), matriz.getPublisher());
        clientC.publishNow();

        // Conectar Sucursal (conexión tardía: debe recibir plano + mobiliario + personajes de Matriz)
        DistributedGraphicsSession sucursal =
                DistributedGraphicsSession.startSucursal("TEST-Office-Sucursal", "localhost", port, false);
        check("3  Sucursal conecta al servidor de sprites", waitUntil(sucursal::isNetworkReady, 4000));

        // Publicar personajes de Sucursal (Dwight en B2 Impresora y agente de red en Acceso Sede)
        SpriteAvatar dwight = SpriteAvatar.forCharacter(
                SpriteCatalog.SELLER_BRANCH_PRINT, OfficeLayout.B2_PRINTER.x, OfficeLayout.B2_PRINTER.y,
                sucursal.nextSpriteId(), sucursal.getPublisher());
        dwight.publishNow();

        SpriteAvatar branchAgent = SpriteAvatar.forCharacter(
                SpriteCatalog.BRANCH_ACTIVE, OfficeLayout.BRANCH_GATE.x, OfficeLayout.BRANCH_GATE.y,
                sucursal.nextSpriteId(), sucursal.getPublisher());
        branchAgent.publishNow();

        SpriteAvatar restingSeller = SpriteAvatar.forCharacter(
                SpriteCatalog.SUPERVISOR_REST, OfficeLayout.B7_REST.x, OfficeLayout.B7_REST.y,
                sucursal.nextSpriteId(), sucursal.getPublisher());
        restingSeller.publishNow();

        // Actualizar props dinámicos (impresora ocupada, bandejas con documentos, puerta activa)
        matriz.getScenePublisher().updateDynamicProps(true, 2, 5, 3, 3, 1, 5, true);

        check("4  Matriz y Sucursal tienen exactamente la misma escena y orden de dibujo",
                waitUntil(() -> sameScene(matriz.getWindow(), sucursal.getWindow()), 4000));

        // Exportar captura real de base.Panel si se solicitó (antes de ocultar cliente)
        if (previewOutPath != null && !previewOutPath.isBlank()) {
            matriz.getWindow().awaitPendingUpdates();
            sucursal.getWindow().awaitPendingUpdates();
            renderPanelToPng(sucursal.getWindow(), new File(previewOutPath));
            System.out.println("  INFO  Captura de escena Sucursal guardada en: " + previewOutPath);
        }

        // 5. Probar ocultado distribuido de cliente finalizado (transparent.png fuera de vista)
        clientB.hide();
        check("5  Ocultar sprite (transparent.png) se sincroniza en ambas ventanas",
                waitUntil(() -> sameScene(matriz.getWindow(), sucursal.getWindow())
                        && spritePathOf(sucursal.getWindow(), clientB.getIndex()).equals(SpriteCatalog.TRANSPARENT), 3000));

        // 6. Probar movimiento animado + Y-sorting sincronizado
        jim.moveAndAnimate(OfficeLayout.B5_TRAY.x, OfficeLayout.B5_TRAY.y, SpriteCatalog.SELLER_WALK1);
        dwight.moveAndAnimate(OfficeLayout.B7_REST.x - 24, OfficeLayout.B7_REST.y, SpriteCatalog.SELLER_BRANCH_REST);
        check("6  Movimientos y frames de ambas sedes convergen idénticos",
                waitUntil(() -> sameScene(matriz.getWindow(), sucursal.getWindow()), 4000));

        sucursal.stop();
        matriz.stop();

        System.out.println(failures == 0 ? "\nOFFICE GRAPHICS TEST: PASS" : "\nOFFICE GRAPHICS TEST: FAIL (" + failures + ")");
        System.exit(failures == 0 ? 0 : 1);
    }

    private static void renderPanelToPng(Window window, File outFile) throws Exception {
        if (outFile.getParentFile() != null) {
            outFile.getParentFile().mkdirs();
        }
        BufferedImage img = new BufferedImage(Panel.SCENE_WIDTH, Panel.SCENE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        SwingUtilities.invokeAndWait(() -> {
            JComponent comp = window.getSceneComponent();
            comp.setSize(Panel.SCENE_WIDTH, Panel.SCENE_HEIGHT);
            Graphics2D g2 = img.createGraphics();
            comp.paint(g2);
            g2.dispose();
        });
        ImageIO.write(img, "png", outFile);
    }

    private static String spritePathOf(Window window, int index) {
        for (Sprite s : window.getSceneSnapshot()) {
            if (s.getIndex() == index) return s.getSprite();
        }
        return "";
    }

    private static boolean sameScene(Window a, Window b) {
        List<Sprite> sa = a.getSceneSnapshot();
        List<Sprite> sb = b.getSceneSnapshot();
        return !sa.isEmpty() && sa.equals(sb);
    }

    private static boolean waitUntil(BooleanSupplier condition, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) return true;
            Thread.sleep(25);
        }
        return condition.getAsBoolean();
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "  PASS  " : "  FAIL  ") + name);
        if (!ok) failures++;
    }
}

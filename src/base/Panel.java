package base;

import javax.swing.JPanel;
import javax.imageio.ImageIO;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Color;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Almacena y dibuja los sprites. Solo debe ser usado a través de Window.
 *
 * Sincronización:
 *  - 'sprites' se protege con synchronized(this). Las mutaciones llegan por el
 *    EDT (Window usa invokeLater), pero se mantiene el candado como protección
 *    mientras haya lectores fuera del EDT (snapshot()).
 *  - paintComponent trabaja sobre una COPIA ordenada, así que nunca dibuja
 *    mientras otro hilo modifica el mapa.
 *  - Los Sprite son inmutables, por lo que la copia es consistente.
 *  - La caché de imágenes es concurrente para permitir precarga fuera del EDT.
 */
public class Panel extends JPanel {

    /** Dimensiones del área útil estándar (ventana ~800x600 con bordes). */
    public static final int SCENE_WIDTH = 784;
    public static final int SCENE_HEIGHT = 561;

    // Mayor 'order' queda encima; en empate decide el index, para que ambas
    // computadoras dibujen exactamente en el mismo orden.
    private static final Comparator<Sprite> DRAW_ORDER =
            Comparator.comparingDouble(Sprite::getOrder).thenComparingInt(Sprite::getIndex);

    private final Map<Integer, Sprite> sprites = new HashMap<>();   // synchronized(this)

    // Caché concurrente: permite precargar imágenes fuera del EDT antes de pintar.
    private final Map<String, BufferedImage> imageCache = new ConcurrentHashMap<>();
    private final Set<String> missingImages = ConcurrentHashMap.newKeySet();

    public Panel() {
        setBackground(new Color(38, 43, 52));
        setPreferredSize(new Dimension(SCENE_WIDTH, SCENE_HEIGHT));
        setDoubleBuffered(true);
    }

    /**
     * Precarga una colección de rutas de imagen en caché. Puede llamarse fuera
     * del EDT al arrancar para evitar pausas en el primer repintado.
     */
    public void preloadImages(Collection<String> paths) {
        if (paths == null) return;
        for (String path : paths) {
            preloadImage(path);
        }
    }

    /** Precarga una imagen individual en caché y devuelve true si se encontró. */
    public boolean preloadImage(String path) {
        return getImage(path) != null;
    }

    public void setSprite(Sprite sprite) {
        if (sprite == null) return;

        synchronized (this) {
            sprites.put(sprite.getIndex(), sprite);
        }
        repaint();
    }

    public void addSprite(Sprite sprite) {
        setSprite(sprite);
    }

    public void removeSprite(int index) {
        synchronized (this) {
            sprites.remove(index);
        }
        repaint();
    }

    public void clearSprites() {
        synchronized (this) {
            sprites.clear();
        }
        repaint();
    }

    /** Copia consistente de la escena, en orden de dibujo. */
    public synchronized List<Sprite> snapshot() {
        List<Sprite> ordered = new ArrayList<>(sprites.values());
        ordered.sort(DRAW_ORDER);
        return ordered;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2d = (Graphics2D) g.create();

        g2d.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_OFF
        );

        g2d.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
        );

        for (Sprite sprite : snapshot()) {
            drawSprite(g2d, sprite);
        }

        g2d.dispose();
    }

    private void drawSprite(Graphics2D g2d, Sprite sprite) {
        BufferedImage image = getImage(sprite.getSprite());
        int x = Math.round(sprite.getX());
        int y = Math.round(sprite.getY());

        if (image != null) {
            g2d.drawImage(image, x, y, null);
        } else {
            // Representación temporal cuando no se encuentra la imagen.
            g2d.setColor(Color.BLUE);
            g2d.fillRect(x, y, 50, 50);

            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.drawString(String.valueOf(sprite.getIndex()), x + 5, y + 25);
        }
    }

    private BufferedImage getImage(String path) {
        if (path == null || path.isEmpty() || missingImages.contains(path)) return null;

        BufferedImage cached = imageCache.get(path);
        if (cached != null) return cached;

        BufferedImage loaded = loadImageFromDiskOrResource(path);
        if (loaded != null) {
            BufferedImage existing = imageCache.putIfAbsent(path, loaded);
            return existing != null ? existing : loaded;
        }

        // Caché negativa: evita reintentar (y escribir en consola) en cada repintado.
        if (missingImages.add(path)) {
            System.out.println("No se pudo cargar el sprite: " + path);
        }
        return null;
    }

    private static BufferedImage loadImageFromDiskOrResource(String path) {
        // 1) Ruta relativa al directorio de trabajo (comportamiento principal).
        File file = new File(path);
        if (file.isFile()) {
            try {
                BufferedImage image = ImageIO.read(file);
                if (image != null) return image;
            } catch (IOException ignored) {
                // Intentar fallback por classpath
            }
        }

        // 2) Fallback por recurso empaquetado (soporte para .jar).
        String resourcePath = path.startsWith("/") ? path : "/" + path;
        URL resource = Panel.class.getResource(resourcePath);
        if (resource != null) {
            try {
                return ImageIO.read(resource);
            } catch (IOException ignored) {
                return null;
            }
        }
        return null;
    }
}

package base;

import javax.swing.JPanel;
import javax.imageio.ImageIO;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Color;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
 */
public class Panel extends JPanel {

    // Mayor 'order' queda encima; en empate decide el index, para que ambas
    // computadoras dibujen exactamente en el mismo orden.
    private static final Comparator<Sprite> DRAW_ORDER =
            Comparator.comparingDouble(Sprite::getOrder).thenComparingInt(Sprite::getIndex);

    private final Map<Integer, Sprite> sprites = new HashMap<>();   // synchronized(this)

    // Solo se tocan desde paintComponent (EDT).
    private final Map<String, BufferedImage> imageCache = new HashMap<>();
    private final Set<String> missingImages = new HashSet<>();

    public Panel() {
        setBackground(new Color(235, 235, 235));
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
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        g2d.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR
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

        try {
            BufferedImage image = ImageIO.read(new File(path));

            if (image != null) {
                imageCache.put(path, image);
                return image;
            }
        } catch (IOException e) {
            // se registra una sola vez abajo
        }

        // Caché negativa: evita reintentar (y escribir en consola) en cada repintado.
        missingImages.add(path);
        System.out.println("No se pudo cargar el sprite: " + path);
        return null;
    }
}

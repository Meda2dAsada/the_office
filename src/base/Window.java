package base;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.lang.reflect.InvocationTargetException;
import java.util.Collection;
import java.util.List;

/**
 * API gráfica pública. Client, Server y ClientManager solo hablan con Window;
 * nunca tocan el Panel. Todos los métodos de actualización se pueden llamar
 * desde cualquier hilo: se encolan en el EDT con invokeLater (que además
 * conserva el orden FIFO de las llamadas).
 *
 * La ventana debe crearse en el EDT:
 *   SwingUtilities.invokeLater(() -> new Window());
 */
public class Window extends JFrame {

    private final Panel panel;

    public Window() {
        this("Simulator", true);
    }

    public Window(String title) {
        this(title, true);
    }

    /**
     * Crea la ventana gráfica con área útil exacta ({@link Panel#SCENE_WIDTH}x{@link Panel#SCENE_HEIGHT}).
     * Si {@code showFrame} es {@code false}, el panel queda listo para incrustarse en otro contenedor Swing
     * sin abrir un segundo JFrame independiente.
     */
    public Window(String title, boolean showFrame) {
        setTitle(title);
        setDefaultCloseOperation(showFrame ? JFrame.EXIT_ON_CLOSE : JFrame.DISPOSE_ON_CLOSE);
        setResizable(false);

        panel = new Panel();

        if (showFrame) {
            add(panel);
            pack();
            setLocationRelativeTo(null);
            setVisible(true);
        }
    }

    /** Componente de escena para incrustar dentro de otro contenedor Swing (p. ej. DashboardFrame). */
    public JComponent getSceneComponent() {
        return panel;
    }

    /**
     * Precarga sprites en caché. Es seguro llamarlo fuera del EDT al iniciar la aplicación
     * para evitar pausas en el primer repintado.
     */
    public void preloadImages(Collection<String> paths) {
        panel.preloadImages(paths);
    }

    // Actualiza o agrega un sprite según su índice.
    public void updateSprite(Sprite sprite) {
        if (sprite == null) return;

        SwingUtilities.invokeLater(() -> panel.setSprite(sprite));
    }

    // Recibe directamente el formato que se envía por sockets.
    public void updateSprites(String spriteString) {
        Sprite sprite = Sprite.fromSubmissionFormat(spriteString);

        if (sprite == null) {
            System.out.println("Formato de sprite inválido: " + spriteString);
            return;
        }

        updateSprite(sprite);
    }

    // Agrega un sprite.
    public void addSprite(Sprite sprite) {
        if (sprite == null) return;

        SwingUtilities.invokeLater(() -> panel.addSprite(sprite));
    }

    // Elimina un sprite por su índice.
    public void removeSprite(int index) {
        SwingUtilities.invokeLater(() -> panel.removeSprite(index));
    }

    // Elimina todos los sprites.
    public void clearSprites() {
        SwingUtilities.invokeLater(panel::clearSprites);
    }

    /** Copia de la escena actual en orden de dibujo (útil para verificar que dos ventanas coinciden). */
    public List<Sprite> getSceneSnapshot() {
        return panel.snapshot();
    }

    /** Espera a que el EDT procese las actualizaciones encoladas hasta este momento (pruebas). */
    public void awaitPendingUpdates() throws InterruptedException {
        if (SwingUtilities.isEventDispatchThread()) return;
        try {
            SwingUtilities.invokeAndWait(() -> { });
        } catch (InvocationTargetException e) {
            throw new IllegalStateException(e.getCause());
        }
    }
}

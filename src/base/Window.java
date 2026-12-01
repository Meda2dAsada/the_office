package base;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.lang.reflect.InvocationTargetException;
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
        this("Simulator");
    }

    public Window(String title) {
        setTitle(title);
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        panel = new Panel();

        add(panel);

        setLocationRelativeTo(null);
        setVisible(true);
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

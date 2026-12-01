package office.graphics;

import base.Client;
import base.ClientType;
import base.Server;
import base.SpriteIds;
import base.SpritePublisher;
import base.Window;

import javax.swing.SwingUtilities;
import java.lang.reflect.InvocationTargetException;

/**
 * Administra el ciclo de vida gráfico distribuido respetando el orden estricto
 * de arranque indicado en README_GRAFICA.md:
 *   1) Crear la ventana Window en el EDT.
 *   2) Precargar las imágenes de sprites/ en caché.
 *   3) Arrancar Server (Matriz) o Client BIDIRECTIONAL (Sucursal).
 *   4) Publicar el fondo y mobiliario base únicamente desde la Matriz.
 */
public final class DistributedGraphicsSession {

    private final boolean matriz;
    private final String host;
    private final int port;
    private final Window window;
    private final SpriteIds spriteIds;
    private final SpritePublisher publisher;
    private final Server server;
    private final Client client;
    private final OfficeScenePublisher scenePublisher;

    private DistributedGraphicsSession(boolean matriz, String host, int port,
                                       Window window, SpriteIds spriteIds,
                                       Server server, Client client,
                                       OfficeScenePublisher scenePublisher) {
        this.matriz = matriz;
        this.host = host;
        this.port = port;
        this.window = window;
        this.spriteIds = spriteIds;
        this.server = server;
        this.client = client;
        this.publisher = matriz ? server : client;
        this.scenePublisher = scenePublisher;
    }

    /** Inicia sesión gráfica en modo Matriz (Server + publicación de plano y mobiliario). */
    public static DistributedGraphicsSession startMatriz(String windowTitle, int port, boolean showStandaloneFrame) {
        Window window = createWindowOnEdt(windowTitle, showStandaloneFrame);
        window.preloadImages(SpriteCatalog.allPaths());

        Server server = new Server(port, window);
        Thread acceptThread = new Thread(server::start, "base-sprite-server-" + port);
        acceptThread.setDaemon(true);
        acceptThread.start();

        SpriteIds ids = new SpriteIds(SpriteIds.HEADQUARTERS);
        OfficeScenePublisher scenePublisher = new OfficeScenePublisher(server, ids);
        scenePublisher.publishStaticScene();

        return new DistributedGraphicsSession(true, "0.0.0.0", port, window, ids, server, null, scenePublisher);
    }

    /** Inicia sesión gráfica en modo Sucursal (Client BIDIRECTIONAL, recibe escena de Matriz). */
    public static DistributedGraphicsSession startSucursal(String windowTitle, String host, int port, boolean showStandaloneFrame) {
        Window window = createWindowOnEdt(windowTitle, showStandaloneFrame);
        window.preloadImages(SpriteCatalog.allPaths());

        Client client = new Client(host, port, ClientType.BIDIRECTIONAL, window);
        client.start();

        SpriteIds ids = new SpriteIds(SpriteIds.BRANCH);
        return new DistributedGraphicsSession(false, host, port, window, ids, null, client, null);
    }

    private static Window createWindowOnEdt(String title, boolean showFrame) {
        if (SwingUtilities.isEventDispatchThread()) {
            return new Window(title, showFrame);
        }
        Window[] holder = new Window[1];
        try {
            SwingUtilities.invokeAndWait(() -> holder[0] = new Window(title, showFrame));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrumpido creando la ventana gráfica", e);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Error creando la ventana gráfica", e.getCause());
        }
        return holder[0];
    }

    public boolean isMatriz() { return matriz; }
    public String getHost() { return host; }
    public int getPort() { return port; }
    public Window getWindow() { return window; }
    public SpriteIds getSpriteIds() { return spriteIds; }
    public SpritePublisher getPublisher() { return publisher; }
    public OfficeScenePublisher getScenePublisher() { return scenePublisher; }

    public int nextSpriteId() {
        return spriteIds.next();
    }

    public boolean isNetworkReady() {
        return matriz ? (server != null && server.isListening()) : (client != null && client.isConnected());
    }

    public int getConnectedClientsCount() {
        if (matriz && server != null) return server.getClientCount();
        if (!matriz && client != null && client.isConnected()) return 1;
        return 0;
    }

    public String getNetworkStatusText() {
        if (matriz) {
            int count = getConnectedClientsCount();
            if (server != null && server.isListening()) {
                return "Sprites Server :" + port + " (" + count + " sucursal" + (count == 1 ? "" : "es") + ")";
            }
            return "Sprites Server :" + port + " (iniciando...)";
        }
        if (client != null && client.isConnected()) {
            return "Sprites Conectado a " + host + ":" + port;
        }
        return "Sprites Reconectando a " + host + ":" + port + "...";
    }

    public void stop() {
        if (server != null) server.stop();
        if (client != null) client.stop();
    }
}

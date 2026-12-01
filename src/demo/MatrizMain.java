package demo;

import base.*;
import javax.swing.SwingUtilities;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Ejemplo de traslado de un sprite; no ejecuta el proceso de pedidos de la oficina. */
public class MatrizMain implements SiteListener {
    private final Window ventana;
    private final Client conexion;
    private final SpriteIds ids;
    private final Map<String, Wanderer> preparados = new ConcurrentHashMap<>();

    public MatrizMain(String host, int puerto, Site sede) throws Exception {
        ids = new SpriteIds(sede == Site.STREET ? SpriteIds.STREET : SpriteIds.OFFICE);
        Window[] creada = new Window[1];
        SwingUtilities.invokeAndWait(() -> creada[0] = new Window("Demo: " + sede));
        ventana = creada[0];
        conexion = new Client(host, puerto, sede, this);
        conexion.start();
        conexion.setReady(true);
    }

    @Override
    public void onTransferPrepare(TransferData datos) {
        if (datos.getPayload().size() != 2) {
            throw new IllegalArgumentException("Faltan datos del ejemplo");
        }
        Sprite sprite = Sprite.fromSubmissionFormat(datos.getPayload().get(0));
        long periodo = Long.parseLong(datos.getPayload().get(1));
        if (sprite == null || periodo < 1) {
            throw new IllegalArgumentException("Datos del ejemplo no validos");
        }
        Sprite local = new Sprite(sprite.getSprite(), sprite.getX(), sprite.getY(),
                sprite.getOrder(), ids.next());
        preparados.putIfAbsent(datos.getTransferId(),
                new Wanderer(local, ventana::updateSprite, periodo));
    }

    @Override
    public void onTransferActivate(TransferData datos) {
        Wanderer agente = preparados.get(datos.getTransferId());
        if (agente == null) throw new IllegalStateException("Agente no preparado");
        agente.startAgent();
        System.out.println("Agente recibido en " + conexion.getSite());
    }

    @Override
    public void onTransferAbort(String id) {
        preparados.remove(id);
    }

    public void enviarEjemplo() throws InterruptedException {
        conexion.awaitGlobalActive();
        Sprite sprite = new Sprite("sprites/person.png", 100, 100, 1, ids.next());

        Wanderer agente = new Wanderer(sprite, ventana::updateSprite, 300) {
            private int pasos;
            private OutgoingTransfer traslado;

            @Override
            public void work() {
                super.work();
                if (++pasos != 5 || Thread.currentThread().isInterrupted()) return;
                traslado = conexion.beginTransfer(UUID.randomUUID().toString(),
                        conexion.getSite().other(),
                        List.of(Sprite.toSubmissionFormat(getSprite()), "300"));
                try {
                    if (!traslado.awaitPrepared(5000)) {
                        traslado.abort();
                        traslado = null;
                    }
                } catch (InterruptedException error) {
                    traslado.abort();
                    traslado = null;
                    Thread.currentThread().interrupt();
                }
                stopAgent();
            }

            @Override
            protected void onTerminated() {
                ventana.removeSprite(getIndex());
                if (traslado != null) traslado.commit();
            }
        };
        agente.startAgent();
    }

    // Ejecutar primero base.Server; despues esta sede y demo.SucursalMain.
    public static void main(String[] args) throws Exception {
        String host = args.length > 0 ? args[0] : "localhost";
        int puerto = args.length > 1 ? Integer.parseInt(args[1]) : 5000;
        new MatrizMain(host, puerto, Site.OFFICE);
    }
}

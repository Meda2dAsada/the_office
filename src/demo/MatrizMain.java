package demo;

import base.Server;
import base.Sprite;
import base.SpriteIds;
import base.Window;

import javax.swing.SwingUtilities;

/** Matriz: ventana + servidor + agentes locales.  Uso: java demo.MatrizMain [puerto] */
public class MatrizMain {

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 5000;

        // La ventana se crea en el EDT.
        Window[] holder = new Window[1];
        SwingUtilities.invokeAndWait(() -> holder[0] = new Window("The Office - Matriz"));
        Window window = holder[0];

        Server server = new Server(port, window);

        Thread acceptThread = new Thread(server::start, "server-accept");
        acceptThread.setDaemon(true);
        acceptThread.start();

        // Los agentes de la matriz publican a través del Server.
        SpriteIds ids = new SpriteIds(SpriteIds.HEADQUARTERS);

        new Wanderer(new Sprite("sprites/person.png", 100, 100, 1, ids.next()), server, 300).startAgent();
        new Wanderer(new Sprite("sprites/person.png", 300, 200, 2, ids.next()), server, 450).startAgent();
    }
}

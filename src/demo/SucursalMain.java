package demo;

import base.Client;
import base.ClientType;
import base.Sprite;
import base.SpriteIds;
import base.Window;

import javax.swing.SwingUtilities;

/** Sucursal: ventana + cliente + agentes locales.  Uso: java demo.SucursalMain [host] [puerto] */
public class SucursalMain {

    public static void main(String[] args) throws Exception {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 5000;

        Window[] holder = new Window[1];
        SwingUtilities.invokeAndWait(() -> holder[0] = new Window("The Office - Sucursal"));
        Window window = holder[0];

        // BIDIRECTIONAL: la sucursal publica sus propios agentes además de recibir.
        Client client = new Client(host, port, ClientType.BIDIRECTIONAL, window);
        client.start();   // conecta y reconecta en su propio hilo

        // Los agentes de la sucursal publican a través del Client.
        SpriteIds ids = new SpriteIds(SpriteIds.BRANCH);

        new Wanderer(new Sprite("sprites/person.png", 500, 300, 3, ids.next()), client, 350).startAgent();
        new Wanderer(new Sprite("sprites/person.png", 600, 100, 4, ids.next()), client, 500).startAgent();
    }
}

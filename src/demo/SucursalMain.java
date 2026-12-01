package demo;

import base.Site;

/** Calle: muestra un agente de ejemplo y lo traslada cuando ambas sedes estan listas. */
public class SucursalMain {
    public static void main(String[] args) throws Exception {
        String host = args.length > 0 ? args[0] : "localhost";
        int puerto = args.length > 1 ? Integer.parseInt(args[1]) : 5000;
        MatrizMain calle = new MatrizMain(host, puerto, Site.STREET);
        calle.enviarEjemplo();
    }
}

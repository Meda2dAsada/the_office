import InterfazRodrigotucambiatodoesto.VentanaCalle;
import InterfazRodrigotucambiatodoesto.VentanaSimulador;
import simulacion.EnlaceCalle;
import simulacion.EnlaceOficina;
import base.Client;
import base.Site;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        String modo = args.length > 0 ? args[0] : "oficina";
        String host = args.length > 1 ? args[1] : "localhost";
        int puerto = args.length > 2 ? Integer.parseInt(args[2]) : 5000;

        if (modo.equalsIgnoreCase("oficina")) {
            EnlaceOficina enlace = new EnlaceOficina(host, puerto);

            Client conexion = new Client(
                    host, puerto, Site.OFFICE, enlace
            );

            enlace.setConexion(conexion);
            conexion.start();

            SwingUtilities.invokeLater(() -> new VentanaSimulador(enlace));

        } else if (modo.equalsIgnoreCase("calle")) {
            EnlaceCalle enlace = new EnlaceCalle();

            Client conexion = new Client(
                    host, puerto, Site.STREET, enlace
            );

            enlace.setConexion(conexion);
            conexion.start();

            SwingUtilities.invokeLater(() -> new VentanaCalle(enlace));

        } else {
            throw new IllegalArgumentException(
                    "Usa oficina o calle, seguido del host y puerto"
            );
        }
    }
}
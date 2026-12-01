import InterfazRodrigotucambiatodoesto.VentanaSimulador;
import base.Client;
import base.Site;
import base.SiteListener;
import base.TransferData;
import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) {
        Client conexion = new Client(
                "localhost", 5000, Site.OFFICE, new SiteListener() {
                    @Override
                    public void onTransferPrepare(TransferData datos) {
                        // Falta conectar estos datos con ClienteOficina.
                        // No confirmar un traslado que aun no podemos recibir.
                        throw new IllegalStateException(
                                "La oficina aun no recibe clientes trasladados");
                    }
                });

        Thread hiloConexion = new Thread(
                conexion::connect, "Conexion-servidor");

        hiloConexion.setDaemon(true);
        hiloConexion.start();

        SwingUtilities.invokeLater(
                () -> new VentanaSimulador(conexion));
    }
}
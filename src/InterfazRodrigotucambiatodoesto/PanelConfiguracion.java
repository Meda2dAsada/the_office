package InterfazRodrigotucambiatodoesto;

import simulacion.Parametros;
import javax.swing.*;
import java.awt.*;
import java.text.ParseException;

public class PanelConfiguracion extends JPanel {
    private final JPanel campos = new JPanel(new GridLayout(0, 3, 6, 6));

    private final JSpinner clientes = numero(8, 1, 100);
    private final JSpinner recepcionistas = numero(2, 1, 10);
    private final JSpinner vendedores = numero(2, 1, 10);
    private final JSpinner supervisores = numero(1, 1, 10);
    private final JSpinner administradores = numero(1, 1, 10);
    private final JSpinner limite = numero(50, 1, 10000);

    private final JSpinner[] tiempos =
            new JSpinner[Parametros.TIEMPOS.length];

    private final JSpinner[] capacidades =
            new JSpinner[Parametros.MAXIMOS.length];

    public PanelConfiguracion() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createTitledBorder(
                "Parametros para el siguiente inicio"));

        agregar("Clientes", clientes, "1 a 100");
        agregar("Recepcionistas", recepcionistas, "1 a 10");
        agregar("Vendedores", vendedores, "1 a 10");
        agregar("Supervisores", supervisores, "1 a 10");
        agregar("Administradores", administradores, "1 a 10");
        agregar("Limite por pedido", limite, "unidades, no dinero");

        int[] valores = {
                400, 1200, 800, 1500, 1000, 700,
                2000, 1500, 2000, 1500, 1000, 1000
        };

        for (int i = 0; i < tiempos.length; i++) {
            tiempos[i] = numero(valores[i], 0, 30000);
            agregar(Parametros.TIEMPOS[i], tiempos[i], "ms");
        }

        for (int i = 0; i < capacidades.length; i++) {
            capacidades[i] = numero(
                    Parametros.MAXIMOS[i], 1, Parametros.MAXIMOS[i]);

            agregar(Parametros.RECURSOS[i], capacidades[i],
                    "de " + Parametros.MAXIMOS[i]);
        }

        campos.add(new JLabel("B1 a B7 activos"));
        campos.add(new JLabel("Cinco tipos de agentes activos"));
        campos.add(new JLabel("m <= n"));

        JScrollPane scroll = new JScrollPane(campos);
        scroll.setPreferredSize(new Dimension(720, 520));
        add(scroll);
    }

    private static JSpinner numero(int valor, int minimo, int maximo) {
        return new JSpinner(
                new SpinnerNumberModel(valor, minimo, maximo, 1));
    }

    private void agregar(String texto, JSpinner campo, String unidad) {
        campos.add(new JLabel(texto));
        campos.add(campo);
        campos.add(new JLabel(unidad));
    }

    public Parametros leer() {
        try {
            clientes.commitEdit();
            recepcionistas.commitEdit();
            vendedores.commitEdit();
            supervisores.commitEdit();
            administradores.commitEdit();
            limite.commitEdit();

            for (JSpinner campo : tiempos) campo.commitEdit();
            for (JSpinner campo : capacidades) campo.commitEdit();

        } catch (ParseException error) {
            throw new IllegalArgumentException(
                    "Revisa los valores de la configuracion");
        }

        int[] t = new int[tiempos.length];
        int[] c = new int[capacidades.length];

        for (int i = 0; i < t.length; i++) {
            t[i] = (Integer) tiempos[i].getValue();
        }

        for (int i = 0; i < c.length; i++) {
            c[i] = (Integer) capacidades[i].getValue();
        }

        return new Parametros(
                (Integer) clientes.getValue(),
                (Integer) recepcionistas.getValue(),
                (Integer) vendedores.getValue(),
                (Integer) supervisores.getValue(),
                (Integer) administradores.getValue(),
                (Integer) limite.getValue(),
                t, c);
    }
}
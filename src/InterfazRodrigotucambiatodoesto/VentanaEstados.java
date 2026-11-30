package InterfazRodrigotucambiatodoesto;

import agentes.AgenteOficina;
import simulacion.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class VentanaEstados extends JFrame {
    private final String[] tipos = {
            "Cliente", "Recepcionista", "Vendedor", "Supervisor", "Administrador"
    };

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{
                    "Estado Java", "Clientes", "Recepcionistas", "Vendedores",
                    "Supervisores", "Administradores", "Total"
            }, 0) {

        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };

    public VentanaEstados() {
        super("Tabla del Inciso c)");

        JTable tabla = new JTable(modelo);
        tabla.setRowHeight(24);
        tabla.setFillsViewportHeight(true);
        tabla.getTableHeader().setReorderingAllowed(false);

        add(new JScrollPane(tabla));
        setSize(950, 330);
        setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        setLocationByPlatform(true);
    }

    public void actualizar(Simulacion simulacion) {
        int[][] cantidades = new int[tipos.length][Thread.State.values().length];

        for (AgenteOficina agente : simulacion.getAgentes()) {
            for (int i = 0; i < tipos.length; i++) {
                if (agente.getTipo().equals(tipos[i])) {
                    cantidades[i][agente.getState().ordinal()]++;
                }
            }
        }

        modelo.setRowCount(0);

        for (Thread.State estado : Thread.State.values()) {
            Object[] fila = new Object[tipos.length + 2];
            fila[0] = estado;
            int total = 0;

            for (int i = 0; i < tipos.length; i++) {
                int cantidad = cantidades[i][estado.ordinal()];
                fila[i + 1] = cantidad;
                total += cantidad;
            }

            fila[fila.length - 1] = total;
            modelo.addRow(fila);
        }
    }
}
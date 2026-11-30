package InterfazRodrigotucambiatodoesto;

import agentes.AgenteOficina;
import agentes.ClienteOficina;
import simulacion.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.event.*;
import java.util.List;

public class VentanaBPMN extends JFrame {
    private List<AgenteOficina> agentes = List.of();

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Agente", "Tipo", "Actividad actual (BPMN)"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };

    public VentanaBPMN() {
        super("Tabla del Inciso f)");

        JTable tabla = new JTable(modelo);
        tabla.setRowHeight(24);
        tabla.setFillsViewportHeight(true);
        tabla.getTableHeader().setReorderingAllowed(false);

        tabla.getColumnModel().getColumn(0).setPreferredWidth(180);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(150);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(450);

        tabla.setToolTipText(
                "Doble clic en un cliente para consultar su resultado");

        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    mostrarResultado(tabla.rowAtPoint(e.getPoint()));
                }
            }
        });

        add(new JScrollPane(tabla));

        setSize(900, 500);
        setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        setLocationByPlatform(true);
    }

    private void mostrarResultado(int fila) {
        if (fila < 0 || fila >= agentes.size()) return;

        if (!(agentes.get(fila) instanceof ClienteOficina cliente)) {
            return;
        }

        AtencionFinal aviso = cliente.getNotificacion();

        String mensaje = aviso == null
                ? "Este cliente todavia no recibe su resultado."
                : aviso.getMensaje();

        JTextArea texto = new JTextArea(mensaje, 12, 42);
        texto.setEditable(false);
        texto.setCaretPosition(0);

        JOptionPane.showMessageDialog(
                this,
                new JScrollPane(texto),
                cliente.getName(),
                JOptionPane.INFORMATION_MESSAGE);
    }

    public void actualizar(Simulacion simulacion) {
        agentes = simulacion.getAgentes();
        modelo.setRowCount(agentes.size());

        for (int i = 0; i < agentes.size(); i++) {
            AgenteOficina agente = agentes.get(i);

            modelo.setValueAt(agente.getName(), i, 0);
            modelo.setValueAt(agente.getTipo(), i, 1);
            modelo.setValueAt(agente.getEstadoBpmn(), i, 2);
        }
    }
}
package InterfazRodrigotucambiatodoesto;

import agentes.AgenteOficina;
import simulacion.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * Tablero del Inciso c): conteo en vivo de hilos por Thread.State y tipo de agente.
 */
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

    private final JLabel totalHilosPill = TemaOficina.crearPildora(
            "Total hilos: 0", TemaOficina.DUNDER_AZUL_CLARO, Color.WHITE);

    public VentanaEstados() {
        super("Tabla del Inciso c) — Estados Java");
        TemaOficina.aplicarLookAndFeel();
        TemaOficina.aplicarIconoVentana(this);

        getContentPane().setBackground(TemaOficina.FONDO_APP);
        setLayout(new BorderLayout());

        add(TemaOficina.crearEncabezadoVentana(
                "Tabla del Inciso c) — Estados de Hilos Java",
                "Distribucion en tiempo real de Thread.State por tipo de agente",
                totalHilosPill
        ), BorderLayout.NORTH);

        JTable tabla = new JTable(modelo);
        TemaOficina.estilizarTabla(tabla);
        tabla.setRowHeight(32);

        tabla.getColumnModel().getColumn(0).setPreferredWidth(175);
        for (int i = 1; i <= 5; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(115);
        }
        tabla.getColumnModel().getColumn(6).setPreferredWidth(95);

        tabla.getColumnModel().getColumn(0).setCellRenderer(new RenderizadorEstado());
        DefaultTableCellRenderer numerico = new RenderizadorNumerico();
        for (int i = 1; i <= 6; i++) {
            tabla.getColumnModel().getColumn(i).setCellRenderer(numerico);
        }

        JPanel centro = new JPanel(new BorderLayout());
        centro.setBackground(TemaOficina.FONDO_APP);
        centro.setBorder(new EmptyBorder(10, 12, 12, 12));
        centro.add(TemaOficina.envolverTabla(tabla), BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);

        setSize(980, 360);
        setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        setLocationByPlatform(true);
    }

    public void actualizar(Simulacion simulacion) {
        int[][] cantidades = new int[tipos.length][Thread.State.values().length];
        int granTotal = 0;

        for (AgenteOficina agente : simulacion.getAgentes()) {
            granTotal++;
            for (int i = 0; i < tipos.length; i++) {
                if (agente.getTipo().equals(tipos[i])) {
                    cantidades[i][agente.getState().ordinal()]++;
                }
            }
        }

        totalHilosPill.setText("Total hilos: " + granTotal);
        totalHilosPill.revalidate();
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

    private static final class RenderizadorEstado extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            JPanel celda = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
            celda.setBackground(isSelected
                    ? table.getSelectionBackground()
                    : (row % 2 == 0 ? TemaOficina.SUPERFICIE : TemaOficina.FILA_ZEBRA));

            String txt = String.valueOf(value);
            Color fondo = TemaOficina.INFO_FONDO;
            Color texto = TemaOficina.NAVY_OSCURO;
            if (value instanceof Thread.State st) {
                switch (st) {
                    case RUNNABLE -> { fondo = TemaOficina.EXITO_FONDO; texto = TemaOficina.EXITO.darker(); }
                    case WAITING, TIMED_WAITING -> { fondo = TemaOficina.ALERTA_FONDO; texto = TemaOficina.ALERTA.darker(); }
                    case BLOCKED -> { fondo = TemaOficina.PELIGRO_FONDO; texto = TemaOficina.PELIGRO.darker(); }
                    case TERMINATED -> { fondo = new Color(226, 232, 240); texto = new Color(71, 85, 105); }
                    case NEW -> { fondo = TemaOficina.INFO_FONDO; texto = TemaOficina.DUNDER_AZUL; }
                }
            }
            celda.add(TemaOficina.crearPildora(txt, fondo, texto));
            return celda;
        }
    }

    private static final class RenderizadorNumerico extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            int val = (value instanceof Number n) ? n.intValue() : 0;
            boolean esTotal = column == 6;

            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            if (!isSelected) {
                Color base = row % 2 == 0 ? TemaOficina.SUPERFICIE : TemaOficina.FILA_ZEBRA;
                lbl.setBackground(esTotal ? new Color(235, 242, 252) : base);
            }

            if (esTotal) {
                lbl.setFont(TemaOficina.FUENTE_SUBTITULO);
                lbl.setForeground(val > 0 ? TemaOficina.DUNDER_AZUL : TemaOficina.TEXTO_SECUNDARIO);
            } else if (val > 0) {
                lbl.setFont(TemaOficina.FUENTE_NEGRITA);
                lbl.setForeground(TemaOficina.TEXTO_PRINCIPAL);
            } else {
                lbl.setFont(TemaOficina.FUENTE_NORMAL);
                lbl.setForeground(new Color(165, 176, 194));
            }
            return lbl;
        }
    }
}

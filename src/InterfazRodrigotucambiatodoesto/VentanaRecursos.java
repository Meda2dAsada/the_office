package InterfazRodrigotucambiatodoesto;

import agentes.AgenteOficina;
import simulacion.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * Tablero del Inciso d): resumen de agentes creados, recursos activos B1-B7,
 * ocupacion, colas de espera por tipo de agente e indicadores de atencion.
 */
public class VentanaRecursos extends JFrame {
    private final String[] tipos = {
            "Cliente", "Recepcionista", "Vendedor",
            "Supervisor", "Administrador"
    };

    private final DefaultTableModel agentes =
            modelo("Tipo de agente", "Cantidad total");

    private final DefaultTableModel recursos = modelo(
            "Recurso", "Capacidad m / n", "Ocupados o reservados", "Unidad",
            "Clientes esperando", "Recepcionistas esperando",
            "Vendedores esperando", "Supervisores esperando",
            "Administradores esperando");

    private final JLabel kpiRegistradas = crearTarjetaKpi("Registradas: 0", TemaOficina.INFO_FONDO, TemaOficina.DUNDER_AZUL);
    private final JLabel kpiRevisadas = crearTarjetaKpi("Revisadas: 0", new Color(237, 233, 254), TemaOficina.COLOR_SUPERVISOR);
    private final JLabel kpiAprobadas = crearTarjetaKpi("Aprobadas: 0", TemaOficina.EXITO_FONDO, TemaOficina.EXITO.darker());
    private final JLabel kpiRechazadas = crearTarjetaKpi("Rechazadas: 0", TemaOficina.PELIGRO_FONDO, TemaOficina.PELIGRO.darker());
    private final JLabel kpiTerminadas = crearTarjetaKpi("Terminadas: 0", new Color(224, 242, 254), new Color(3, 105, 161));
    private final JLabel kpiEspera = crearTarjetaKpi("Esperando resultado: 0", TemaOficina.ALERTA_FONDO, TemaOficina.ALERTA.darker());
    private final JLabel registros = new JLabel("Esperando inicio de simulacion...");

    public VentanaRecursos() {
        super("Tabla del Inciso d) — Agentes y Recursos B1–B7");
        TemaOficina.aplicarLookAndFeel();
        TemaOficina.aplicarIconoVentana(this);

        getContentPane().setBackground(TemaOficina.FONDO_APP);
        setLayout(new BorderLayout());

        // Encabezado + banda KPI
        JPanel norte = new JPanel(new BorderLayout());
        norte.add(TemaOficina.crearEncabezadoVentana(
                "Tabla del Inciso d) — Agentes y Recursos B1–B7",
                "Capacidad m/n, ocupacion en vivo y agentes esperando por cada recurso compartido",
                null
        ), BorderLayout.NORTH);

        JPanel barraKpis = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        barraKpis.setBackground(TemaOficina.SUPERFICIE);
        barraKpis.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, TemaOficina.BORDE_SUAVE));
        barraKpis.add(kpiRegistradas);
        barraKpis.add(kpiRevisadas);
        barraKpis.add(kpiAprobadas);
        barraKpis.add(kpiRechazadas);
        barraKpis.add(kpiTerminadas);
        barraKpis.add(kpiEspera);
        norte.add(barraKpis, BorderLayout.SOUTH);
        add(norte, BorderLayout.NORTH);

        // Panel central con ambas tablas bien proporcionadas
        JPanel centro = new JPanel(new BorderLayout(0, 10));
        centro.setBackground(TemaOficina.FONDO_APP);
        centro.setBorder(new EmptyBorder(10, 12, 8, 12));

        JPanel panelAgentes = crearSeccionAgentes();
        panelAgentes.setPreferredSize(new Dimension(0, 232));
        JPanel panelRecursos = crearSeccionRecursos();

        centro.add(panelAgentes, BorderLayout.NORTH);
        centro.add(panelRecursos, BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);

        // Barra inferior con resumen completo y mensaje de simulacion
        JPanel pie = new JPanel(new BorderLayout());
        pie.setBackground(TemaOficina.SUPERFICIE);
        pie.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, TemaOficina.BORDE_SUAVE),
                new EmptyBorder(7, 14, 7, 14)
        ));
        registros.setFont(TemaOficina.FUENTE_NEGRITA);
        registros.setForeground(TemaOficina.NAVY_OSCURO);
        pie.add(registros, BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);

        setSize(1440, 745);
        setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        setLocationByPlatform(true);
    }

    private static JLabel crearTarjetaKpi(String texto, Color fondo, Color colorTexto) {
        return TemaOficina.crearPildora(texto, fondo, colorTexto);
    }

    private static DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
    }

    private JPanel crearSeccionAgentes() {
        JTable tabla = new JTable(agentes);
        TemaOficina.estilizarTabla(tabla);
        tabla.setRowHeight(28);
        tabla.getColumnModel().getColumn(0).setCellRenderer(new RenderizadorTipoAgente());
        tabla.getColumnModel().getColumn(1).setCellRenderer(new RenderizadorCantidad(false));

        JPanel tarjeta = TemaOficina.crearTarjeta("Agentes creados en la jornada");
        tarjeta.add(TemaOficina.envolverTabla(tabla), BorderLayout.CENTER);
        return tarjeta;
    }

    private JPanel crearSeccionRecursos() {
        JTable tabla = new JTable(recursos);
        TemaOficina.estilizarTabla(tabla);
        tabla.setRowHeight(30);

        tabla.getColumnModel().getColumn(0).setPreferredWidth(210);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(105);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(145);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(85);
        tabla.getColumnModel().getColumn(4).setPreferredWidth(135);
        tabla.getColumnModel().getColumn(5).setPreferredWidth(175);
        tabla.getColumnModel().getColumn(6).setPreferredWidth(160);
        tabla.getColumnModel().getColumn(7).setPreferredWidth(165);
        tabla.getColumnModel().getColumn(8).setPreferredWidth(185);

        tabla.getColumnModel().getColumn(0).setCellRenderer(new RenderizadorNombreRecurso());
        tabla.getColumnModel().getColumn(1).setCellRenderer(new RenderizadorCentradoTexto());
        tabla.getColumnModel().getColumn(2).setCellRenderer(new RenderizadorOcupacion());
        tabla.getColumnModel().getColumn(3).setCellRenderer(new RenderizadorCentradoTexto());
        DefaultTableCellRenderer esperaRenderer = new RenderizadorCantidad(true);
        for (int i = 4; i <= 8; i++) {
            tabla.getColumnModel().getColumn(i).setCellRenderer(esperaRenderer);
        }

        JPanel tarjeta = TemaOficina.crearTarjeta("Recursos activos y colas de espera (B1 a B7)");
        tarjeta.add(TemaOficina.envolverTabla(tabla), BorderLayout.CENTER);
        return tarjeta;
    }

    private int contar(Simulacion s, String tipo, String estado) {
        int cantidad = 0;

        for (AgenteOficina a : s.getAgentes()) {
            if (a.getTipo().equals(tipo)
                    && a.getEstadoBpmn().startsWith(estado)) {
                cantidad++;
            }
        }

        return cantidad;
    }

    private void agregar(Parametros p, int indice, int ocupados, String unidad,
                         int clientes, int recepcionistas, int vendedores,
                         int supervisores, int administradores) {
        String nombre = Parametros.RECURSOS[indice];
        int capacidad = p.getCapacidad(indice);
        int maximo = Parametros.MAXIMOS[indice];

        if (indice == 0) {
            capacidad *= p.getRecepcionistas();
            maximo *= p.getRecepcionistas();
            nombre = "B1 Atencion (" + p.getRecepcionistas() + " puestos)";
        }

        recursos.addRow(new Object[]{
                nombre, capacidad + " / " + maximo, ocupados, unidad,
                clientes, recepcionistas, vendedores, supervisores, administradores
        });
    }

    public void actualizar(Simulacion s) {
        Parametros p = s.getParametros();

        int[] cantidades = {
                p.getClientes(), p.getRecepcionistas(), p.getVendedores(),
                p.getSupervisores(), p.getAdministradores()
        };

        agentes.setRowCount(0);

        for (int i = 0; i < tipos.length; i++) {
            agentes.addRow(new Object[]{tipos[i], cantidades[i]});
        }

        int[] r = s.getRecepcion().getDatos();
        int[] b2 = s.getImpresora().getDatos();
        int[] b7 = s.getDescanso().getDatos();

        recursos.setRowCount(0);

        agregar(p, 0, r[0], "Clientes", r[1],
                contar(s, "Recepcionista", "Esperar B1 libre"), 0, 0, 0);

        agregar(p, 1, b2[0], "Empleados", 0, 0,
                contar(s, "Vendedor", "Esperar aviso de B2"), 0,
                contar(s, "Administrador", "Esperar aviso de B2"));

        agregar(p, 2, r[1], "Clientes", r[2],
                contar(s, "Recepcionista", "Esperar cliente en B3"), 0, 0, 0);

        agregar(p, 3, s.getBandeja().getOcupados(), "Pedidos", 0,
                contar(s, "Recepcionista", "Esperar cupo en B4"),
                contar(s, "Vendedor", "Esperar aviso de pedido en B4"), 0, 0);

        agregar(p, 4, s.getRevision().getOcupados(), "Pedidos", 0, 0,
                contar(s, "Vendedor", "Esperar cupo en B5"),
                contar(s, "Supervisor", "Esperar aviso de revisiones en B5"), 0);

        agregar(p, 5, s.getResultados().getOcupados(), "Pedidos", 0, 0, 0,
                contar(s, "Supervisor", "Esperar cupo en B6"),
                contar(s, "Administrador", "Esperar aviso de resultados en B6"));

        agregar(p, 6, b7[0], "Empleados", 0,
                contar(s, "Recepcionista", "Esperar cupo en B7"),
                contar(s, "Vendedor", "Esperar cupo en B7"),
                contar(s, "Supervisor", "Esperar cupo en B7"),
                contar(s, "Administrador", "Esperar cupo en B7"));

        int[] resumen = s.getResultados().getResumen();
        int esperandoRes = contar(s, "Cliente", "Esperar el resultado en la zona");
        int finalizadas = s.getResultados().getFinalizadas();

        kpiRegistradas.setText("Registradas: " + r[3]);
        kpiRevisadas.setText("Revisadas: " + resumen[0]);
        kpiAprobadas.setText("Aprobadas: " + resumen[1]);
        kpiRechazadas.setText("Rechazadas: " + resumen[2]);
        kpiTerminadas.setText("Terminadas: " + finalizadas);
        kpiEspera.setText("Esperando resultado: " + esperandoRes);

        registros.setText(
                "Registradas: " + r[3]
                        + " | Revisadas: " + resumen[0]
                        + " | Aprobadas: " + resumen[1]
                        + " | Rechazadas: " + resumen[2]
                        + " | Atenciones terminadas: " + finalizadas
                        + " | Clientes en espera de resultado: " + esperandoRes
                        + " | " + s.getMensaje());
    }

    private static final class RenderizadorTipoAgente extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            JPanel celda = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
            celda.setBackground(isSelected
                    ? table.getSelectionBackground()
                    : (row % 2 == 0 ? TemaOficina.SUPERFICIE : TemaOficina.FILA_ZEBRA));
            String tipo = String.valueOf(value);
            celda.add(TemaOficina.crearPildora(tipo, TemaOficina.colorPorTipo(tipo), Color.WHITE));
            return celda;
        }
    }

    private static final class RenderizadorNombreRecurso extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            lbl.setFont(TemaOficina.FUENTE_NEGRITA);
            lbl.setForeground(TemaOficina.NAVY_OSCURO);
            lbl.setBorder(new EmptyBorder(0, 8, 0, 8));
            if (!isSelected) {
                lbl.setBackground(row % 2 == 0 ? TemaOficina.SUPERFICIE : TemaOficina.FILA_ZEBRA);
            }
            return lbl;
        }
    }

    private static final class RenderizadorCentradoTexto extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setFont(TemaOficina.FUENTE_NORMAL);
            lbl.setForeground(TemaOficina.TEXTO_PRINCIPAL);
            if (!isSelected) {
                lbl.setBackground(row % 2 == 0 ? TemaOficina.SUPERFICIE : TemaOficina.FILA_ZEBRA);
            }
            return lbl;
        }
    }

    private static final class RenderizadorCantidad extends DefaultTableCellRenderer {
        private final boolean resaltarEspera;

        RenderizadorCantidad(boolean resaltarEspera) {
            this.resaltarEspera = resaltarEspera;
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            int val = (value instanceof Number n) ? n.intValue() : 0;
            lbl.setHorizontalAlignment(SwingConstants.CENTER);

            if (!isSelected) {
                if (resaltarEspera && val > 0) {
                    lbl.setBackground(TemaOficina.ALERTA_FONDO);
                } else {
                    lbl.setBackground(row % 2 == 0 ? TemaOficina.SUPERFICIE : TemaOficina.FILA_ZEBRA);
                }
            }

            if (val > 0) {
                lbl.setFont(TemaOficina.FUENTE_NEGRITA);
                lbl.setForeground(resaltarEspera ? TemaOficina.ALERTA.darker() : TemaOficina.NAVY_OSCURO);
            } else {
                lbl.setFont(TemaOficina.FUENTE_NORMAL);
                lbl.setForeground(new Color(165, 176, 194));
            }
            return lbl;
        }
    }

    private static final class RenderizadorOcupacion extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            int ocupados = (value instanceof Number n) ? n.intValue() : 0;
            int cap = extraerCapacidad(table.getValueAt(row, 1));
            Color fondoFila = isSelected
                    ? table.getSelectionBackground()
                    : (row % 2 == 0 ? TemaOficina.SUPERFICIE : TemaOficina.FILA_ZEBRA);

            return new JPanel() {
                {
                    setBackground(fondoFila);
                }

                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                    int padX = 12;
                    int barH = 14;
                    int barY = (getHeight() - barH) / 2;
                    int barW = Math.max(40, getWidth() - padX * 2);

                    g2.setColor(new Color(226, 232, 240));
                    g2.fillRoundRect(padX, barY, barW, barH, 7, 7);

                    double ratio = cap > 0 ? Math.min(1.0, ocupados / (double) cap) : 0;
                    int fillW = (int) Math.round(barW * ratio);
                    if (fillW > 0) {
                        Color barColor = ratio >= 1.0 ? TemaOficina.PELIGRO
                                : (ratio >= 0.65 ? TemaOficina.ALERTA : TemaOficina.EXITO);
                        g2.setColor(barColor);
                        g2.fillRoundRect(padX, barY, Math.max(8, fillW), barH, 7, 7);
                    }

                    String txt = ocupados + " / " + cap;
                    g2.setFont(TemaOficina.FUENTE_BADGE);
                    FontMetrics fm = g2.getFontMetrics();
                    int tx = padX + (barW - fm.stringWidth(txt)) / 2;
                    int ty = barY + barH - 2;
                    g2.setColor(ratio >= 0.55 ? Color.WHITE : TemaOficina.NAVY_OSCURO);
                    g2.drawString(txt, tx, ty);
                    g2.dispose();
                }
            };
        }

        private static int extraerCapacidad(Object capObj) {
            if (capObj == null) return 1;
            String s = String.valueOf(capObj);
            int barra = s.indexOf('/');
            try {
                return Integer.parseInt((barra >= 0 ? s.substring(0, barra) : s).trim());
            } catch (NumberFormatException e) {
                return 1;
            }
        }
    }
}

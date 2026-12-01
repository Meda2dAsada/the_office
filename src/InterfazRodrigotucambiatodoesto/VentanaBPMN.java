package InterfazRodrigotucambiatodoesto;

import agentes.AgenteOficina;
import agentes.ClienteOficina;
import simulacion.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Tablero del Inciso f): actividad BPMN actual de cada agente en vivo, con filtro por tipo,
 * busqueda instantanea y consulta estilizada del comprobante o motivo de rechazo al dar doble clic.
 */
public class VentanaBPMN extends JFrame {
    private List<AgenteOficina> agentes = List.of();
    private List<AgenteOficina> visibles = List.of();

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Agente", "Tipo", "Actividad actual (BPMN)"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };

    private final JComboBox<String> filtroTipo = new JComboBox<>(new String[]{
            "Todos", "Cliente", "Recepcionista", "Vendedor", "Supervisor", "Administrador"
    });
    private final JTextField campoBusqueda = new JTextField(18);
    private final JLabel contador = TemaOficina.crearPildora(
            "0 agentes", TemaOficina.DUNDER_AZUL_CLARO, Color.WHITE);

    public VentanaBPMN() {
        super("Tabla del Inciso f) — Actividades BPMN");
        TemaOficina.aplicarLookAndFeel();
        TemaOficina.aplicarIconoVentana(this);

        getContentPane().setBackground(TemaOficina.FONDO_APP);
        setLayout(new BorderLayout());

        // Encabezado
        add(TemaOficina.crearEncabezadoVentana(
                "Tabla del Inciso f) — Actividades BPMN en Tiempo Real",
                "Doble clic en un cliente para consultar su comprobante de aprobacion o motivo de rechazo",
                contador
        ), BorderLayout.NORTH);

        // Barra de filtros
        JPanel barraFiltros = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        barraFiltros.setBackground(TemaOficina.SUPERFICIE);
        barraFiltros.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, TemaOficina.BORDE_SUAVE));

        JLabel lblTipo = new JLabel("Filtrar por tipo:");
        lblTipo.setFont(TemaOficina.FUENTE_NEGRITA);
        lblTipo.setForeground(TemaOficina.NAVY_OSCURO);
        barraFiltros.add(lblTipo);

        filtroTipo.setFont(TemaOficina.FUENTE_NORMAL);
        filtroTipo.addActionListener(e -> refrescarTabla());
        barraFiltros.add(filtroTipo);

        JLabel lblBuscar = new JLabel("Buscar agente o actividad:");
        lblBuscar.setFont(TemaOficina.FUENTE_NEGRITA);
        lblBuscar.setForeground(TemaOficina.NAVY_OSCURO);
        barraFiltros.add(lblBuscar);

        campoBusqueda.setFont(TemaOficina.FUENTE_NORMAL);
        campoBusqueda.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refrescarTabla(); }
            @Override public void removeUpdate(DocumentEvent e) { refrescarTabla(); }
            @Override public void changedUpdate(DocumentEvent e) { refrescarTabla(); }
        });
        barraFiltros.add(campoBusqueda);

        // Tabla BPMN
        JTable tabla = new JTable(modelo);
        TemaOficina.estilizarTabla(tabla);
        tabla.setRowHeight(30);

        tabla.getColumnModel().getColumn(0).setPreferredWidth(185);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(155);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(520);

        tabla.getColumnModel().getColumn(0).setCellRenderer(new RenderizadorAgente());
        tabla.getColumnModel().getColumn(1).setCellRenderer(new RenderizadorTipo());
        tabla.getColumnModel().getColumn(2).setCellRenderer(new RenderizadorActividad());

        tabla.setToolTipText("Doble clic en un cliente para consultar su resultado");

        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    mostrarResultado(tabla.rowAtPoint(e.getPoint()));
                }
            }
        });

        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setBackground(TemaOficina.FONDO_APP);
        centro.add(barraFiltros, BorderLayout.NORTH);

        JPanel marcoTabla = new JPanel(new BorderLayout());
        marcoTabla.setBackground(TemaOficina.FONDO_APP);
        marcoTabla.setBorder(new EmptyBorder(4, 12, 12, 12));
        marcoTabla.add(TemaOficina.envolverTabla(tabla), BorderLayout.CENTER);
        centro.add(marcoTabla, BorderLayout.CENTER);

        add(centro, BorderLayout.CENTER);

        setSize(960, 540);
        setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        setLocationByPlatform(true);
    }

    private void mostrarResultado(int fila) {
        if (fila < 0 || fila >= visibles.size()) return;
        if (!(visibles.get(fila) instanceof ClienteOficina cliente)) {
            return;
        }
        mostrarDialogoResultado(this, cliente);
    }

    /**
     * Presenta un comprobante o aviso de rechazo estilizado al estilo Dunder Mifflin.
     * Reutilizable desde la tabla BPMN y al dar doble clic sobre un cliente en el plano.
     */
    public static void mostrarDialogoResultado(Component padre, ClienteOficina cliente) {
        AtencionFinal aviso = cliente.getNotificacion();
        Solicitud sol = cliente.getSolicitud();

        JPanel contenedor = new JPanel(new BorderLayout(0, 10));
        contenedor.setBackground(TemaOficina.FONDO_APP);
        contenedor.setPreferredSize(new Dimension(470, 310));

        String titulo;
        Color colorBarra;
        String mensaje;

        if (aviso == null) {
            titulo = "Atencion en curso — " + cliente.getName();
            colorBarra = TemaOficina.DUNDER_AZUL;
            mensaje = "Este cliente todavia no recibe su resultado.\n\n"
                    + "Cliente: " + cliente.getName() + " (" + sol.getTipoCliente() + ")\n"
                    + "Pedido #: " + sol.getNumero() + "\n"
                    + "Actividad actual: " + cliente.getEstadoBpmn();
        } else if (aviso.getResultado().isAprobado()) {
            titulo = "PEDIDO APROBADO — " + cliente.getName();
            colorBarra = TemaOficina.EXITO;
            mensaje = aviso.getMensaje();
        } else {
            titulo = "PEDIDO RECHAZADO — " + cliente.getName();
            colorBarra = TemaOficina.PELIGRO;
            mensaje = aviso.getMensaje();
        }

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setBackground(colorBarra);
        cabecera.setBorder(new EmptyBorder(10, 14, 10, 14));
        JLabel lblTit = new JLabel(titulo);
        lblTit.setFont(TemaOficina.FUENTE_SUBTITULO);
        lblTit.setForeground(Color.WHITE);
        cabecera.add(lblTit, BorderLayout.WEST);

        JLabel lblTipo = new JLabel(sol.getTipoCliente() + " · Pedido #" + sol.getNumero());
        lblTipo.setFont(TemaOficina.FUENTE_PEQUENA);
        lblTipo.setForeground(new Color(240, 246, 255));
        cabecera.add(lblTipo, BorderLayout.EAST);
        contenedor.add(cabecera, BorderLayout.NORTH);

        JTextArea texto = new JTextArea(mensaje, 12, 42);
        texto.setEditable(false);
        texto.setFont(TemaOficina.FUENTE_MONO);
        texto.setBackground(TemaOficina.FONDO_PAPEL);
        texto.setForeground(TemaOficina.TEXTO_PRINCIPAL);
        texto.setBorder(new EmptyBorder(10, 12, 10, 12));
        texto.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(texto);
        scroll.setBorder(BorderFactory.createLineBorder(TemaOficina.BORDE_SUAVE, 1));
        contenedor.add(scroll, BorderLayout.CENTER);

        JOptionPane.showMessageDialog(
                padre,
                contenedor,
                cliente.getName() + " — Resultado de Atencion",
                JOptionPane.PLAIN_MESSAGE);
    }

    public void actualizar(Simulacion simulacion) {
        agentes = simulacion.getAgentes();
        refrescarTabla();
    }

    private void refrescarTabla() {
        String tipoSeleccionado = (String) filtroTipo.getSelectedItem();
        String consulta = campoBusqueda.getText() == null
                ? ""
                : campoBusqueda.getText().trim().toLowerCase(Locale.ROOT);

        List<AgenteOficina> filtrados = new ArrayList<>();
        for (AgenteOficina agente : agentes) {
            if (tipoSeleccionado != null && !"Todos".equals(tipoSeleccionado)
                    && !agente.getTipo().equals(tipoSeleccionado)) {
                continue;
            }
            if (!consulta.isEmpty()) {
                String nombre = agente.getName().toLowerCase(Locale.ROOT);
                String estado = agente.getEstadoBpmn().toLowerCase(Locale.ROOT);
                if (!nombre.contains(consulta) && !estado.contains(consulta)) {
                    continue;
                }
            }
            filtrados.add(agente);
        }

        visibles = filtrados;
        contador.setText("Mostrando " + visibles.size() + " / " + agentes.size());
        contador.revalidate();

        modelo.setRowCount(visibles.size());
        for (int i = 0; i < visibles.size(); i++) {
            AgenteOficina agente = visibles.get(i);
            modelo.setValueAt(agente.getName(), i, 0);
            modelo.setValueAt(agente.getTipo(), i, 1);
            modelo.setValueAt(agente.getEstadoBpmn(), i, 2);
        }
    }

    private static final class RenderizadorAgente extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            lbl.setFont(TemaOficina.FUENTE_NEGRITA);
            lbl.setForeground(TemaOficina.NAVY_OSCURO);
            lbl.setBorder(new EmptyBorder(0, 10, 0, 8));
            if (!isSelected) {
                lbl.setBackground(row % 2 == 0 ? TemaOficina.SUPERFICIE : TemaOficina.FILA_ZEBRA);
            }
            return lbl;
        }
    }

    private static final class RenderizadorTipo extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            JPanel celda = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
            celda.setBackground(isSelected
                    ? table.getSelectionBackground()
                    : (row % 2 == 0 ? TemaOficina.SUPERFICIE : TemaOficina.FILA_ZEBRA));
            String tipo = String.valueOf(value);
            celda.add(TemaOficina.crearPildora(tipo, TemaOficina.colorPorTipo(tipo), Color.WHITE));
            return celda;
        }
    }

    private static final class RenderizadorActividad extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            String txt = value == null ? "" : value.toString();
            String lower = txt.toLowerCase(Locale.ROOT);

            lbl.setBorder(new EmptyBorder(0, 10, 0, 10));
            if (!isSelected) {
                if (lower.contains("rechaz") || lower.contains("detenido")) {
                    lbl.setBackground(TemaOficina.PELIGRO_FONDO);
                    lbl.setForeground(TemaOficina.PELIGRO.darker());
                    lbl.setFont(TemaOficina.FUENTE_NEGRITA);
                } else if (lower.contains("finalizado") || lower.contains("aprobado") || lower.contains("confirmacion")) {
                    lbl.setBackground(TemaOficina.EXITO_FONDO);
                    lbl.setForeground(TemaOficina.EXITO.darker());
                    lbl.setFont(TemaOficina.FUENTE_NEGRITA);
                } else if (lower.startsWith("esperar")) {
                    lbl.setBackground(TemaOficina.ALERTA_FONDO);
                    lbl.setForeground(TemaOficina.ALERTA.darker());
                    lbl.setFont(TemaOficina.FUENTE_NORMAL);
                } else {
                    lbl.setBackground(row % 2 == 0 ? TemaOficina.SUPERFICIE : TemaOficina.FILA_ZEBRA);
                    lbl.setForeground(TemaOficina.TEXTO_PRINCIPAL);
                    lbl.setFont(TemaOficina.FUENTE_NORMAL);
                }
            }
            return lbl;
        }
    }
}

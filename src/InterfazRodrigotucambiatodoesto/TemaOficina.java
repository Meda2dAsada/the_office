package InterfazRodrigotucambiatodoesto;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

/**
 * Sistema de diseno visual coherente con la tematica "The Office WTC / Dunder Mifflin"
 * para todas las ventanas, botones, tarjetas, insignias y tablas del simulador.
 */
public final class TemaOficina {

    // Paleta principal Dunder Mifflin / Oficina corporativa moderna
    public static final Color NAVY_OSCURO = new Color(20, 34, 61);
    public static final Color DUNDER_AZUL = new Color(27, 79, 156);
    public static final Color DUNDER_AZUL_CLARO = new Color(47, 108, 198);
    public static final Color FONDO_APP = new Color(241, 244, 249);
    public static final Color FONDO_PAPEL = new Color(248, 247, 244);
    public static final Color SUPERFICIE = Color.WHITE;
    public static final Color FILA_ZEBRA = new Color(246, 248, 252);
    public static final Color BORDE_SUAVE = new Color(209, 217, 230);
    public static final Color TEXTO_PRINCIPAL = new Color(26, 36, 54);
    public static final Color TEXTO_SECUNDARIO = new Color(92, 106, 128);
    public static final Color TEXTO_CLARO = new Color(244, 248, 255);

    // Colores semanticos
    public static final Color EXITO = new Color(22, 154, 82);
    public static final Color EXITO_FONDO = new Color(225, 248, 234);
    public static final Color PELIGRO = new Color(214, 52, 62);
    public static final Color PELIGRO_FONDO = new Color(253, 231, 233);
    public static final Color ALERTA = new Color(217, 119, 6);
    public static final Color ALERTA_FONDO = new Color(254, 243, 199);
    public static final Color INFO = new Color(37, 99, 235);
    public static final Color INFO_FONDO = new Color(219, 234, 254);

    // Colores por tipo de agente (coinciden con el plano y las leyendas)
    public static final Color COLOR_CLIENTE = new Color(40, 110, 230);
    public static final Color COLOR_RECEPCIONISTA = new Color(216, 62, 88);
    public static final Color COLOR_VENDEDOR = new Color(32, 148, 76);
    public static final Color COLOR_SUPERVISOR = new Color(138, 68, 186);
    public static final Color COLOR_ADMINISTRADOR = new Color(224, 134, 28);

    // Tipografia
    public static final Font FUENTE_TITULO = new Font("Segoe UI", Font.BOLD, 17);
    public static final Font FUENTE_SUBTITULO = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FUENTE_NORMAL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FUENTE_NEGRITA = new Font("Segoe UI", Font.BOLD, 12);
    public static final Font FUENTE_PEQUENA = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FUENTE_BADGE = new Font("Segoe UI", Font.BOLD, 11);
    public static final Font FUENTE_MONO = new Font("Consolas", Font.PLAIN, 12);

    private static boolean lookAndFeelAplicado;

    private TemaOficina() {
    }

    public static synchronized void aplicarLookAndFeel() {
        if (lookAndFeelAplicado) return;
        lookAndFeelAplicado = true;
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        UIManager.put("Panel.background", FONDO_APP);
        UIManager.put("OptionPane.background", FONDO_APP);
        UIManager.put("OptionPane.messageForeground", TEXTO_PRINCIPAL);
        UIManager.put("TabbedPane.font", FUENTE_NEGRITA);
        UIManager.put("Label.font", FUENTE_NORMAL);
        UIManager.put("Button.font", FUENTE_NEGRITA);
        UIManager.put("Spinner.font", FUENTE_NORMAL);
        UIManager.put("ToolTip.background", NAVY_OSCURO);
        UIManager.put("ToolTip.foreground", TEXTO_CLARO);
        UIManager.put("ToolTip.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DUNDER_AZUL_CLARO, 1),
                new EmptyBorder(4, 8, 4, 8)
        ));
    }

    public static void aplicarIconoVentana(JFrame ventana) {
        BufferedImage icono = RepositorioSprites.obtener("dunder_badge.png");
        if (icono != null) {
            ventana.setIconImage(icono);
        }
    }

    public static Color colorPorTipo(String tipo) {
        if (tipo == null) return COLOR_CLIENTE;
        return switch (tipo) {
            case "Recepcionista" -> COLOR_RECEPCIONISTA;
            case "Vendedor" -> COLOR_VENDEDOR;
            case "Supervisor" -> COLOR_SUPERVISOR;
            case "Administrador" -> COLOR_ADMINISTRADOR;
            default -> COLOR_CLIENTE;
        };
    }

    public static String personajeTheOffice(String tipo, int indice) {
        if (tipo == null) return "Visitante";
        return switch (tipo) {
            case "Recepcionista" -> indice == 1 ? "Pam Beesly" : "Erin Hannon";
            case "Vendedor" -> (indice % 2 == 1) ? "Jim Halpert" : "Dwight Schrute";
            case "Supervisor" -> indice == 1 ? "Michael Scott" : "Jan Levinson";
            case "Administrador" -> indice == 1 ? "Angela Martin" : (indice % 2 == 0 ? "Oscar Martinez" : "Kevin Malone");
            default -> "Cliente Dunder Mifflin";
        };
    }

    public static JButton crearBoton(String texto, Color fondo, Color textoColor) {
        return new BotonEstilizado(texto, fondo, textoColor);
    }

    public static JButton crearBotonPrimario(String texto) {
        return crearBoton(texto, EXITO, Color.WHITE);
    }

    public static JButton crearBotonPeligro(String texto) {
        return crearBoton(texto, PELIGRO, Color.WHITE);
    }

    public static JButton crearBotonAcento(String texto) {
        return crearBoton(texto, DUNDER_AZUL_CLARO, Color.WHITE);
    }

    public static JButton crearBotonSecundario(String texto) {
        return crearBoton(texto, new Color(51, 68, 102), TEXTO_CLARO);
    }

    public static JLabel crearPildora(String texto, Color fondo, Color textoColor) {
        JLabel pildora = new JLabel(texto, SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }

            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(d.width + 10, d.height);
            }
        };
        pildora.setOpaque(false);
        pildora.setBackground(fondo);
        pildora.setForeground(textoColor);
        pildora.setFont(FUENTE_BADGE);
        pildora.setBorder(new EmptyBorder(4, 12, 4, 12));
        return pildora;
    }

    public static JPanel crearEncabezadoVentana(String titulo, String subtitulo, JComponent derecha) {
        JPanel barra = new JPanel(new BorderLayout(16, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                GradientPaint grad = new GradientPaint(
                        0, 0, NAVY_OSCURO,
                        getWidth(), 0, new Color(27, 62, 118));
                g2.setPaint(grad);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(245, 192, 66));
                g2.fillRect(0, getHeight() - 3, getWidth(), 3);
                g2.dispose();
            }
        };
        barra.setBorder(new EmptyBorder(10, 16, 12, 16));

        JPanel izquierda = new JPanel(new BorderLayout(10, 0));
        izquierda.setOpaque(false);

        BufferedImage badge = RepositorioSprites.obtener("dunder_badge.png");
        if (badge != null) {
            Image escalado = badge.getScaledInstance(34, 34, Image.SCALE_SMOOTH);
            JLabel lblBadge = new JLabel(new ImageIcon(escalado));
            lblBadge.setVerticalAlignment(SwingConstants.CENTER);
            izquierda.add(lblBadge, BorderLayout.WEST);
        }

        JPanel textos = new JPanel(new GridLayout(subtitulo != null && !subtitulo.isBlank() ? 2 : 1, 1, 0, 1));
        textos.setOpaque(false);

        JLabel lblTitulo = new JLabel(titulo);
        lblTitulo.setFont(FUENTE_TITULO);
        lblTitulo.setForeground(Color.WHITE);
        textos.add(lblTitulo);

        if (subtitulo != null && !subtitulo.isBlank()) {
            JLabel lblSub = new JLabel(subtitulo);
            lblSub.setFont(FUENTE_PEQUENA);
            lblSub.setForeground(new Color(188, 210, 240));
            textos.add(lblSub);
        }

        izquierda.add(textos, BorderLayout.CENTER);
        barra.add(izquierda, BorderLayout.CENTER);

        if (derecha != null) {
            JPanel envDerecha = new JPanel(new GridBagLayout());
            envDerecha.setOpaque(false);
            envDerecha.add(derecha);
            barra.add(envDerecha, BorderLayout.EAST);
        }

        return barra;
    }

    public static JPanel crearTarjeta(String titulo) {
        JPanel tarjeta = new JPanel(new BorderLayout(0, 6));
        tarjeta.setBackground(SUPERFICIE);
        Border bordeExterior = BorderFactory.createLineBorder(BORDE_SUAVE, 1);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                bordeExterior, new EmptyBorder(10, 12, 10, 12)));

        if (titulo != null && !titulo.isBlank()) {
            JLabel lbl = new JLabel(titulo);
            lbl.setFont(FUENTE_SUBTITULO);
            lbl.setForeground(NAVY_OSCURO);
            lbl.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(230, 236, 245)),
                    new EmptyBorder(0, 0, 6, 0)));
            tarjeta.add(lbl, BorderLayout.NORTH);
        }
        return tarjeta;
    }

    public static void estilizarTabla(JTable tabla) {
        tabla.setRowHeight(28);
        tabla.setFont(FUENTE_NORMAL);
        tabla.setForeground(TEXTO_PRINCIPAL);
        tabla.setBackground(SUPERFICIE);
        tabla.setGridColor(new Color(230, 236, 244));
        tabla.setShowHorizontalLines(true);
        tabla.setShowVerticalLines(false);
        tabla.setIntercellSpacing(new Dimension(8, 1));
        tabla.setSelectionBackground(INFO_FONDO);
        tabla.setSelectionForeground(NAVY_OSCURO);
        tabla.setFillsViewportHeight(true);

        JTableHeader header = tabla.getTableHeader();
        header.setReorderingAllowed(false);
        header.setFont(FUENTE_NEGRITA);
        header.setBackground(NAVY_OSCURO);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(0, 32));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                        t, value, isSelected, hasFocus, row, column);
                lbl.setBackground(NAVY_OSCURO);
                lbl.setForeground(Color.WHITE);
                lbl.setFont(FUENTE_NEGRITA);
                lbl.setHorizontalAlignment(SwingConstants.LEFT);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 2, 1, new Color(46, 68, 108)),
                        new EmptyBorder(4, 10, 4, 10)));
                return lbl;
            }
        });
    }

    public static JScrollPane envolverTabla(JTable tabla) {
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(BORDE_SUAVE, 1));
        scroll.getViewport().setBackground(SUPERFICIE);
        return scroll;
    }

    private static final class BotonEstilizado extends JButton {
        private final Color base;
        private boolean hover;

        BotonEstilizado(String texto, Color fondo, Color textoColor) {
            super(texto);
            this.base = fondo;
            setForeground(textoColor);
            setFont(FUENTE_NEGRITA);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(7, 14, 7, 14));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color fill;
            if (!isEnabled()) {
                fill = new Color(108, 120, 140, 130);
            } else if (getModel().isPressed()) {
                fill = base.darker();
            } else if (hover) {
                fill = aclarar(base, 18);
            } else {
                fill = base;
            }

            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);

            if (isEnabled()) {
                g2.setColor(new Color(255, 255, 255, 45));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            }

            g2.dispose();
            super.paintComponent(g);
        }

        private static Color aclarar(Color c, int delta) {
            return new Color(
                    Math.min(255, c.getRed() + delta),
                    Math.min(255, c.getGreen() + delta),
                    Math.min(255, c.getBlue() + delta),
                    c.getAlpha());
        }
    }
}

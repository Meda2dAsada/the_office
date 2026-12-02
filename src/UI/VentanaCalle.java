package UI;

import agentes.ClienteCalle;
import base.Client;
import simulacion.distribucion.EnlaceCalle;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

public class VentanaCalle extends JFrame {
    private static final int ANCHO = 1000;
    private static final int ALTO = 650;

    private final Map<String, Point> posicionAnterior = new HashMap<>();
    private final Map<String, Long> ultimoMovimientoMs = new HashMap<>();
    private long tickAnimacion;

    private double ultimaEscala = 1.0;
    private double ultimoOffsetX;
    private double ultimoOffsetY;
    private ClienteCalle clienteHover;
    private VentanaBPMN estadosCalle;

    public VentanaCalle(EnlaceCalle enlace) {
        super("The Office WTC — Calle / Lobby (Llegada de Clientes)");
        TemaOficina.aplicarLookAndFeel();
        TemaOficina.aplicarIconoVentana(this);

        getContentPane().setBackground(TemaOficina.FONDO_APP);
        setLayout(new BorderLayout());

        JLabel pildoraConexion = TemaOficina.crearPildora(
                "Conectando...", TemaOficina.ALERTA, Color.WHITE);
        JLabel pildoraTraslados = TemaOficina.crearPildora(
                "Traslados: 0 / 0", TemaOficina.DUNDER_AZUL_CLARO, Color.WHITE);

        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        derecha.setOpaque(false);

        JButton verEstados =
                TemaOficina.crearBotonSecundario("Ver estados BPMN");

        verEstados.addActionListener(e -> {
            if (estadosCalle == null) {
                estadosCalle = new VentanaBPMN();
                estadosCalle.setTitle(
                        "Tabla del inciso f) - Clientes en la calle"
                );
            }

            estadosCalle.actualizar(enlace.getClientes());
            estadosCalle.setVisible(true);
            estadosCalle.toFront();
        });

        derecha.add(verEstados);
        derecha.add(pildoraTraslados);
        derecha.add(pildoraConexion);

        add(TemaOficina.crearEncabezadoVentana(
                "THE OFFICE WTC — CALLE / LOBBY",
                "1725 Slough Ave · Scranton Business Park · Traslado distribuido de clientes",
                derecha
        ), BorderLayout.NORTH);

        JPanel escena = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                tickAnimacion++;
                dibujarEscenaCalle((Graphics2D) g, getWidth(), getHeight(), enlace);
            }
        };
        escena.setBackground(new Color(22, 28, 40));
        escena.setDoubleBuffered(true);

        MouseAdapter raton = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                Point mundo = pantallaAMundo(e.getPoint());
                clienteHover = buscarClienteEn(mundo, enlace.getClientes());
                escena.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                clienteHover = null;
                escena.repaint();
            }
        };
        escena.addMouseMotionListener(raton);
        escena.addMouseListener(raton);

        JPanel marcoEscena = new JPanel(new BorderLayout());
        marcoEscena.setBackground(new Color(18, 24, 36));
        marcoEscena.setBorder(new EmptyBorder(6, 6, 6, 6));
        marcoEscena.add(escena, BorderLayout.CENTER);
        add(marcoEscena, BorderLayout.CENTER);

        JPanel barraInferior = new JPanel(new BorderLayout(12, 0));
        barraInferior.setBackground(TemaOficina.SUPERFICIE);
        barraInferior.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, TemaOficina.BORDE_SUAVE),
                new EmptyBorder(8, 14, 8, 14)
        ));

        JLabel estado = new JLabel("Esperando a la oficina...");
        estado.setFont(TemaOficina.FUENTE_NEGRITA);
        estado.setForeground(TemaOficina.NAVY_OSCURO);
        barraInferior.add(estado, BorderLayout.CENTER);

        JProgressBar progreso = new JProgressBar(0, 100);
        progreso.setStringPainted(true);
        progreso.setPreferredSize(new Dimension(230, 22));
        progreso.setFont(TemaOficina.FUENTE_BADGE);
        progreso.setForeground(TemaOficina.EXITO);
        progreso.setString("0 / 0 trasladados");
        barraInferior.add(progreso, BorderLayout.EAST);

        add(barraInferior, BorderLayout.SOUTH);

        javax.swing.Timer reloj = new javax.swing.Timer(30, e -> {
            Client conexion = enlace.getConexion();
            List<ClienteCalle> lista = enlace.getClientes();
            int total = lista.size();
            long trasladados = lista.stream()
                    .filter(ClienteCalle::isTrasladado)
                    .count();

            pildoraConexion.setText("● " + conexion.getEstadoConexion());
            pildoraConexion.setBackground(conexion.isConnected() ? TemaOficina.EXITO : TemaOficina.ALERTA);
            pildoraTraslados.setText("Traslados: " + trasladados + " / " + total);

            progreso.setMaximum(Math.max(1, total));
            progreso.setValue((int) trasladados);
            progreso.setString(trasladados + " / " + total + " confirmados");

            estado.setText(enlace.getMensaje()
                    + "  |  Traslados confirmados: " + trasladados + " / " + total);

            escena.repaint();
        });

        javax.swing.Timer relojEstados = new javax.swing.Timer(200, e -> {
            if (estadosCalle != null && estadosCalle.isVisible()) {
                estadosCalle.actualizar(enlace.getClientes());
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                reloj.stop();
                relojEstados.stop();

                if (estadosCalle != null) {
                    estadosCalle.dispose();
                }

                enlace.apagar();
            }
        });

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1120, 740);
        setMinimumSize(new Dimension(920, 600));
        setLocationRelativeTo(null);
        setVisible(true);

        enlace.getConexion().setReady(true);
        reloj.start();
        relojEstados.start();
    }

    private Point pantallaAMundo(Point p) {
        if (ultimaEscala <= 0) return new Point(-1, -1);
        return new Point(
                (int) Math.round((p.x - ultimoOffsetX) / ultimaEscala),
                (int) Math.round((p.y - ultimoOffsetY) / ultimaEscala)
        );
    }

    private ClienteCalle buscarClienteEn(Point mundo, List<ClienteCalle> clientes) {
        ClienteCalle mejor = null;
        double mejorDist = 24.0;
        for (ClienteCalle c : clientes) {
            if (!c.isVisible()) continue;
            double d = c.getPosicion().distance(mundo.x, mundo.y + 4);
            if (d <= mejorDist) {
                mejorDist = d;
                mejor = c;
            }
        }
        return mejor;
    }

    private void dibujarEscenaCalle(Graphics2D gOriginal, int w, int h, EnlaceCalle enlace) {
        Graphics2D g2 = (Graphics2D) gOriginal.create();
        try {
            double escala = Math.min(w / (double) ANCHO, h / (double) ALTO);
            double ox = (w - ANCHO * escala) / 2.0;
            double oy = (h - ALTO * escala) / 2.0;
            ultimaEscala = escala;
            ultimoOffsetX = ox;
            ultimoOffsetY = oy;

            g2.setColor(new Color(18, 24, 36));
            g2.fillRect(0, 0, w, h);

            g2.translate(ox, oy);
            g2.scale(escala, escala);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

            BufferedImage fondo = RepositorioSprites.obtener("street_bg.png");
            if (fondo != null) {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        escala < 0.99
                                ? RenderingHints.VALUE_INTERPOLATION_BILINEAR
                                : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g2.drawImage(fondo, 0, 0, ANCHO, ALTO, null);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            } else {
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, ANCHO, ALTO);
            }

            boolean globalActiva = enlace.getConexion().isGlobalActive();
            if (globalActiva) {
                float pulso = (float) (0.45 + 0.35 * Math.sin(tickAnimacion * 0.16));
                g2.setColor(new Color(34, 197, 94, (int) (pulso * 70)));
                g2.fillRoundRect(818, 242, 160, 150, 12, 12);
            }
            BufferedImage puerta = RepositorioSprites.obtener(
                    globalActiva ? "branch_door_active.png" : "branch_door_idle.png");
            if (puerta != null) {
                g2.drawImage(puerta, 898 - puerta.getWidth() / 2, 312 - puerta.getHeight() / 2, null);
            }

            String estadoPuerta = globalActiva ? "OFICINA ABIERTA" : "ESPERANDO SEDE";
            Color colorPuerta = globalActiva ? TemaOficina.EXITO : TemaOficina.ALERTA;
            dibujarPildora(g2, estadoPuerta, 900, 386, colorPuerta);

            long ahora = System.currentTimeMillis();
            int paso = (int) ((tickAnimacion / 5) % 2);
            List<ClienteCalle> visibles = new ArrayList<>();
            for (ClienteCalle c : enlace.getClientes()) {
                if (c.isVisible()) visibles.add(c);
            }
            visibles.sort(Comparator.comparingInt(c -> c.getPosicion().y));

            for (ClienteCalle cliente : visibles) {
                Point p = cliente.getPosicion();
                Point prev = posicionAnterior.put(cliente.getName(), p);
                if (prev != null && (prev.x != p.x || prev.y != p.y)) {
                    ultimoMovimientoMs.put(cliente.getName(), ahora);
                }
                boolean moviendose = (ahora - ultimoMovimientoMs.getOrDefault(cliente.getName(), 0L)) < 160;

                g2.setColor(new Color(15, 20, 32, 80));
                g2.fillOval(p.x - 13, p.y + 4, 26, 10);

                if (cliente == clienteHover) {
                    g2.setColor(new Color(255, 232, 110, 220));
                    g2.setStroke(new BasicStroke(2.5f));
                    g2.drawOval(p.x - 18, p.y - 4, 36, 22);
                    g2.setStroke(new BasicStroke(1f));
                }

                BufferedImage sprite = RepositorioSprites.spriteParaAgente(cliente, moviendose, paso);
                if (sprite != null) {
                    g2.drawImage(sprite, p.x - 17, p.y - 30, 34, 42, null);
                } else {
                    g2.setColor(TemaOficina.COLOR_CLIENTE);
                    g2.fillOval(p.x - 12, p.y - 12, 24, 24);
                }

                int num = RepositorioSprites.extraerNumero(cliente.getName());
                String tag = "C-" + num;
                g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
                int tw = g2.getFontMetrics().stringWidth(tag);
                int pw = tw + 8;
                g2.setColor(new Color(18, 26, 42, 205));
                g2.fillRoundRect(p.x - pw / 2, p.y + 11, pw, 13, 6, 6);
                g2.setColor(Color.WHITE);
                g2.drawString(tag, p.x - pw / 2 + 4, p.y + 21);
            }

            if (enlace.getClientes().isEmpty()) {
                int bw = 420;
                int bh = 68;
                int bx = (714 - bw) / 2;
                int by = 210;
                g2.setColor(new Color(18, 30, 54, 226));
                g2.fillRoundRect(bx, by, bw, bh, 14, 14);
                g2.setColor(new Color(245, 192, 66));
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(bx, by, bw, bh, 14, 14);
                g2.setStroke(new BasicStroke(1f));

                g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
                g2.setColor(Color.WHITE);
                String t1 = "Sede Calle lista para recibir jornada";
                g2.drawString(t1, bx + (bw - g2.getFontMetrics().stringWidth(t1)) / 2, by + 28);

                g2.setFont(TemaOficina.FUENTE_PEQUENA);
                g2.setColor(new Color(196, 216, 244));
                String t2 = enlace.getMensaje();
                g2.drawString(t2, bx + (bw - g2.getFontMetrics().stringWidth(t2)) / 2, by + 50);
            }

            if (clienteHover != null && clienteHover.isVisible()) {
                dibujarInspector(g2, clienteHover);
            }

        } finally {
            g2.dispose();
        }
    }

    private void dibujarPildora(Graphics2D g2, String texto, int cx, int cy, Color acento) {
        g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
        int w = g2.getFontMetrics().stringWidth(texto) + 16;
        int h = 18;
        int x = cx - w / 2;
        int y = cy - h / 2;
        g2.setColor(new Color(18, 25, 40, 225));
        g2.fillRoundRect(x, y, w, h, 9, 9);
        g2.setColor(acento);
        g2.drawRoundRect(x, y, w, h, 9, 9);
        g2.setColor(Color.WHITE);
        g2.drawString(texto, x + 8, y + h - 5);
    }

    private void dibujarInspector(Graphics2D g2, ClienteCalle cliente) {
        Point p = cliente.getPosicion();
        String l1 = cliente.getName() + " (Calle -> Oficina)";
        String l2 = "Hilo Java: " + cliente.getState();
        String l3 = "Estado: " + cliente.getEstadoBpmn();

        g2.setFont(TemaOficina.FUENTE_BADGE);
        int w = g2.getFontMetrics().stringWidth(l1);
        g2.setFont(TemaOficina.FUENTE_PEQUENA);
        w = Math.max(w, g2.getFontMetrics().stringWidth(l2));
        w = Math.max(w, g2.getFontMetrics().stringWidth(l3));
        w = Math.min(360, w + 24);
        int h = 60;

        int cx = Math.min(ANCHO - w - 12, Math.max(12, p.x + 20));
        int cy = Math.max(12, p.y - h - 10);

        g2.setColor(new Color(16, 25, 44, 238));
        g2.fillRoundRect(cx, cy, w, h, 10, 10);
        g2.setColor(TemaOficina.COLOR_CLIENTE);
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(cx, cy, w, h, 10, 10);
        g2.setStroke(new BasicStroke(1f));

        g2.setFont(TemaOficina.FUENTE_BADGE);
        g2.setColor(Color.WHITE);
        g2.drawString(l1, cx + 10, cy + 18);

        g2.setFont(TemaOficina.FUENTE_PEQUENA);
        g2.setColor(new Color(172, 210, 255));
        g2.drawString(l2, cx + 10, cy + 35);

        g2.setColor(new Color(235, 240, 248));
        g2.drawString(l3, cx + 10, cy + 51);
    }
}

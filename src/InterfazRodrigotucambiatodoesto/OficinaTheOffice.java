package InterfazRodrigotucambiatodoesto;

import agentes.AgenteOficina;
import agentes.ClienteOficina;
import simulacion.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

/**
 * Escenario grafico 2D pixel-art de la oficina "The Office WTC / Dunder Mifflin".
 * Respeta exactamente las coordenadas de todos los agentes (1000 x 650) e integra
 * sprites animados, mobiliario dinamico, indicadores de buferes B1-B7 e inspector al pasar el cursor.
 */
public class OficinaTheOffice extends JPanel {
    private static final int ANCHO = 1000;
    private static final int ALTO = 650;

    private volatile Simulacion simulacion;
    private List<AgenteOficina> agentes = Collections.emptyList();
    private boolean mostrarCuadricula;
    private boolean mostrarEtiquetas = true;

    // Estado de animacion y seguimiento de movimiento por agente
    private final Map<String, Point> posicionAnterior = new HashMap<>();
    private final Map<String, Long> ultimoMovimientoMs = new HashMap<>();
    private long tickAnimacion;

    // Interaccion con mouse (hover + doble clic en clientes)
    private Point cursorMundo;
    private AgenteOficina agenteHover;
    private double ultimaEscala = 1.0;
    private double ultimoOffsetX;
    private double ultimoOffsetY;

    public OficinaTheOffice() {
        setPreferredSize(new Dimension(ANCHO, ALTO));
        setBackground(new Color(26, 33, 48));
        setDoubleBuffered(true);

        MouseAdapter raton = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                cursorMundo = pantallaAMundo(e.getPoint());
                agenteHover = buscarAgenteEn(cursorMundo);
                setCursor(agenteHover instanceof ClienteOficina
                        ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                        : Cursor.getDefaultCursor());
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                cursorMundo = null;
                agenteHover = null;
                setCursor(Cursor.getDefaultCursor());
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    AgenteOficina seleccionado = buscarAgenteEn(pantallaAMundo(e.getPoint()));
                    if (seleccionado instanceof ClienteOficina cliente) {
                        VentanaBPMN.mostrarDialogoResultado(OficinaTheOffice.this, cliente);
                    }
                }
            }
        };
        addMouseListener(raton);
        addMouseMotionListener(raton);
    }

    public static OficinaTheOffice crearPanel() {
        return new OficinaTheOffice();
    }

    public void setSimulacion(Simulacion simulacion) {
        this.simulacion = simulacion;
        this.agentes = simulacion == null ? Collections.emptyList() : simulacion.getAgentes();
        this.posicionAnterior.clear();
        this.ultimoMovimientoMs.clear();
        this.agenteHover = null;
        repaint();
    }

    public void setMostrarCuadricula(boolean visible) {
        mostrarCuadricula = visible;
        repaint();
    }

    public void setMostrarEtiquetas(boolean visible) {
        mostrarEtiquetas = visible;
        repaint();
    }

    private Point pantallaAMundo(Point p) {
        if (ultimaEscala <= 0) return new Point(-1, -1);
        int mx = (int) Math.round((p.x - ultimoOffsetX) / ultimaEscala);
        int my = (int) Math.round((p.y - ultimoOffsetY) / ultimaEscala);
        return new Point(mx, my);
    }

    private AgenteOficina buscarAgenteEn(Point mundo) {
        if (mundo == null) return null;
        AgenteOficina mejor = null;
        double mejorDist = 24.0;
        for (AgenteOficina agente : agentes) {
            if (!agente.isVisible()) continue;
            Point pos = agente.getPosicion();
            double d = pos.distance(mundo.x, mundo.y + 4);
            if (d <= mejorDist) {
                mejorDist = d;
                mejor = agente;
            }
        }
        return mejor;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        tickAnimacion++;

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            double escala = Math.min(getWidth() / (double) ANCHO, getHeight() / (double) ALTO);
            double offsetX = (getWidth() - ANCHO * escala) / 2.0;
            double offsetY = (getHeight() - ALTO * escala) / 2.0;
            ultimaEscala = escala;
            ultimoOffsetX = offsetX;
            ultimoOffsetY = offsetY;

            // Marco sutil alrededor del plano
            g2.setColor(new Color(18, 24, 36));
            g2.fillRect(0, 0, getWidth(), getHeight());

            g2.translate(offsetX, offsetY);
            g2.scale(escala, escala);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // 1. Fondo pixel-art arquitectonico 1000 x 650
            dibujarFondo(g2);

            // 2. Cuadricula tecnica opcional
            if (mostrarCuadricula) {
                dibujarCuadricula(g2);
            }

            // 3. Mobiliario, estaciones y bandejas B1-B7 dinamicas
            dibujarMobiliarioYEstaciones(g2);

            // 4. Agentes animados ordenados por coordenada Y (profundidad 2.5D)
            dibujarAgentes(g2);

            // 5. Insignias en vivo de capacidad de recursos (B1..B7) encima del mobiliario
            dibujarBadgesRecursos(g2);

            // 6. Tarjeta inspectora del agente bajo el cursor
            if (agenteHover != null && agenteHover.isVisible()) {
                dibujarInspectorAgente(g2, agenteHover);
            }

            // 7. Aviso elegante antes de iniciar simulacion
            if (simulacion == null) {
                dibujarBannerInicial(g2);
            }

        } finally {
            g2.dispose();
        }
    }

    private void dibujarFondo(Graphics2D g2) {
        BufferedImage fondo = RepositorioSprites.obtener("office_floorplan.png");
        if (fondo != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    ultimaEscala < 0.99
                            ? RenderingHints.VALUE_INTERPOLATION_BILINEAR
                            : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2.drawImage(fondo, 0, 0, ANCHO, ALTO, null);
        } else {
            g2.setColor(TemaOficina.FONDO_PAPEL);
            g2.fillRect(0, 0, ANCHO, ALTO);
        }
    }

    private void dibujarCuadricula(Graphics2D g2) {
        Stroke original = g2.getStroke();
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{4f, 4f}, 0));
        g2.setColor(new Color(40, 110, 210, 75));
        g2.setFont(new Font("Consolas", Font.BOLD, 10));

        for (int x = 0; x <= ANCHO; x += 100) {
            g2.drawLine(x, 0, x, ALTO);
            if (x > 0 && x < ANCHO) {
                g2.drawString(String.valueOf(x), x + 3, 48);
            }
        }
        for (int y = 0; y <= ALTO; y += 100) {
            g2.drawLine(0, y, ANCHO, y);
            if (y > 0 && y < ALTO) {
                g2.drawString(String.valueOf(y), 22, y - 3);
            }
        }
        g2.setStroke(original);
    }

    private void dibujarMobiliarioYEstaciones(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        Simulacion s = this.simulacion;
        Parametros p = s != null ? s.getParametros() : null;
        int numRec = p != null ? p.getRecepcionistas() : 2;
        int numVen = p != null ? p.getVendedores() : 2;
        int numAdm = p != null ? p.getAdministradores() : 1;

        boolean impresoraOcupada = s != null && s.getImpresora().getDatos()[0] > 0;
        int b4Ocup = s != null ? s.getBandeja().getOcupados() : 0;
        int b4Cap = p != null ? p.getCapacidad(3) : Parametros.MAXIMOS[3];
        int b5Ocup = s != null ? s.getRevision().getOcupados() : 0;
        int b5Cap = p != null ? p.getCapacidad(4) : Parametros.MAXIMOS[4];
        int b6Ocup = s != null ? s.getResultados().getOcupados() : 0;
        int b6Cap = p != null ? p.getCapacidad(5) : Parametros.MAXIMOS[5];

        // --- B2 Impresora (usuario se para en 550,60; impresora a su izquierda en 504,64) ---
        if (impresoraOcupada) {
            float pulso = (float) (0.45 + 0.35 * Math.sin(tickAnimacion * 0.25));
            g2.setColor(new Color(56, 189, 248, (int) (pulso * 110)));
            g2.fillOval(468, 38, 72, 54);
        }
        dibujarSpriteCentrado(g2, impresoraOcupada ? "printer_busy.png" : "printer_idle.png", 504, 66);

        // --- Contabilidad / Administradores (se paran en x=350, y=130 + (n-1)*28) ---
        dibujarSprite(g2, "file_cabinet.png", 198, 66);
        dibujarSprite(g2, "file_cabinet.png", 198, 104);
        dibujarSprite(g2, "water_cooler.png", 204, 150);
        int escritoriosAdmin = Math.max(1, Math.min(3, (numAdm + 1) / 2));
        for (int i = 0; i < escritoriosAdmin; i++) {
            dibujarSpriteCentrado(g2, "desk_admin.png", 284, 134 + i * 62);
        }

        // --- Ventas / Vendedores (se paran en x=580, y=130 + (n-1)*30) ---
        int escritoriosVen = Math.max(1, Math.min(2, (numVen + 1) / 2));
        for (int i = 0; i < escritoriosVen; i++) {
            dibujarSpriteCentrado(g2, "desk_seller.png", 522, 144 + i * 62);
        }

        // --- Oficina de Michael Scott / Supervisor (se para en 900, 150+) ---
        dibujarSprite(g2, "desk_supervisor_v.png", 924, 128);
        dibujarSprite(g2, "plant.png", 944, 280);

        // --- B3 Fila de espera (clientes en 450, 200 / 250 / 300) ---
        dibujarZonaFilaB3(g2, p != null ? p.getCapacidad(2) : 3);

        // --- B1 Recepcion (cliente en 730, recepcionista en 780 -> mostrador en 755) ---
        if (numRec <= 2) {
            dibujarSpriteCentrado(g2, "desk_reception.png", 755, 250);
        } else {
            int altoEscritorio = Math.min(200, 54 + numRec * 28);
            BufferedImage deskRec = RepositorioSprites.obtener("desk_reception.png");
            if (deskRec != null) {
                g2.drawImage(deskRec, 735, 250 - altoEscritorio / 2, 40, altoEscritorio, null);
            }
        }

        // --- Bandejas remotas en el servidor: B4, B5, B6 ---
        dibujarBandejaEstacion(g2, "B4", 678, 152, b4Ocup, b4Cap, TemaOficina.COLOR_RECEPCIONISTA);
        dibujarBandejaEstacion(g2, "B5", 785, 148, b5Ocup, b5Cap, TemaOficina.COLOR_VENDEDOR);
        dibujarBandejaEstacion(g2, "B6", 425, 114, b6Ocup, b6Cap, TemaOficina.COLOR_SUPERVISOR);

        // --- B7 Zona de descanso (agentes se sientan en 150/200/250, y=400) ---
        dibujarSprite(g2, "rest_lounge.png", 130, 326);
        dibujarSprite(g2, "coffee_table.png", 54, 366);
        dibujarSprite(g2, "plant.png", 26, 386);
        int capB7 = p != null ? p.getCapacidad(6) : 3;
        for (int i = 0; i < 3; i++) {
            int sx = 150 + i * 50;
            boolean habilitado = i < capB7;
            g2.setColor(habilitado ? new Color(138, 68, 186, 48) : new Color(110, 118, 130, 38));
            g2.fillOval(sx - 16, 392, 32, 20);
            g2.setColor(habilitado ? new Color(138, 68, 186, 150) : new Color(120, 128, 140, 110));
            g2.drawOval(sx - 16, 392, 32, 20);
        }

        // --- Decoracion adicional The Office (sin obstruir trayectorias) ---
        dibujarSprite(g2, "plant.png", 24, 50);
        dibujarSprite(g2, "plant.png", 800, 396);
        dibujarSprite(g2, "plant.png", 944, 500);
        dibujarSprite(g2, "wait_chairs.png", 570, 392);
    }

    private void dibujarZonaFilaB3(Graphics2D g2, int capacidadB3) {
        // Alfombra vertical de fila en x=420..480, y=184..324
        g2.setColor(new Color(62, 82, 118, 180));
        g2.fillRoundRect(422, 186, 56, 136, 10, 10);
        g2.setColor(new Color(185, 58, 68));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(422, 186, 56, 136, 10, 10);
        g2.setStroke(new BasicStroke(1f));

        // Postes dorados en las esquinas
        g2.setColor(new Color(236, 194, 72));
        for (int px : new int[]{420, 476}) {
            for (int py : new int[]{184, 252, 320}) {
                g2.fillOval(px - 3, py - 3, 7, 7);
            }
        }

        // 3 marcas de turno alineadas con (450, 200), (450, 250), (450, 300)
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        for (int i = 0; i < 3; i++) {
            int cy = 200 + i * 50;
            boolean activo = i < capacidadB3;
            g2.setColor(activo ? new Color(255, 255, 255, 48) : new Color(30, 36, 50, 80));
            g2.fillOval(436, cy - 11, 28, 22);
            g2.setColor(activo ? new Color(246, 224, 140) : new Color(150, 160, 175));
            String n = String.valueOf(i + 1);
            g2.drawString(n, 447, cy + 4);
        }
    }

    private void dibujarBandejaEstacion(Graphics2D g2, String codigo, int cx, int cy,
                                        int ocupados, int capacidad, Color acento) {
        if (ocupados > 0) {
            boolean llena = ocupados >= capacidad;
            Color halo = llena ? new Color(239, 68, 68, 85) : new Color(56, 189, 248, 70);
            g2.setColor(halo);
            g2.fillRoundRect(cx - 28, cy - 23, 56, 46, 12, 12);
        }
        BufferedImage tray = RepositorioSprites.spriteParaBandeja(ocupados, capacidad);
        if (tray != null) {
            g2.drawImage(tray, cx - tray.getWidth() / 2, cy - tray.getHeight() / 2, null);
        }
        dibujarPildoraMundo(g2, codigo + " " + ocupados + "/" + capacidad, cx, cy + 25,
                ocupados >= capacidad ? TemaOficina.PELIGRO : acento);
    }

    private void dibujarBadgesRecursos(Graphics2D g2) {
        Simulacion s = this.simulacion;
        if (s == null) return;
        Parametros p = s.getParametros();

        int[] r = s.getRecepcion().getDatos();
        int[] b2 = s.getImpresora().getDatos();
        int[] b7 = s.getDescanso().getDatos();

        // B1 Recepcion
        int capB1 = p.getCapacidad(0) * p.getRecepcionistas();
        dibujarPildoraMundo(g2, "B1 " + r[0] + "/" + capB1, 755, 306,
                r[0] >= capB1 ? TemaOficina.ALERTA : TemaOficina.COLOR_RECEPCIONISTA);

        // B2 Impresora
        String txtB2 = b2[0] > 0 ? "B2 OCUPADA" + (b2[1] > 0 ? " (+" + b2[1] + ")" : "") : "B2 LIBRE";
        dibujarPildoraMundo(g2, txtB2, 560, 88,
                b2[0] > 0 ? TemaOficina.PELIGRO : TemaOficina.EXITO);

        // B3 Fila
        int capB3 = p.getCapacidad(2);
        String txtB3 = "B3 " + r[1] + "/" + capB3 + (r[2] > 0 ? " (+" + r[2] + ")" : "");
        dibujarPildoraMundo(g2, txtB3, 450, 336,
                r[1] >= capB3 ? TemaOficina.ALERTA : new Color(180, 126, 28));

        // B7 Descanso (esquina inferior izquierda de cocina, sin tapar muebles)
        int capB7 = p.getCapacidad(6);
        String txtB7 = "B7 " + b7[0] + "/" + capB7 + (b7[1] > 0 ? " (+" + b7[1] + ")" : "");
        dibujarPildoraMundo(g2, txtB7, 86, 418,
                b7[0] >= capB7 ? TemaOficina.ALERTA : TemaOficina.COLOR_SUPERVISOR);
    }

    private void dibujarPildoraMundo(Graphics2D g2, String texto, int cx, int cy, Color acento) {
        g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(texto) + 14;
        int h = 16;
        int x = cx - w / 2;
        int y = cy - h / 2;

        g2.setColor(new Color(18, 25, 40, 215));
        g2.fillRoundRect(x, y, w, h, 8, 8);
        g2.setColor(acento);
        g2.drawRoundRect(x, y, w, h, 8, 8);
        g2.setColor(Color.WHITE);
        g2.drawString(texto, x + 7, y + h - 4);
    }

    private void dibujarAgentes(Graphics2D g2) {
        long ahora = System.currentTimeMillis();
        int paso = (int) ((tickAnimacion / 5) % 2);

        List<AgenteOficina> visibles = new ArrayList<>();
        for (AgenteOficina agente : agentes) {
            if (agente.isVisible()) {
                visibles.add(agente);
            }
        }
        visibles.sort(Comparator.comparingInt(a -> a.getPosicion().y));

        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        for (AgenteOficina agente : visibles) {
            Point pos = agente.getPosicion();
            String id = agente.getName();

            Point prev = posicionAnterior.put(id, pos);
            if (prev != null && (prev.x != pos.x || prev.y != pos.y)) {
                ultimoMovimientoMs.put(id, ahora);
            }
            boolean moviendose = (ahora - ultimoMovimientoMs.getOrDefault(id, 0L)) < 160;

            boolean esHover = agente == agenteHover;
            Color rolColor = TemaOficina.colorPorTipo(agente.getTipo());

            // Sombra en el piso
            g2.setColor(new Color(15, 20, 32, 75));
            g2.fillOval(pos.x - 13, pos.y + 4, 26, 10);

            // Aro de seleccion si el cursor esta encima
            if (esHover) {
                g2.setColor(new Color(255, 232, 110, 220));
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawOval(pos.x - 18, pos.y - 4, 36, 22);
                g2.setStroke(new BasicStroke(1f));
            }

            // Sprite pixel-art animado (proporcion limpia 30x36 para filas compactas)
            BufferedImage sprite = RepositorioSprites.spriteParaAgente(agente, moviendose, paso);
            if (sprite != null) {
                int w = 30;
                int h = 36;
                g2.drawImage(sprite, pos.x - w / 2, pos.y - h + 10, w, h, null);
            } else {
                g2.setColor(rolColor);
                g2.fillOval(pos.x - 12, pos.y - 12, 24, 24);
                g2.setColor(rolColor.darker());
                g2.drawOval(pos.x - 12, pos.y - 12, 24, 24);
            }

            // Etiqueta compacta debajo del personaje (o lateral si hay otro agente justo debajo)
            if (mostrarEtiquetas || esHover) {
                String etiqueta = etiquetaCorta(agente);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
                FontMetrics fm = g2.getFontMetrics();
                int tw = fm.stringWidth(etiqueta);
                int pw = tw + 8;
                int ph = 12;
                boolean vecinoAbajo = hayVecinoDebajo(agente, visibles);
                int px = vecinoAbajo ? (pos.x + 15) : (pos.x - pw / 2);
                int py = vecinoAbajo ? (pos.y - 6) : (pos.y + 9);

                g2.setColor(new Color(18, 26, 42, 210));
                g2.fillRoundRect(px, py, pw, ph, 6, 6);
                g2.setColor(rolColor);
                g2.fillRoundRect(px + 1, py + 1, 3, ph - 2, 2, 2);
                g2.setColor(Color.WHITE);
                g2.drawString(etiqueta, px + 6, py + ph - 3);
            }
        }
    }

    private static boolean hayVecinoDebajo(AgenteOficina actual, List<AgenteOficina> visibles) {
        Point p = actual.getPosicion();
        for (AgenteOficina otro : visibles) {
            if (otro == actual) continue;
            Point q = otro.getPosicion();
            if (Math.abs(q.x - p.x) <= 22 && q.y > p.y && (q.y - p.y) <= 42) {
                return true;
            }
        }
        return false;
    }

    private String etiquetaCorta(AgenteOficina agente) {
        int n = RepositorioSprites.extraerNumero(agente.getName());
        return switch (agente.getTipo()) {
            case "Recepcionista" -> "Rec-" + n;
            case "Vendedor" -> "Ven-" + n;
            case "Supervisor" -> "Sup-" + n;
            case "Administrador" -> "Adm-" + n;
            default -> "C-" + n;
        };
    }

    private void dibujarInspectorAgente(Graphics2D g2, AgenteOficina agente) {
        Point pos = agente.getPosicion();
        int numero = RepositorioSprites.extraerNumero(agente.getName());
        String personaje = TemaOficina.personajeTheOffice(agente.getTipo(), numero);
        String linea1 = agente.getName() + "  (" + personaje + ")";
        String linea2 = "Hilo Java: " + agente.getState();
        String linea3 = "BPMN: " + agente.getEstadoBpmn();
        String linea4 = null;

        if (agente instanceof ClienteOficina cliente) {
            Solicitud sol = cliente.getSolicitud();
            AtencionFinal aviso = cliente.getNotificacion();
            String res = aviso == null ? "En proceso"
                    : (aviso.getResultado().isAprobado() ? "APROBADO (doble clic)" : "RECHAZADO (doble clic)");
            linea4 = "Tipo: " + sol.getTipoCliente() + " | Pedido #" + sol.getNumero() + " - " + res;
        }

        g2.setFont(TemaOficina.FUENTE_BADGE);
        FontMetrics fmBold = g2.getFontMetrics();
        g2.setFont(TemaOficina.FUENTE_PEQUENA);
        FontMetrics fmPlain = g2.getFontMetrics();

        int anchoCard = Math.max(fmBold.stringWidth(linea1), fmPlain.stringWidth(linea3));
        anchoCard = Math.max(anchoCard, fmPlain.stringWidth(linea2));
        if (linea4 != null) anchoCard = Math.max(anchoCard, fmPlain.stringWidth(linea4));
        anchoCard = Math.min(390, anchoCard + 24);
        int altoCard = linea4 != null ? 78 : 60;

        int cx = pos.x + 22;
        int cy = pos.y - altoCard - 10;
        if (cx + anchoCard > ANCHO - 14) cx = pos.x - anchoCard - 22;
        if (cx < 14) cx = 14;
        if (cy < 40) cy = pos.y + 28;
        if (cy + altoCard > ALTO - 12) cy = ALTO - altoCard - 12;

        g2.setColor(new Color(16, 25, 44, 238));
        g2.fillRoundRect(cx, cy, anchoCard, altoCard, 10, 10);
        g2.setColor(TemaOficina.colorPorTipo(agente.getTipo()));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(cx, cy, anchoCard, altoCard, 10, 10);
        g2.setStroke(new BasicStroke(1f));

        g2.setFont(TemaOficina.FUENTE_BADGE);
        g2.setColor(Color.WHITE);
        g2.drawString(linea1, cx + 10, cy + 18);

        g2.setFont(TemaOficina.FUENTE_PEQUENA);
        g2.setColor(new Color(172, 210, 255));
        g2.drawString(linea2, cx + 10, cy + 35);

        g2.setColor(new Color(235, 240, 248));
        g2.drawString(truncar(linea3, 52), cx + 10, cy + 51);

        if (linea4 != null) {
            g2.setColor(new Color(250, 212, 106));
            g2.drawString(truncar(linea4, 52), cx + 10, cy + 68);
        }
    }

    private void dibujarBannerInicial(Graphics2D g2) {
        int bw = 490;
        int bh = 74;
        int bx = (ANCHO - bw) / 2;
        int by = 542;

        g2.setColor(new Color(18, 30, 54, 228));
        g2.fillRoundRect(bx, by, bw, bh, 14, 14);
        g2.setColor(new Color(245, 192, 66));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(bx, by, bw, bh, 14, 14);
        g2.setStroke(new BasicStroke(1f));

        g2.setFont(new Font("Segoe UI", Font.BOLD, 15));
        g2.setColor(Color.WHITE);
        String t1 = "Dunder Mifflin Paper Co. — Oficina lista para abrir";
        int w1 = g2.getFontMetrics().stringWidth(t1);
        g2.drawString(t1, bx + (bw - w1) / 2, by + 30);

        g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g2.setColor(new Color(196, 216, 244));
        String t2 = "Pulsa 'Configuracion' para ajustar parametros y luego 'Iniciar'.";
        int w2 = g2.getFontMetrics().stringWidth(t2);
        g2.drawString(t2, bx + (bw - w2) / 2, by + 54);
    }

    private void dibujarSprite(Graphics2D g2, String nombre, int x, int y) {
        BufferedImage img = RepositorioSprites.obtener(nombre);
        if (img != null) {
            g2.drawImage(img, x, y, null);
        }
    }

    private void dibujarSpriteCentrado(Graphics2D g2, String nombre, int cx, int cy) {
        BufferedImage img = RepositorioSprites.obtener(nombre);
        if (img != null) {
            g2.drawImage(img, cx - img.getWidth() / 2, cy - img.getHeight() / 2, null);
        }
    }

    private static String truncar(String s, int max) {
        if (s == null || s.length() <= max) return s == null ? "" : s;
        return s.substring(0, max - 3) + "...";
    }
}

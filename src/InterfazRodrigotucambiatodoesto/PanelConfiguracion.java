package InterfazRodrigotucambiatodoesto;

import simulacion.Parametros;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.text.ParseException;

/**
 * Panel de configuracion estilizado con pestanas para agentes, tiempos,
 * capacidades B1-B7 y seccion dedicada de Creditos academicos.
 */
public class PanelConfiguracion extends JPanel {
    private static final int[] TIEMPOS_DEFECTO = {
            400, 1200, 800, 1500, 1000, 700,
            2000, 1500, 2000, 1500, 1000, 1000
    };

    private static final String[] DESCRIPCION_RECURSOS = {
            "Atencion directa en mostrador de recepcion por cada recepcionista",
            "Impresora compartida para cotizaciones y comprobantes (exclusion mutua)",
            "Fila fisica de espera frente a recepcion antes de pasar a B1",
            "Bandeja remota en servidor de solicitudes registradas (Recepcion -> Ventas)",
            "Bandeja remota en servidor de cotizaciones para revision (Ventas -> Supervisor)",
            "Bandeja remota en servidor de decisiones y avisos (Supervisor -> Admin)",
            "Sala de descanso / cocina compartida para empleados (cupo limitado)"
    };

    private final JTabbedPane pestanas = new JTabbedPane();

    private final JSpinner clientes = numero(8, 1, 100);
    private final JSpinner recepcionistas = numero(2, 1, 10);
    private final JSpinner vendedores = numero(2, 1, 10);
    private final JSpinner supervisores = numero(1, 1, 10);
    private final JSpinner administradores = numero(1, 1, 10);
    private final JSpinner limite = numero(50, 1, 10000);

    private final JSpinner[] tiempos = new JSpinner[Parametros.TIEMPOS.length];
    private final JSpinner[] capacidades = new JSpinner[Parametros.MAXIMOS.length];

    public PanelConfiguracion() {
        TemaOficina.aplicarLookAndFeel();
        setLayout(new BorderLayout(0, 8));
        setBackground(TemaOficina.FONDO_APP);
        setPreferredSize(new Dimension(860, 585));

        // Inicializar spinners de tiempos y capacidades
        for (int i = 0; i < tiempos.length; i++) {
            tiempos[i] = numero(TIEMPOS_DEFECTO[i], 0, 30000);
        }
        for (int i = 0; i < capacidades.length; i++) {
            capacidades[i] = numero(Parametros.MAXIMOS[i], 1, Parametros.MAXIMOS[i]);
        }

        // Encabezado superior del dialogo
        JPanel encabezado = TemaOficina.crearEncabezadoVentana(
                "Configuracion de la Simulacion",
                "Parametros para el siguiente inicio  |  B1 a B7 activos  |  5 tipos de agentes  |  m <= n",
                null
        );
        add(encabezado, BorderLayout.NORTH);

        // Pestanas organizadas
        pestanas.setFont(TemaOficina.FUENTE_NEGRITA);
        pestanas.setBackground(TemaOficina.FONDO_APP);
        pestanas.addTab("Agentes y Reglas", crearPestanaAgentes());
        pestanas.addTab("Tiempos (ms)", crearPestanaTiempos());
        pestanas.addTab("Capacidades (B1-B7)", crearPestanaCapacidades());
        pestanas.addTab("Creditos", crearPestanaCreditos());

        JPanel centro = new JPanel(new BorderLayout());
        centro.setBackground(TemaOficina.FONDO_APP);
        centro.setBorder(new EmptyBorder(4, 10, 0, 10));
        centro.add(pestanas, BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);

        // Pie de pagina con referencia rapida a creditos y reglas
        add(crearPie(), BorderLayout.SOUTH);
    }

    public void seleccionarPestanaPrincipal() {
        pestanas.setSelectedIndex(0);
    }

    public void seleccionarPestanaCreditos() {
        pestanas.setSelectedIndex(3);
    }

    private JPanel crearPestanaAgentes() {
        JPanel contenedor = new JPanel(new BorderLayout(0, 10));
        contenedor.setBackground(TemaOficina.FONDO_APP);
        contenedor.setBorder(new EmptyBorder(10, 8, 8, 8));

        // Barra de perfiles rapidos (presets)
        JPanel barraPerfiles = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        barraPerfiles.setBackground(TemaOficina.SUPERFICIE);
        barraPerfiles.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TemaOficina.BORDE_SUAVE, 1),
                new EmptyBorder(4, 8, 4, 8)
        ));

        JLabel lblPreset = new JLabel("Perfiles rapidos:");
        lblPreset.setFont(TemaOficina.FUENTE_NEGRITA);
        lblPreset.setForeground(TemaOficina.NAVY_OSCURO);
        barraPerfiles.add(lblPreset);

        JButton btnEstandar = TemaOficina.crearBotonAcento("Estandar (8 clientes)");
        btnEstandar.addActionListener(e -> aplicarPerfil(8, 2, 2, 1, 1, 50, TIEMPOS_DEFECTO));

        JButton btnRapida = TemaOficina.crearBotonPrimario("Demo Rapida");
        btnRapida.addActionListener(e -> aplicarPerfil(6, 2, 2, 1, 1, 50,
                new int[]{200, 450, 350, 450, 350, 250, 650, 500, 600, 500, 350, 350}));

        JButton btnCarga = TemaOficina.crearBotonSecundario("Carga Alta (25 clientes)");
        btnCarga.addActionListener(e -> aplicarPerfil(25, 3, 4, 2, 2, 50,
                new int[]{180, 600, 400, 500, 400, 300, 900, 700, 800, 700, 450, 450}));

        barraPerfiles.add(btnEstandar);
        barraPerfiles.add(btnRapida);
        barraPerfiles.add(btnCarga);
        contenedor.add(barraPerfiles, BorderLayout.NORTH);

        // Cuadricula de tarjetas de agentes
        JPanel grid = new JPanel(new GridLayout(3, 2, 10, 10));
        grid.setBackground(TemaOficina.FONDO_APP);

        grid.add(crearTarjetaAgente("Clientes", "Escuela, Papeleria y Particular",
                "1 a 100 agentes", "client_a_idle.png", TemaOficina.COLOR_CLIENTE, clientes));
        grid.add(crearTarjetaAgente("Recepcionistas", "Atencion en B1 y registro en B4 (Pam)",
                "1 a 10 agentes", "receptionist_idle.png", TemaOficina.COLOR_RECEPCIONISTA, recepcionistas));
        grid.add(crearTarjetaAgente("Vendedores", "Cotizacion e impresion B2 (Jim & Dwight)",
                "1 a 10 agentes", "seller_idle.png", TemaOficina.COLOR_VENDEDOR, vendedores));
        grid.add(crearTarjetaAgente("Supervisores", "Revision y aprobacion en B5/B6 (Michael)",
                "1 a 10 agentes", "supervisor_idle.png", TemaOficina.COLOR_SUPERVISOR, supervisores));
        grid.add(crearTarjetaAgente("Administradores", "Comprobantes y avisos (Angela)",
                "1 a 10 agentes", "admin_idle.png", TemaOficina.COLOR_ADMINISTRADOR, administradores));
        grid.add(crearTarjetaAgente("Limite por pedido", "Tope de unidades para aprobar pedido",
                "1 a 10000 unidades (no dinero)", "tray_full.png", TemaOficina.DUNDER_AZUL, limite));

        contenedor.add(grid, BorderLayout.CENTER);
        return contenedor;
    }

    private JPanel crearTarjetaAgente(String titulo, String subtitulo, String rango,
                                      String spriteArchivo, Color acento, JSpinner campo) {
        JPanel card = new JPanel(new BorderLayout(10, 0));
        card.setBackground(TemaOficina.SUPERFICIE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 4, 1, 1, acento),
                new EmptyBorder(10, 12, 10, 12)
        ));

        BufferedImage img = RepositorioSprites.obtener(spriteArchivo);
        if (img != null) {
            int w = Math.min(40, img.getWidth());
            int h = (int) Math.round(img.getHeight() * (w / (double) img.getWidth()));
            JLabel icono = new JLabel(new ImageIcon(img.getScaledInstance(w, h, Image.SCALE_FAST)));
            icono.setPreferredSize(new Dimension(44, 48));
            icono.setHorizontalAlignment(SwingConstants.CENTER);
            card.add(icono, BorderLayout.WEST);
        }

        JPanel info = new JPanel(new GridLayout(3, 1, 0, 1));
        info.setOpaque(false);

        JLabel lblTitulo = new JLabel(titulo);
        lblTitulo.setFont(TemaOficina.FUENTE_SUBTITULO);
        lblTitulo.setForeground(TemaOficina.NAVY_OSCURO);
        info.add(lblTitulo);

        JLabel lblSub = new JLabel(subtitulo);
        lblSub.setFont(TemaOficina.FUENTE_PEQUENA);
        lblSub.setForeground(TemaOficina.TEXTO_SECUNDARIO);
        info.add(lblSub);

        JLabel lblRango = new JLabel(rango);
        lblRango.setFont(new Font("Segoe UI", Font.ITALIC, 10));
        lblRango.setForeground(acento.darker());
        info.add(lblRango);

        card.add(info, BorderLayout.CENTER);

        JPanel der = new JPanel(new GridBagLayout());
        der.setOpaque(false);
        campo.setPreferredSize(new Dimension(82, 30));
        der.add(campo);
        card.add(der, BorderLayout.EAST);

        return card;
    }

    private JPanel crearPestanaTiempos() {
        JPanel contenido = new JPanel(new GridLayout(0, 2, 12, 8));
        contenido.setBackground(TemaOficina.FONDO_APP);
        contenido.setBorder(new EmptyBorder(10, 8, 10, 8));

        for (int i = 0; i < tiempos.length; i++) {
            JPanel fila = new JPanel(new BorderLayout(8, 0));
            fila.setBackground(TemaOficina.SUPERFICIE);
            fila.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(TemaOficina.BORDE_SUAVE, 1),
                    new EmptyBorder(8, 10, 8, 10)
            ));

            JPanel izq = new JPanel();
            izq.setOpaque(false);
            izq.setLayout(new BoxLayout(izq, BoxLayout.Y_AXIS));
            JLabel nombre = new JLabel((i + 1) + ". " + Parametros.TIEMPOS[i]);
            nombre.setFont(TemaOficina.FUENTE_NEGRITA);
            nombre.setForeground(TemaOficina.TEXTO_PRINCIPAL);
            izq.add(nombre);

            JLabel rango = new JLabel("Rango permitido: 0 a 30000 ms");
            rango.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            rango.setForeground(TemaOficina.TEXTO_SECUNDARIO);
            izq.add(rango);
            fila.add(izq, BorderLayout.CENTER);

            JPanel der = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
            der.setOpaque(false);
            tiempos[i].setPreferredSize(new Dimension(78, 28));
            der.add(tiempos[i]);
            JLabel ms = new JLabel("ms");
            ms.setFont(TemaOficina.FUENTE_PEQUENA);
            ms.setForeground(TemaOficina.TEXTO_SECUNDARIO);
            der.add(ms);
            fila.add(der, BorderLayout.EAST);

            contenido.add(fila);
        }

        JScrollPane scroll = new JScrollPane(contenido);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(TemaOficina.FONDO_APP);
        wrapper.add(scroll, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel crearPestanaCapacidades() {
        JPanel lista = new JPanel();
        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        lista.setBackground(TemaOficina.FONDO_APP);
        lista.setBorder(new EmptyBorder(10, 8, 10, 8));

        for (int i = 0; i < capacidades.length; i++) {
            JPanel fila = new JPanel(new BorderLayout(10, 0));
            fila.setBackground(TemaOficina.SUPERFICIE);
            fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
            fila.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(TemaOficina.BORDE_SUAVE, 1),
                    new EmptyBorder(8, 12, 8, 12)
            ));

            JLabel badge = TemaOficina.crearPildora("B" + (i + 1), TemaOficina.DUNDER_AZUL, Color.WHITE);
            fila.add(badge, BorderLayout.WEST);

            JPanel centro = new JPanel();
            centro.setOpaque(false);
            centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));

            JLabel nombre = new JLabel(Parametros.RECURSOS[i]);
            nombre.setFont(TemaOficina.FUENTE_NEGRITA);
            nombre.setForeground(TemaOficina.NAVY_OSCURO);
            centro.add(nombre);

            JLabel desc = new JLabel(DESCRIPCION_RECURSOS[i]);
            desc.setFont(TemaOficina.FUENTE_PEQUENA);
            desc.setForeground(TemaOficina.TEXTO_SECUNDARIO);
            centro.add(desc);
            fila.add(centro, BorderLayout.CENTER);

            JPanel der = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            der.setOpaque(false);
            capacidades[i].setPreferredSize(new Dimension(64, 28));
            der.add(capacidades[i]);
            JLabel max = new JLabel("de " + Parametros.MAXIMOS[i] + " (m <= n)");
            max.setFont(TemaOficina.FUENTE_PEQUENA);
            max.setForeground(TemaOficina.TEXTO_SECUNDARIO);
            der.add(max);
            fila.add(der, BorderLayout.EAST);

            lista.add(fila);
            lista.add(Box.createVerticalStrut(6));
        }

        JScrollPane scroll = new JScrollPane(lista);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(TemaOficina.FONDO_APP);
        wrapper.add(scroll, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel crearPestanaCreditos() {
        JPanel fondo = new JPanel(new GridBagLayout());
        fondo.setBackground(TemaOficina.FONDO_APP);
        fondo.setBorder(new EmptyBorder(12, 16, 12, 16));

        JPanel tarjeta = new JPanel(new BorderLayout(0, 14));
        tarjeta.setBackground(TemaOficina.SUPERFICIE);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TemaOficina.DUNDER_AZUL, 2),
                new EmptyBorder(18, 24, 18, 24)
        ));
        tarjeta.setPreferredSize(new Dimension(720, 385));

        // Cabecera de la tarjeta de creditos
        JPanel top = new JPanel(new BorderLayout(14, 0));
        top.setOpaque(false);
        top.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, new Color(224, 232, 244)),
                new EmptyBorder(0, 0, 10, 0)
        ));

        BufferedImage badge = RepositorioSprites.obtener("dunder_badge.png");
        if (badge != null) {
            top.add(new JLabel(new ImageIcon(badge.getScaledInstance(54, 54, Image.SCALE_FAST))), BorderLayout.WEST);
        }

        JPanel titulos = new JPanel(new GridLayout(2, 1, 0, 2));
        titulos.setOpaque(false);

        JLabel lblProy = new JLabel("THE OFFICE WTC — Simulador Paralelo");
        lblProy.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblProy.setForeground(TemaOficina.NAVY_OSCURO);
        titulos.add(lblProy);

        JLabel lblSub = new JLabel("Creditos del Proyecto Academico");
        lblSub.setFont(TemaOficina.FUENTE_SUBTITULO);
        lblSub.setForeground(TemaOficina.DUNDER_AZUL);
        titulos.add(lblSub);
        top.add(titulos, BorderLayout.CENTER);

        // Elenco pixel-art decorativo a la derecha
        JPanel elenco = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 4));
        elenco.setOpaque(false);
        for (String sp : new String[]{"receptionist_idle.png", "seller_idle.png",
                "seller_branch_idle.png", "supervisor_idle.png", "admin_idle.png"}) {
            BufferedImage pImg = RepositorioSprites.obtener(sp);
            if (pImg != null) {
                elenco.add(new JLabel(new ImageIcon(pImg.getScaledInstance(26, 32, Image.SCALE_FAST))));
            }
        }
        top.add(elenco, BorderLayout.EAST);
        tarjeta.add(top, BorderLayout.NORTH);

        // Tabla estructurada con todos los datos academicos solicitados
        JPanel datos = new JPanel(new GridBagLayout());
        datos.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 12);
        gbc.anchor = GridBagConstraints.NORTHWEST;

        agregarFilaCredito(datos, gbc, 0, "Carrera:", "ISGC");
        agregarFilaCredito(datos, gbc, 1, "Materia:", "Fundamentos de Programacion en Paralelo");
        agregarFilaCredito(datos, gbc, 2, "Nombre de los Estudiantes:",
                "<html>Rodrigo Zatarain Aguirre<br>Cesar Ernesto Perez Gomez<br>Iker Jesus Ortiz Rojero</html>");
        agregarFilaCredito(datos, gbc, 3, "Nombre del Profesor:", "Juan Carlos Lopez Pimentel");
        agregarFilaCredito(datos, gbc, 4, "Fecha:", "2/12/2026");

        tarjeta.add(datos, BorderLayout.CENTER);

        // Franja inferior
        JLabel nota = new JLabel("Dunder Mifflin Paper Company, Inc.  ·  Scranton Branch  ·  WTC", SwingConstants.CENTER);
        nota.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        nota.setForeground(TemaOficina.TEXTO_SECUNDARIO);
        nota.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(230, 236, 245)),
                new EmptyBorder(8, 0, 0, 0)
        ));
        tarjeta.add(nota, BorderLayout.SOUTH);

        fondo.add(tarjeta);
        return fondo;
    }

    private void agregarFilaCredito(JPanel panel, GridBagConstraints gbc, int fila,
                                    String etiqueta, String valor) {
        gbc.gridy = fila;
        gbc.gridx = 0;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;

        JLabel lblClave = new JLabel(etiqueta);
        lblClave.setFont(TemaOficina.FUENTE_SUBTITULO);
        lblClave.setForeground(TemaOficina.DUNDER_AZUL);
        lblClave.setPreferredSize(new Dimension(195, 22));
        panel.add(lblClave, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel lblValor = new JLabel(valor);
        lblValor.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblValor.setForeground(TemaOficina.TEXTO_PRINCIPAL);
        panel.add(lblValor, gbc);
    }

    private JPanel crearPie() {
        JPanel pie = new JPanel(new BorderLayout(8, 0));
        pie.setBackground(new Color(232, 238, 248));
        pie.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, TemaOficina.BORDE_SUAVE),
                new EmptyBorder(6, 12, 6, 12)
        ));

        JLabel info = new JLabel("ISGC · Fundamentos de Programacion en Paralelo · Prof. Juan Carlos Lopez Pimentel · 2/12/2026");
        info.setFont(TemaOficina.FUENTE_PEQUENA);
        info.setForeground(TemaOficina.NAVY_OSCURO);
        pie.add(info, BorderLayout.CENTER);

        JButton btnCreditos = TemaOficina.crearBotonAcento("Ver Creditos");
        btnCreditos.setBorder(new EmptyBorder(4, 10, 4, 10));
        btnCreditos.addActionListener(e -> seleccionarPestanaCreditos());
        pie.add(btnCreditos, BorderLayout.EAST);

        return pie;
    }

    private void aplicarPerfil(int c, int r, int v, int s, int a, int lim, int[] t) {
        clientes.setValue(c);
        recepcionistas.setValue(r);
        vendedores.setValue(v);
        supervisores.setValue(s);
        administradores.setValue(a);
        limite.setValue(lim);
        for (int i = 0; i < tiempos.length && i < t.length; i++) {
            tiempos[i].setValue(t[i]);
        }
    }

    private static JSpinner numero(int valor, int minimo, int maximo) {
        JSpinner sp = new JSpinner(new SpinnerNumberModel(valor, minimo, maximo, 1));
        sp.setFont(TemaOficina.FUENTE_NEGRITA);
        return sp;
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

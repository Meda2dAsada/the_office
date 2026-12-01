package InterfazRodrigotucambiatodoesto;

import base.Client;
import simulacion.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;

/**
 * Ventana principal de la sede Oficina ("The Office WTC / Dunder Mifflin").
 * Coordina la barra de control, el plano 2D animado, la configuracion y los tableros en vivo.
 */
public class VentanaSimulador extends JFrame {
    private final PanelConfiguracion configuracion = new PanelConfiguracion();
    private final OficinaTheOffice plano = OficinaTheOffice.crearPanel();

    private final JButton iniciar = TemaOficina.crearBotonPrimario("Iniciar");
    private final JButton detener = TemaOficina.crearBotonPeligro("Detener");
    private final JButton configurar = TemaOficina.crearBotonAcento("Configuracion");
    private final JButton tableros = TemaOficina.crearBotonSecundario("Ver tableros");
    private final JButton creditos = TemaOficina.crearBotonSecundario("Creditos");

    private final JLabel estadoConexion = TemaOficina.crearPildora(
            "Conectando...", TemaOficina.ALERTA, Color.WHITE);
    private final JLabel kpiSolicitudes = TemaOficina.crearPildora(
            "Solicitudes: 0 / 0", TemaOficina.INFO_FONDO, TemaOficina.NAVY_OSCURO);
    private final JLabel kpiAprobadas = TemaOficina.crearPildora(
            "Aprobadas: 0", TemaOficina.EXITO_FONDO, TemaOficina.EXITO.darker());
    private final JLabel kpiRechazadas = TemaOficina.crearPildora(
            "Rechazadas: 0", TemaOficina.PELIGRO_FONDO, TemaOficina.PELIGRO.darker());
    private final JLabel resumen = new JLabel("Primero configura los parametros de la simulacion.");

    private Parametros parametros;
    private Simulacion simulacion;
    private VentanaEstados estados;
    private VentanaRecursos recursos;
    private VentanaBPMN procesos;
    private final EnlaceOficina enlace;

    public VentanaSimulador(EnlaceOficina enlace) {
        super("The Office WTC — Simulador de Oficina");
        TemaOficina.aplicarLookAndFeel();
        TemaOficina.aplicarIconoVentana(this);

        this.enlace = enlace;
        Client conexion = enlace.getConexion();
        getContentPane().setBackground(TemaOficina.FONDO_APP);
        setLayout(new BorderLayout());

        // --- Barra superior con identidad The Office WTC + controles ---
        JPanel controles = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        controles.setOpaque(false);

        JCheckBox cuadricula = crearCheckBarra("Cuadricula", false);
        JCheckBox etiquetas = crearCheckBarra("Etiquetas", true);

        controles.add(iniciar);
        controles.add(detener);
        controles.add(configurar);
        controles.add(tableros);
        controles.add(creditos);
        controles.add(cuadricula);
        controles.add(etiquetas);
        controles.add(estadoConexion);

        JPanel barraSuperior = TemaOficina.crearEncabezadoVentana(
                "THE OFFICE WTC",
                "Dunder Mifflin Paper Co. · Sede Oficina",
                controles
        );
        add(barraSuperior, BorderLayout.NORTH);

        // --- Escenario 2D principal ---
        JPanel contenedorPlano = new JPanel(new BorderLayout());
        contenedorPlano.setBackground(new Color(18, 24, 36));
        contenedorPlano.setBorder(new EmptyBorder(6, 6, 6, 6));
        contenedorPlano.add(plano, BorderLayout.CENTER);
        add(contenedorPlano, BorderLayout.CENTER);

        // --- Barra inferior: leyenda de personajes + KPIs + mensaje de estado ---
        add(crearBarraInferior(), BorderLayout.SOUTH);

        // --- Eventos ---
        configurar.addActionListener(e -> configurarSimulacion(false));
        creditos.addActionListener(e -> mostrarCreditos());
        iniciar.addActionListener(e -> iniciarSimulacion());
        tableros.addActionListener(e -> mostrarTableros());
        cuadricula.addActionListener(e -> plano.setMostrarCuadricula(cuadricula.isSelected()));
        etiquetas.addActionListener(e -> plano.setMostrarEtiquetas(etiquetas.isSelected()));

        detener.addActionListener(e -> {
            if (simulacion != null) {
                simulacion.detener();
            }
            actualizarBotones();
        });

        actualizarIndicadorConexion(conexion);

        Timer reloj = new Timer(200, e -> {
            actualizarBotones();
            actualizarIndicadorConexion(conexion);

            if (simulacion != null) {
                actualizarTableros();

                int registradas = simulacion.getRecepcion().getDatos()[3];
                int totalClientes = simulacion.getParametros().getClientes();
                int[] res = simulacion.getResultados().getResumen();

                kpiSolicitudes.setText("Solicitudes: " + registradas + " / " + totalClientes);
                kpiAprobadas.setText("Aprobadas: " + res[1]);
                kpiRechazadas.setText("Rechazadas: " + res[2]);
                resumen.setText(simulacion.getMensaje());
            }
        });

        Timer animacion = new Timer(30, e -> plano.repaint());

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                reloj.stop();
                animacion.stop();

                enlace.apagar();
                if (estados != null) estados.dispose();
                if (recursos != null) recursos.dispose();
                if (procesos != null) procesos.dispose();
            }
        });

        actualizarBotones();

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1260, 810);
        setMinimumSize(new Dimension(1060, 650));
        setLocationRelativeTo(null);
        setVisible(true);

        reloj.start();
        animacion.start();
    }

    private JCheckBox crearCheckBarra(String texto, boolean seleccionado) {
        JCheckBox cb = new JCheckBox(texto, seleccionado);
        cb.setOpaque(false);
        cb.setForeground(TemaOficina.TEXTO_CLARO);
        cb.setFont(TemaOficina.FUENTE_PEQUENA);
        cb.setFocusPainted(false);
        cb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return cb;
    }

    private JPanel crearBarraInferior() {
        JPanel pie = new JPanel(new BorderLayout(0, 4));
        pie.setBackground(TemaOficina.SUPERFICIE);
        pie.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, TemaOficina.BORDE_SUAVE),
                new EmptyBorder(6, 14, 6, 14)
        ));

        // Fila 1: Leyenda visual con sprites + KPIs en vivo
        JPanel filaSuperior = new JPanel(new BorderLayout(10, 0));
        filaSuperior.setOpaque(false);

        JPanel leyenda = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leyenda.setOpaque(false);
        leyenda.add(itemLeyenda("Recepcion (Pam)", "receptionist_idle.png", TemaOficina.COLOR_RECEPCIONISTA));
        leyenda.add(itemLeyenda("Cliente", "client_a_idle.png", TemaOficina.COLOR_CLIENTE));
        leyenda.add(itemLeyenda("Ventas (Jim/Dwight)", "seller_idle.png", TemaOficina.COLOR_VENDEDOR));
        leyenda.add(itemLeyenda("Supervisor (Michael)", "supervisor_idle.png", TemaOficina.COLOR_SUPERVISOR));
        leyenda.add(itemLeyenda("Admin (Angela)", "admin_idle.png", TemaOficina.COLOR_ADMINISTRADOR));
        filaSuperior.add(leyenda, BorderLayout.CENTER);

        JPanel kpis = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        kpis.setOpaque(false);
        kpis.add(kpiSolicitudes);
        kpis.add(kpiAprobadas);
        kpis.add(kpiRechazadas);
        filaSuperior.add(kpis, BorderLayout.EAST);

        // Fila 2: Mensaje de estado de la simulacion + ayuda de interaccion
        JPanel filaInferior = new JPanel(new BorderLayout(12, 0));
        filaInferior.setOpaque(false);
        filaInferior.setBorder(new EmptyBorder(2, 2, 0, 2));

        resumen.setFont(TemaOficina.FUENTE_NEGRITA);
        resumen.setForeground(TemaOficina.NAVY_OSCURO);
        filaInferior.add(resumen, BorderLayout.CENTER);

        JLabel tip = new JLabel("Hover: inspeccionar agente  ·  Doble clic en cliente: resultado");
        tip.setFont(TemaOficina.FUENTE_PEQUENA);
        tip.setForeground(TemaOficina.TEXTO_SECUNDARIO);
        tip.setBorder(new EmptyBorder(0, 0, 0, 10));
        filaInferior.add(tip, BorderLayout.EAST);

        pie.add(filaSuperior, BorderLayout.NORTH);
        pie.add(filaInferior, BorderLayout.SOUTH);
        return pie;
    }

    private JPanel itemLeyenda(String texto, String sprite, Color color) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        item.setOpaque(false);

        BufferedImage img = RepositorioSprites.obtener(sprite);
        if (img != null) {
            item.add(new JLabel(new ImageIcon(img.getScaledInstance(18, 22, Image.SCALE_FAST))));
        } else {
            JPanel punto = new JPanel();
            punto.setPreferredSize(new Dimension(10, 10));
            punto.setBackground(color);
            item.add(punto);
        }

        JLabel lbl = new JLabel(texto);
        lbl.setFont(TemaOficina.FUENTE_PEQUENA);
        lbl.setForeground(TemaOficina.TEXTO_PRINCIPAL);
        lbl.setBorder(new EmptyBorder(0, 0, 0, 6));
        item.add(lbl);
        return item;
    }

    private void actualizarIndicadorConexion(Client conexion) {
        String txt = conexion.getEstadoConexion();
        estadoConexion.setText("● " + txt);
        if (conexion.isConnected()) {
            estadoConexion.setBackground(TemaOficina.EXITO);
        } else {
            estadoConexion.setBackground(TemaOficina.ALERTA);
        }
    }

    private void mostrarCreditos() {
        if (simulacion == null || !simulacion.isActiva()) {
            configurarSimulacion(true);
            return;
        }
        PanelConfiguracion vistaSoloCreditos = new PanelConfiguracion();
        vistaSoloCreditos.seleccionarPestanaCreditos();
        JOptionPane.showMessageDialog(
                this,
                vistaSoloCreditos,
                "Creditos — The Office WTC",
                JOptionPane.PLAIN_MESSAGE
        );
    }

    private void configurarSimulacion(boolean abrirEnCreditos) {
        if (simulacion != null && simulacion.isActiva()) {
            return;
        }

        if (abrirEnCreditos) {
            configuracion.seleccionarPestanaCreditos();
        } else {
            configuracion.seleccionarPestanaPrincipal();
        }

        while (JOptionPane.showConfirmDialog(
                this,
                configuracion,
                "Configuracion — The Office WTC",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                parametros = configuracion.leer();
                kpiSolicitudes.setText("Solicitudes: 0 / " + parametros.getClientes());
                kpiAprobadas.setText("Aprobadas: 0");
                kpiRechazadas.setText("Rechazadas: 0");
                resumen.setText("Configuracion guardada (" + parametros.getClientes() + " clientes). Pulsa Iniciar.");
                actualizarBotones();
                return;
            } catch (IllegalArgumentException error) {
                JOptionPane.showMessageDialog(this, error.getMessage(), "Parametros invalidos", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private void iniciarSimulacion() {
        if (parametros == null) return;
        if (simulacion != null && simulacion.isActiva()) {
            return;
        }

        simulacion = enlace.crear(parametros);
        plano.setSimulacion(simulacion);

        if (estados == null) {
            estados = new VentanaEstados();
            recursos = new VentanaRecursos();
            procesos = new VentanaBPMN();
        }

        simulacion.iniciar();
        actualizarTableros();
        mostrarTableros();
        actualizarBotones();
    }

    private void actualizarBotones() {
        boolean activa = simulacion != null && simulacion.isActiva();
        iniciar.setEnabled(parametros != null && !activa);
        detener.setEnabled(activa);
        configurar.setEnabled(!activa);
        tableros.setEnabled(estados != null);
    }

    private void actualizarTableros() {
        if (simulacion == null || estados == null) {
            return;
        }
        estados.actualizar(simulacion);
        recursos.actualizar(simulacion);
        procesos.actualizar(simulacion);
    }

    private void mostrarTableros() {
        if (estados == null) return;
        for (JFrame ventana : new JFrame[]{estados, recursos, procesos}) {
            ventana.setVisible(true);
            ventana.setState(JFrame.NORMAL);
            ventana.toFront();
        }
    }
}

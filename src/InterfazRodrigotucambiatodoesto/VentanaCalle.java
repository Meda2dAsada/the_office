package InterfazRodrigotucambiatodoesto;

import agentes.ClienteCalle;
import simulacion.EnlaceCalle;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class VentanaCalle extends JFrame {
    public VentanaCalle(EnlaceCalle enlace) {
        super("Calle / lobby - llegada de clientes");

        JLabel estado = new JLabel("Esperando a la oficina");

        JPanel escena = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);

                Graphics2D dibujo = (Graphics2D) g.create();
                dibujo.scale(getWidth() / 1000.0, getHeight() / 650.0);

                dibujo.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                dibujo.setColor(new Color(230, 235, 240));
                dibujo.fillRect(820, 220, 160, 180);

                dibujo.setColor(Color.DARK_GRAY);
                dibujo.drawString("Entrada a la oficina", 835, 245);

                for (ClienteCalle cliente : enlace.getClientes()) {
                    if (!cliente.isVisible()) continue;

                    Point p = cliente.getPosicion();
                    dibujo.setColor(new Color(40, 110, 230));
                    dibujo.fillOval(p.x - 12, p.y - 12, 24, 24);
                }

                dibujo.dispose();
            }
        };

        escena.setBackground(Color.WHITE);

        add(escena, BorderLayout.CENTER);
        add(estado, BorderLayout.SOUTH);

        Timer reloj = new Timer(30, e -> {
            long trasladados = enlace.getClientes().stream()
                    .filter(ClienteCalle::isTrasladado)
                    .count();

            estado.setText(
                    "  " + enlace.getConexion().getEstadoConexion()
                            + " | " + enlace.getMensaje()
                            + " | Traslados confirmados: " + trasladados
                            + " / " + enlace.getClientes().size()
            );

            escena.repaint();
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                reloj.stop();
                enlace.apagar();
            }
        });

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1050, 650);
        setLocationRelativeTo(null);
        setVisible(true);

        enlace.getConexion().setReady(true);
        reloj.start();
    }
}
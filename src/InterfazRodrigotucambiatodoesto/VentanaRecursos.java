package InterfazRodrigotucambiatodoesto;

import agentes.AgenteOficina;
import simulacion.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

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

    private final JLabel registros = new JLabel();

    public VentanaRecursos() {
        super("Tabla del Inciso d)");

        JPanel centro = new JPanel(new GridLayout(2, 1, 8, 8));
        centro.add(tabla(agentes, "Agentes creados"));
        centro.add(tabla(recursos, "Recursos activos"));

        add(centro, BorderLayout.CENTER);
        add(registros, BorderLayout.SOUTH);

        setSize(1400, 600);
        setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        setLocationByPlatform(true);
    }

    private static DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
    }

    private JPanel tabla(DefaultTableModel modelo, String titulo) {
        JTable tabla = new JTable(modelo);
        tabla.setRowHeight(24);
        tabla.setFillsViewportHeight(true);
        tabla.getTableHeader().setReorderingAllowed(false);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(titulo));
        panel.add(new JScrollPane(tabla));

        return panel;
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

    private void agregar(Parametros p, int indice, int ocupados, String unidad, int clientes, int recepcionistas, int vendedores, int supervisores, int administradores) {
        String nombre = Parametros.RECURSOS[indice];
        int capacidad = p.getCapacidad(indice);
        int maximo = Parametros.MAXIMOS[indice];

        if (indice == 0) {
            capacidad *= p.getRecepcionistas();
            maximo *= p.getRecepcionistas();
            nombre = "B1 Atencion (" + p.getRecepcionistas() + " puestos)";
        }

        recursos.addRow(new Object[]{
                nombre, capacidad + " / " + maximo, ocupados, unidad, clientes, recepcionistas, vendedores, supervisores, administradores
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

        registros.setText(
                "Registradas: " + r[3]
                        + " | Revisadas: " + resumen[0]
                        + " | Aprobadas: " + resumen[1]
                        + " | Rechazadas: " + resumen[2]
                        + " | Atenciones terminadas: "
                        + s.getResultados().getFinalizadas()
                        + " | Clientes en espera de resultado: "
                        + contar(s, "Cliente", "Esperar el resultado en la zona")
                        + " | " + s.getMensaje());
    }
}
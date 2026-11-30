package simulacion;

public class Parametros {
    public static final String[] TIEMPOS = {
            "Llegada de clientes", "Atencion en B1", "Registro de solicitud",
            "Llegada de empleados", "Correccion de datos",
            "Llamadas, entrega y avisos", "Descanso en B7",
            "Calculo de cotizacion", "Impresion en B2",
            "Revision del pedido", "Registro administrativo",
            "Elaboracion del comprobante"
    };

    public static final String[] RECURSOS = {
            "B1 Clientes por puesto", "B2 Impresora", "B3 Fila",
            "B4 Solicitudes", "B5 Revision", "B6 Resultados", "B7 Descanso"
    };

    public static final int[] MAXIMOS = {1, 1, 3, 5, 3, 5, 3};

    private final int clientes, recepcionistas, vendedores;
    private final int supervisores, administradores, limiteUnidades;
    private final int[] tiempos, capacidades;

    public Parametros(int clientes, int recepcionistas, int vendedores,
                      int supervisores, int administradores,
                      int limiteUnidades, int[] tiempos, int[] capacidades) {

        if (clientes < 1 || clientes > 100
                || recepcionistas < 1 || recepcionistas > 10
                || vendedores < 1 || vendedores > 10
                || supervisores < 1 || supervisores > 10
                || administradores < 1 || administradores > 10) {
            throw new IllegalArgumentException("Cantidades de agentes no validas");
        }

        if (limiteUnidades < 1 || limiteUnidades > 10000) {
            throw new IllegalArgumentException("Limite fuera del rango 1 a 10000");
        }

        if (tiempos.length != TIEMPOS.length
                || capacidades.length != MAXIMOS.length) {
            throw new IllegalArgumentException("Faltan parametros");
        }

        for (int tiempo : tiempos) {
            if (tiempo < 0 || tiempo > 30000) {
                throw new IllegalArgumentException("Tiempo no valido");
            }
        }

        for (int i = 0; i < capacidades.length; i++) {
            if (capacidades[i] < 1 || capacidades[i] > MAXIMOS[i]) {
                throw new IllegalArgumentException(
                        "Capacidad no valida: " + RECURSOS[i]);
            }
        }

        this.clientes = clientes;
        this.recepcionistas = recepcionistas;
        this.vendedores = vendedores;
        this.supervisores = supervisores;
        this.administradores = administradores;
        this.limiteUnidades = limiteUnidades;
        this.tiempos = tiempos.clone();
        this.capacidades = capacidades.clone();
    }

    public int getClientes() { return clientes; }
    public int getRecepcionistas() { return recepcionistas; }
    public int getVendedores() { return vendedores; }
    public int getSupervisores() { return supervisores; }
    public int getAdministradores() { return administradores; }
    public int getLimiteUnidades() { return limiteUnidades; }
    public int getTiempo(int posicion) { return tiempos[posicion]; }
    public int getCapacidad(int posicion) { return capacidades[posicion]; }
}
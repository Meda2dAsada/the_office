package simulacion.negocio;

public class ResultadoRevision {
    private final Cotizacion cotizacion;
    private final long unidades;
    private final int limite;
    private final boolean aprobado;
    private final String motivo;

    public ResultadoRevision(Cotizacion cotizacion, int limite) {
        if (limite < 1) {
            throw new IllegalArgumentException("Limite no valido");
        }

        this.cotizacion = cotizacion;
        this.limite = limite;
        unidades = cotizacion.getPedido().getTotalUnidades();
        aprobado = unidades <= limite;

        motivo = aprobado ? "Dentro del limite"
                : "Excede el limite: " + unidades
                + " unidades, maximo " + limite;
    }

    private ResultadoRevision(Cotizacion cotizacion, long unidades,
                              int limite, boolean aprobado, String motivo) {
        if (limite < 1
                || unidades != cotizacion.getPedido().getTotalUnidades()) {
            throw new IllegalArgumentException("Resultado no valido");
        }

        this.cotizacion = cotizacion;
        this.unidades = unidades;
        this.limite = limite;
        this.aprobado = aprobado;
        this.motivo = motivo;
    }

    public Cotizacion getCotizacion() { return cotizacion; }
    public long getUnidades() { return unidades; }
    public boolean isAprobado() { return aprobado; }
    public String getMotivo() { return motivo; }

    public String paraServidor() {
        return cotizacion.paraServidor() + ";" + unidades + ";"
                + aprobado + ";" + limite + ";" + motivo;
    }

    public static ResultadoRevision desdeServidor(String texto) {
        String[] datos = texto.split(";", 8);

        if (datos.length != 8
                || (!datos[5].equals("true") && !datos[5].equals("false"))) {
            throw new IllegalArgumentException("Resultado incompleto");
        }

        Cotizacion cotizacion = Cotizacion.desdeServidor(
                datos[0] + ";" + datos[1] + ";" + datos[2] + ";" + datos[3]);

        return new ResultadoRevision(
                cotizacion,
                Long.parseLong(datos[4]),
                Integer.parseInt(datos[6]),
                Boolean.parseBoolean(datos[5]),
                datos[7]);
    }
}
package simulacion.negocio;

public class Cotizacion {
    private final Pedido pedido;
    private final long totalCentavos;

    public Cotizacion(Pedido pedido) {
        if (!pedido.esValido()) {
            throw new IllegalArgumentException("Pedido no valido");
        }

        this.pedido = pedido;
        long total = 0;

        for (ArticuloPedido articulo : pedido.getArticulos()) {
            total += (long) articulo.getPrecioCentavos() * articulo.getCantidad();
        }

        totalCentavos = total;
    }

    private Cotizacion(Pedido pedido, long totalCentavos) {
        if (totalCentavos < 0) {
            throw new IllegalArgumentException("Importe no valido");
        }

        this.pedido = pedido;
        this.totalCentavos = totalCentavos;
    }

    public Pedido getPedido() { return pedido; }
    public long getTotalCentavos() { return totalCentavos; }

    public String paraServidor() {
        return pedido.paraServidor() + ";" + totalCentavos;
    }

    public static Cotizacion desdeServidor(String texto) {
        String[] datos = texto.split(";", -1);

        if (datos.length != 4) {
            throw new IllegalArgumentException("Cotizacion incompleta");
        }

        Pedido pedido = Pedido.desdeServidor(
                datos[0] + ";" + datos[1] + ";" + datos[2]);

        // Conservar el importe enviado por el vendedor.
        return new Cotizacion(pedido, Long.parseLong(datos[3]));
    }
}
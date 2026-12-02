package simulacion.negocio;

public class ArticuloPedido {
    private final String producto;
    private final int cantidad;

    public ArticuloPedido(String producto, int cantidad) {
        this.producto = producto;
        this.cantidad = cantidad;
    }

    public String getProducto() { return producto; }
    public int getCantidad() { return cantidad; }

    public int getPrecioCentavos() {
        switch (producto) {
            case "Papel": return 5000;
            case "Cuaderno": return 3500;
            case "Lapiz": return 800;
            default: return 0;
        }
    }

    public boolean esValido() {
        return cantidad > 0 && getPrecioCentavos() > 0;
    }

    public ArticuloPedido corregido() {
        return new ArticuloPedido(
                getPrecioCentavos() == 0 ? "Papel" : producto,
                Math.max(1, cantidad));
    }

    public String paraServidor() {
        return producto + "," + cantidad;
    }

    public static ArticuloPedido desdeServidor(String texto) {
        String[] datos = texto.split(",", -1);

        if (datos.length != 2) {
            throw new IllegalArgumentException("Articulo incompleto");
        }

        return new ArticuloPedido(datos[0], Integer.parseInt(datos[1]));
    }
}
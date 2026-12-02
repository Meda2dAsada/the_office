package simulacion.negocio;

import java.util.*;

public class Pedido {
    private final int numero, idCliente;
    private final List<ArticuloPedido> articulos;

    public Pedido(int numero, String producto, int cantidad) {
        this(numero, numero, List.of(new ArticuloPedido(producto, cantidad)));
    }

    public Pedido(int numero, int idCliente, List<ArticuloPedido> articulos) {
        if (numero < 1 || idCliente < 1) {
            throw new IllegalArgumentException("ID no valido");
        }

        this.numero = numero;
        this.idCliente = idCliente;
        this.articulos = List.copyOf(articulos);
    }

    public int getNumero() { return numero; }
    public int getIdCliente() { return idCliente; }
    public List<ArticuloPedido> getArticulos() { return articulos; }

    public long getTotalUnidades() {
        long total = 0;

        for (ArticuloPedido articulo : articulos) {
            total += articulo.getCantidad();
        }

        return total;
    }

    public boolean esValido() {
        if (articulos.isEmpty()) return false;

        for (ArticuloPedido articulo : articulos) {
            if (!articulo.esValido()) return false;
        }

        return true;
    }

    public Pedido corregido() {
        List<ArticuloPedido> corregidos = new ArrayList<>();

        for (ArticuloPedido articulo : articulos) {
            corregidos.add(articulo.corregido());
        }

        if (corregidos.isEmpty()) {
            corregidos.add(new ArticuloPedido("Papel", 1));
        }

        return new Pedido(numero, idCliente, corregidos);
    }

    public String paraServidor() {
        StringJoiner lista = new StringJoiner("/");

        for (ArticuloPedido articulo : articulos) {
            lista.add(articulo.paraServidor());
        }

        return numero + ";" + idCliente + ";" + lista;
    }

    public static Pedido desdeServidor(String texto) {
        return leer(texto, true);
    }

    public static Pedido desdeSolicitud(String texto) {
        return leer(texto, false);
    }

    private static Pedido leer(String texto, boolean validar) {
        String[] datos = texto.split(";", -1);

        if (datos.length != 3) {
            throw new IllegalArgumentException("Pedido incompleto");
        }

        List<ArticuloPedido> articulos = new ArrayList<>();

        for (String articulo : datos[2].split("/", -1)) {
            articulos.add(ArticuloPedido.desdeServidor(articulo));
        }

        Pedido pedido = new Pedido(
                Integer.parseInt(datos[0]),
                Integer.parseInt(datos[1]),
                articulos
        );

        if (validar && !pedido.esValido()) {
            throw new IllegalArgumentException("Pedido no valido");
        }

        return pedido;
    }
}
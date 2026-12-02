package simulacion.negocio;

import simulacion.negocio.ArticuloPedido;
import simulacion.negocio.Cotizacion;
import simulacion.negocio.Pedido;

import java.util.Locale;

public class Comprobante {
    private final Cotizacion cotizacion;

    public Comprobante(Cotizacion cotizacion) {
        this.cotizacion = cotizacion;
    }

    public String getTexto() {
        Pedido pedido = cotizacion.getPedido();

        StringBuilder texto = new StringBuilder("COMPROBANTE SIMULADO\n");
        texto.append("Pedido: ").append(pedido.getNumero()).append("\n");
        texto.append("Cliente: ").append(pedido.getIdCliente()).append("\n\n");

        for (ArticuloPedido articulo : pedido.getArticulos()) {
            texto.append(articulo.getProducto()).append(": ")
                    .append(articulo.getCantidad()).append(" unidades\n");
        }

        long importe = cotizacion.getTotalCentavos();

        texto.append("\nImporte: $").append(String.format(
                Locale.ROOT, "%d.%02d", importe / 100, importe % 100));

        return texto.toString();
    }
}
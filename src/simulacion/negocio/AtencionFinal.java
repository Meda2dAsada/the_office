package simulacion.negocio;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class AtencionFinal {
    private final ResultadoRevision resultado;
    private final String comprobante;

    public AtencionFinal(ResultadoRevision resultado, String comprobante) {
        if ((resultado.isAprobado() && comprobante.isBlank())
                || (!resultado.isAprobado() && !comprobante.isBlank())) {
            throw new IllegalArgumentException(
                    "Comprobante incompatible con la decision");
        }

        this.resultado = resultado;
        this.comprobante = comprobante;
    }

    public ResultadoRevision getResultado() {
        return resultado;
    }

    public String getComprobante() {
        return comprobante;
    }

    public String getMensaje() {
        Pedido pedido = resultado.getCotizacion().getPedido();

        return resultado.isAprobado()
                ? "PEDIDO APROBADO\n\n" + comprobante
                : "PEDIDO RECHAZADO\nPedido: " + pedido.getNumero()
                + "\nCliente: " + pedido.getIdCliente()
                + "\nMotivo: " + resultado.getMotivo();
    }

    public String paraServidor() {
        // Evita que los saltos de linea corten el mensaje de red.
        String texto = Base64.getEncoder().encodeToString(
                comprobante.getBytes(StandardCharsets.UTF_8));

        return resultado.paraServidor() + ";" + texto;
    }

    public static AtencionFinal desdeServidor(String texto) {
        int separador = texto.lastIndexOf(';');

        if (separador < 0) {
            throw new IllegalArgumentException("Aviso incompleto");
        }

        ResultadoRevision resultado = ResultadoRevision.desdeServidor(
                texto.substring(0, separador));

        String comprobante = new String(
                Base64.getDecoder().decode(texto.substring(separador + 1)),
                StandardCharsets.UTF_8);

        return new AtencionFinal(resultado, comprobante);
    }
}
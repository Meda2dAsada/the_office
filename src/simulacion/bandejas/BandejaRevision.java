package simulacion.bandejas;

import agentes.AgenteOficina;
import simulacion.soporte.BandejaRemota;
import simulacion.negocio.Cotizacion;

import java.io.IOException;

public class BandejaRevision extends BandejaRemota {
    public BandejaRevision(String host, int puerto, int capacidad) {
        super(host, puerto, capacidad, "B5");
    }

    public void insertar(Cotizacion cotizacion, AgenteOficina agente)
            throws IOException {
        agente.cambiarEstado("Colocar cotizacion y pedido en B5");

        pedir("PONER", cotizacion.paraServidor(), agente,
                "Esperar cupo en B5 (sin ocupar B2)");

        agente.cambiarEstado("Insercion confirmada en B5");
    }

    public Cotizacion retirar(AgenteOficina agente) throws IOException {
        agente.cambiarEstado("Consultar revisiones en B5");

        String[] respuesta = pedir("TOMAR", "", agente,
                "Esperar aviso de revisiones en B5 o cierre");

        return respuesta[0].equals("FIN")
                ? null : Cotizacion.desdeServidor(respuesta[3]);
    }
}
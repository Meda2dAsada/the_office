package simulacion.bandejas;

import agentes.AgenteOficina;
import simulacion.soporte.BandejaRemota;
import simulacion.negocio.Pedido;

import java.io.IOException;

public class BandejaSolicitudes extends BandejaRemota {
    public BandejaSolicitudes(String host, int puerto, int capacidad) {
        super(host, puerto, capacidad, "B4");
    }

    public void insertar(Pedido pedido, AgenteOficina agente) throws IOException {
        agente.cambiarEstado("Insertar el pedido en B4 a traves del servidor");

        pedir("PONER", pedido.paraServidor(), agente,
                "Esperar cupo en B4 (sin ocupar B1)");

        agente.cambiarEstado("Insercion confirmada en B4");
    }

    public Pedido retirar(AgenteOficina agente) throws IOException {
        agente.cambiarEstado("Consultar pedidos en B4");

        String[] respuesta = pedir("TOMAR", "", agente,
                "Esperar aviso de pedido en B4 o de cierre");

        return respuesta[0].equals("FIN")
                ? null : Pedido.desdeServidor(respuesta[3]);
    }
}
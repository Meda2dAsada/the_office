package simulacion.bandejas;

import agentes.AgenteOficina;
import simulacion.negocio.AtencionFinal;
import simulacion.soporte.BandejaRemota;
import simulacion.negocio.Pedido;
import simulacion.negocio.ResultadoRevision;

import java.io.IOException;
import java.util.*;

public class BandejaResultados extends BandejaRemota {
    private final Map<Integer, ResultadoRevision> entregados =
            new LinkedHashMap<>();

    private final Map<Integer, AtencionFinal> finalizadas =
            new LinkedHashMap<>();

    public BandejaResultados(String host, int puerto, int capacidad) {
        super(host, puerto, capacidad, "B6");
    }

    public void insertar(ResultadoRevision resultado, AgenteOficina agente)
            throws IOException {
        agente.cambiarEstado("Insertar pedido y resultado en B6");

        pedir("PONER", resultado.paraServidor(), agente,
                "Esperar cupo en B6 con resultado preparado");

        synchronized (this) {
            int numero = resultado.getCotizacion().getPedido().getNumero();
            entregados.putIfAbsent(numero, resultado);
        }

        agente.cambiarEstado("Insercion confirmada en B6");
    }

    public ResultadoRevision retirar(AgenteOficina agente)
            throws IOException {
        agente.cambiarEstado("Consultar resultados en B6");

        String[] respuesta = pedir("TOMAR", "", agente,
                "Esperar aviso de resultados en B6 o cierre");

        return respuesta[0].equals("FIN")
                ? null : ResultadoRevision.desdeServidor(respuesta[3]);
    }

    public void notificar(AtencionFinal atencion, AgenteOficina agente)
            throws IOException {
        agente.cambiarEstado(
                "Notificar al cliente por ID mediante el servidor");

        pedir("NOTIFICAR", atencion.paraServidor(), agente, "");
    }

    public AtencionFinal esperarNotificacion(
            Pedido pedido, AgenteOficina cliente) throws IOException {

        String[] respuesta = pedir(
                "ESPERAR_AVISO",
                pedido.getNumero() + ";" + pedido.getIdCliente(),
                cliente,
                "Esperar el resultado en la zona de espera de la oficina");

        return AtencionFinal.desdeServidor(respuesta[3]);
    }

    public synchronized void finalizarAtencion(AtencionFinal atencion) {
        int numero = atencion.getResultado()
                .getCotizacion().getPedido().getNumero();

        finalizadas.putIfAbsent(numero, atencion);
    }

    public synchronized int[] getResumen() {
        int aprobados = 0;

        for (ResultadoRevision resultado : entregados.values()) {
            if (resultado.isAprobado()) aprobados++;
        }

        return new int[]{
                entregados.size(), aprobados, entregados.size() - aprobados
        };
    }

    public synchronized int getFinalizadas() {
        return finalizadas.size();
    }

    public synchronized List<ResultadoRevision> getEntregados() {
        return List.copyOf(entregados.values());
    }

    public synchronized List<AtencionFinal> getAtenciones() {
        return List.copyOf(finalizadas.values());
    }
}
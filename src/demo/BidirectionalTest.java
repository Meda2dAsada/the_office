package demo;

import base.*;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

/** Prueba local del protocolo actual de sedes y traslados, sin abrir ventanas. */
public class BidirectionalTest {
    private static class Registro implements SiteListener {
        final Map<String, List<String>> preparados = new ConcurrentHashMap<>();
        final Map<String, Integer> activados = new ConcurrentHashMap<>();

        @Override public void onTransferPrepare(TransferData datos) {
            preparados.put(datos.getTransferId(), datos.getPayload());
        }

        @Override public void onTransferActivate(TransferData datos) {
            exigir(preparados.containsKey(datos.getTransferId()), "Activacion sin preparar");
            activados.merge(datos.getTransferId(), 1, Integer::sum);
        }

        @Override public void onTransferAbort(String id) { preparados.remove(id); }
    }

    private static void exigir(boolean condicion, String mensaje) {
        if (!condicion) throw new AssertionError(mensaje);
    }

    private static void esperar(BooleanSupplier condicion) throws InterruptedException {
        long limite = System.nanoTime() + 5_000_000_000L;
        while (!condicion.getAsBoolean() && System.nanoTime() < limite) Thread.sleep(10);
        exigir(condicion.getAsBoolean(), "Tiempo de espera agotado");
    }

    public static void main(String[] args) throws Exception {
        Server servidor = new Server(5055);
        Registro enOficina = new Registro();
        Registro enCalle = new Registro();
        Client oficina = new Client("localhost", 5055, Site.OFFICE, enOficina);
        Client calle = new Client("localhost", 5055, Site.STREET, enCalle);
        Thread aceptar = new Thread(servidor::start);
        aceptar.setDaemon(true);
        aceptar.start();
        try {
            esperar(servidor::isListening);
            oficina.start();
            oficina.setReady(true);
            esperar(() -> servidor.isConnected(Site.OFFICE));
            exigir(!servidor.isGlobalActive(), "Una sola sede no debe activar la global");
            calle.start();
            calle.setReady(true);
            esperar(() -> oficina.isGlobalActive() && calle.isGlobalActive());

            List<String> datos = List.of("cliente-1", "Escuela | Norte\nPedido con \\ y texto");
            OutgoingTransfer ida = calle.beginTransfer("ida-1", Site.OFFICE, datos);
            exigir(ida.awaitPrepared(3000), "El destino no preparo el traslado");
            exigir(!enOficina.activados.containsKey("ida-1"), "Se activo antes del commit");
            exigir(calle.beginTransfer("ida-1", Site.OFFICE, datos) == ida, "Solicitud duplicada");
            ida.commit();
            ida.commit();
            esperar(() -> ida.getState() == OutgoingTransfer.State.ACTIVATED);
            exigir(enOficina.activados.get("ida-1") == 1, "Se activo dos veces");
            exigir(enOficina.preparados.get("ida-1").equals(datos), "Datos alterados");
            System.out.println("PASS preparacion, autorizacion, datos y activacion unica calle -> oficina");

            OutgoingTransfer regreso = oficina.beginTransfer("regreso-1", Site.STREET, datos);
            exigir(regreso.awaitPrepared(3000), "No prepara el regreso");
            regreso.commit();
            esperar(() -> regreso.getState() == OutgoingTransfer.State.ACTIVATED);
            exigir(enCalle.activados.get("regreso-1") == 1, "Regreso duplicado");
            System.out.println("PASS traslado oficina -> calle");

            calle.stop();
            esperar(() -> !servidor.isGlobalActive() && !oficina.isGlobalActive());
            OutgoingTransfer pendiente = oficina.beginTransfer("pendiente-1", Site.STREET, datos);
            exigir(!pendiente.awaitPrepared(100), "No debe preparar sin destino");
            calle.start();
            esperar(() -> oficina.isGlobalActive() && calle.isGlobalActive());
            exigir(pendiente.awaitPrepared(3000), "No recupera el traslado pendiente");
            pendiente.commit();
            esperar(() -> pendiente.getState() == OutgoingTransfer.State.ACTIVATED);
            exigir(enCalle.activados.get("pendiente-1") == 1, "Reconectar duplico la activacion");
            System.out.println("PASS desconexion, reconexion y recuperacion de traslado pendiente");

            OutgoingTransfer cancelado = calle.beginTransfer("cancelado-1", Site.OFFICE, datos);
            exigir(cancelado.awaitPrepared(3000), "No prepara traslado para cancelar");
            cancelado.abort();
            esperar(() -> "ABORTED".equals(servidor.getTransferState("cancelado-1"))
                    && !enOficina.preparados.containsKey("cancelado-1"));
            exigir(!enOficina.activados.containsKey("cancelado-1"), "Se activo tras cancelar");
            System.out.println("PASS cancelacion antes de activar");
            System.out.println("TODAS LAS PRUEBAS PASARON");
        } finally {
            calle.stop();
            oficina.stop();
            servidor.stop();
        }
    }
}

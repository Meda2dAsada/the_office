package simulacion.distribucion;

import agentes.ClienteOficina;
import base.*;
import simulacion.Parametros;
import simulacion.Simulacion;
import simulacion.recepcion.Solicitud;
import simulacion.negocio.Pedido;

import java.util.*;

public class EnlaceOficina implements SiteListener {
    private final String host;
    private final int puerto;
    private final Map<String, ClienteOficina> preparados = new HashMap<>();
    private final Set<String> activados = new HashSet<>();
    private final Set<String> cerradas = new HashSet<>();

    private Client conexion;
    private Simulacion simulacion;
    private String jornada;

    public EnlaceOficina(String host, int puerto) {
        this.host = host;
        this.puerto = puerto;
    }

    public void setConexion(Client conexion) {
        this.conexion = conexion;
    }

    public Client getConexion() {
        return conexion;
    }

    public synchronized Simulacion crear(Parametros parametros) {
        if (simulacion != null && simulacion.isActiva()) {
            throw new IllegalStateException("Ya hay una jornada en ejecucion");
        }

        preparados.clear();
        activados.clear();
        jornada = UUID.randomUUID().toString();

        simulacion = new Simulacion(parametros, host, puerto, this);
        return simulacion;
    }

    public void abrir(Simulacion actual) throws InterruptedException {
        Parametros p = actual.getParametros();

        conexion.setReady(true);
        conexion.awaitGlobalActive();

        if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException();
        }

        OutgoingTransfer inicio = conexion.beginTransfer(
                jornada + ":abrir",
                Site.STREET,
                List.of(
                        "ABRIR",
                        jornada,
                        String.valueOf(p.getClientes()),
                        String.valueOf(p.getTiempo(0))
                )
        );

        try {
            inicio.awaitPrepared();
            inicio.commit();

        } catch (InterruptedException error) {
            inicio.abort();
            throw error;
        }

        synchronized (this) {
            while (activados.size() < p.getClientes()) {
                wait();
            }
        }
    }

    private boolean aceptar(TransferData datos) {
        List<String> campos = datos.getPayload();

        if (datos.getFrom() != Site.STREET || campos.size() != 4
                || !campos.get(0).equals("CLIENTE")) {
            throw new IllegalArgumentException("Traslado de cliente no valido");
        }

        if (cerradas.contains(campos.get(1))) return false;

        if (!campos.get(1).equals(jornada) || simulacion == null) {
            throw new IllegalStateException("El cliente pertenece a otra jornada");
        }

        return true;
    }

    @Override
    public synchronized void onTransferPrepare(TransferData datos) {
        if (!aceptar(datos)) return;

        List<String> campos = datos.getPayload();

        Solicitud solicitud = new Solicitud(
                Pedido.desdeSolicitud(campos.get(3)),
                campos.get(2)
        );

        String idEsperado = jornada + ":cliente:" + solicitud.getNumero();

        if (!datos.getTransferId().equals(idEsperado)) {
            throw new IllegalArgumentException("ID del traslado no coincide");
        }

        preparados.putIfAbsent(
                datos.getTransferId(),
                simulacion.prepararCliente(solicitud)
        );
    }

    @Override
    public synchronized void onTransferActivate(TransferData datos) {
        if (!aceptar(datos) || activados.contains(datos.getTransferId())) return;

        ClienteOficina cliente = preparados.get(datos.getTransferId());

        if (cliente == null) {
            throw new IllegalStateException("Cliente no preparado");
        }

        simulacion.recibirCliente(cliente);
        activados.add(datos.getTransferId());
        notifyAll();
    }

    @Override
    public synchronized void onTransferAbort(String id) {
        if (jornada != null && id.startsWith(jornada + ":cliente:")
                && simulacion.isActiva()) {
            simulacion.detener();
        }
    }

    public void cerrarJornada() {
        boolean interrumpido = Thread.interrupted();

        synchronized (this) {
            cerradas.add(jornada);
        }

        OutgoingTransfer fin = null;

        try {
            if (conexion.isGlobalActive()) {
                fin = conexion.beginTransfer(
                        jornada + ":cerrar",
                        Site.STREET,
                        List.of("CERRAR", jornada)
                );

                if (fin.awaitPrepared(1000)) {
                    fin.commit();
                } else {
                    fin.abort();
                }
            }

        } catch (InterruptedException error) {
            if (fin != null) fin.abort();
            interrumpido = true;

        } finally {
            conexion.setReady(false);
            if (interrumpido) Thread.currentThread().interrupt();
        }
    }

    public void apagar() {
        Simulacion actual;

        synchronized (this) {
            actual = simulacion;
        }

        if (actual != null) actual.detener();

        new Thread(() -> {
            try {
                if (actual != null) actual.esperarFin();

            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();

            } finally {
                conexion.stop();
            }
        }, "Cerrar-oficina").start();
    }
}
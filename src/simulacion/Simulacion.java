package simulacion;

import agentes.*;
import simulacion.bandejas.BandejaResultados;
import simulacion.bandejas.BandejaRevision;
import simulacion.bandejas.BandejaSolicitudes;
import simulacion.distribucion.EnlaceOficina;
import simulacion.recepcion.Recepcion;
import simulacion.recepcion.Solicitud;
import simulacion.recursos.Impresora;
import simulacion.recursos.ZonaDescanso;
import simulacion.soporte.BandejaRemota;

import java.util.concurrent.CopyOnWriteArrayList;
import java.io.IOException;
import java.util.*;

public class Simulacion {
    private final Parametros parametros;
    private final Recepcion recepcion;
    private final BandejaSolicitudes bandeja;
    private final BandejaRevision revision;
    private final BandejaResultados resultados;
    private final BandejaRemota[] bandejas;
    private final Impresora impresora = new Impresora();
    private final ZonaDescanso descanso;
    private final List<AgenteOficina> agentes = new CopyOnWriteArrayList<>();
    private volatile boolean activa, cancelada;
    private boolean iniciada;
    private volatile String mensaje = "Preparada";
    private final EnlaceOficina enlace;
    private Thread control;

    public Simulacion(Parametros p) {
        this(p, "localhost", 5000);
    }

    public Simulacion(Parametros p, String host, int puerto) {
        this(p, host, puerto, null);
    }

    public Simulacion(Parametros p, String host, int puerto, EnlaceOficina enlace) {
        this.enlace = enlace;
        parametros = p;
        recepcion = new Recepcion(p.getCapacidad(2));
        bandeja = new BandejaSolicitudes(host, puerto, p.getCapacidad(3));
        revision = new BandejaRevision(host, puerto, p.getCapacidad(4));
        resultados = new BandejaResultados(host, puerto, p.getCapacidad(5));
        bandejas = new BandejaRemota[]{bandeja, revision, resultados};
        descanso = new ZonaDescanso(p.getCapacidad(6));

        for (int i = 1; i <= p.getRecepcionistas(); i++) {
            agentes.add(new Recepcionista(i, p, recepcion, bandeja, descanso, this::fallar));
        }

        for (int i = 1; i <= p.getVendedores(); i++) {
            agentes.add(new Vendedor(i, p, bandeja, revision, impresora, descanso, this::fallar));
        }

        for (int i = 1; i <= p.getSupervisores(); i++) {
            agentes.add(new Supervisor(i, p, revision, resultados, descanso, this::fallar));
        }

        for (int i = 1; i <= p.getAdministradores(); i++) {
            agentes.add(new Administrador(i, p, resultados, impresora, descanso, this::fallar));
        }

        for (int i = 1; i <= p.getClientes(); i++) {
            agentes.add(new ClienteOficina(i, p, recepcion, resultados, this::fallar));
        }
    }

    public synchronized void iniciar() {
        if (iniciada) return;
        iniciada = true;
        activa = true;
        control = new Thread(this::ejecutar, "Control-simulacion");
        control.start();
    }

    private void ejecutar() {
        try {
            mensaje = "Preparando la apertura de la oficina";
            for (BandejaRemota recurso : bandejas) {
                recurso.abrir();
            }
            synchronized (this) {
                if (cancelada) return;
                mensaje = "Abriendo: llegan los empleados";
                for (AgenteOficina agente : agentes) {
                    if (!(agente instanceof ClienteOficina)) {
                        agente.start();
                    }
                }
            }

            for (AgenteOficina agente : agentes) {
                if (!(agente instanceof ClienteOficina)) {
                    boolean llego = agente.esperarLlegada();
                    if (cancelada) return;
                    if (!llego) {
                        throw new IllegalStateException(agente.getName() + " no llego a su puesto");
                    }
                }
            }

            if (enlace == null) {
                synchronized (this) {
                    if (cancelada) return;
                    for (AgenteOficina agente : agentes) {
                        if (agente instanceof ClienteOficina) {
                            agente.start();
                        }
                    }
                }
            } else {
                mensaje = "Oficina abierta: esperando clientes desde la calle";
                enlace.abrir(this);
            }
            esperar("Cliente");
            if (cancelada) return;
            mensaje = "Cerrando: todos los clientes recibieron su resultado";
            recepcion.cerrar();

            for (BandejaRemota recurso : bandejas) {
                recurso.finalizarProduccion();
            }

            for (AgenteOficina agente : agentes) {
                agente.join();
            }

            if (!cancelada) {
                mensaje = "Jornada finalizada: la oficina esta vacia";
            }
        } catch (IOException | RuntimeException error) {
            fallar("Error de simulacion: " + error.getMessage());
        } catch (InterruptedException error) {
            detener();
            Thread.currentThread().interrupt();
        } finally {
            terminarHilos();
            for (BandejaRemota recurso : bandejas) {
                cerrar(recurso);
            }
            if (enlace != null) enlace.cerrarJornada();
            activa = false;
        }
    }

    private void esperar(String tipo) throws InterruptedException {
        for (AgenteOficina agente : agentes) {
            if (agente.getTipo().equals(tipo)) agente.join();
        }
    }

    private void terminarHilos() {
        boolean interrumpido = Thread.interrupted();
        for (AgenteOficina agente : agentes) {
            while (agente.isAlive()) {
                try {
                    agente.join();
                } catch (InterruptedException error) {
                    interrumpido = true;
                    detener();
                }
            }
        }
        if (interrumpido) Thread.currentThread().interrupt();
    }

    private void cerrar(BandejaRemota recurso) {
        try {
            recurso.cerrar();
        } catch (IOException error) {
            if (!cancelada) {
                mensaje = "Error al cerrar conexion: " + error.getMessage();
            }
        }
    }

    private void fallar(String error) {
        detener();
        mensaje = error;
    }

    public synchronized void detener() {
        if (cancelada) return;
        cancelada = true;
        mensaje = "Simulacion detenida";
        recepcion.cerrar();
        if (control != null) control.interrupt();

        for (AgenteOficina agente : agentes) {
            agente.interrupt();
        }

        for (BandejaRemota recurso : bandejas) {
            recurso.cancelar();
        }
    }

    public ClienteOficina prepararCliente(Solicitud solicitud) {
        int numero = solicitud.getNumero();
        if (numero < 1 || numero > parametros.getClientes()) {
            throw new IllegalArgumentException("Cliente fuera de la jornada");
        }
        return new ClienteOficina(
                solicitud,
                parametros,
                recepcion,
                resultados,
                this::fallar
        );
    }

    public synchronized void recibirCliente(ClienteOficina nuevo) {
        if (cancelada || !activa) {
            throw new IllegalStateException("Oficina cerrada");
        }
        for (int i = 0; i < agentes.size(); i++) {
            if (agentes.get(i) instanceof ClienteOficina anterior && anterior.getSolicitud().getNumero() == nuevo.getSolicitud().getNumero()) {
                if (anterior.getState() != Thread.State.NEW) return;
                agentes.set(i, nuevo);
                nuevo.start();
                return;
            }
        }
        throw new IllegalArgumentException("Cliente no configurado");
    }

    public void esperarFin() throws InterruptedException {
        Thread hilo;
        synchronized (this) {
            hilo = control;
        }
        if (hilo != null) hilo.join();
    }

    public Parametros getParametros() { return parametros; }
    public Recepcion getRecepcion() { return recepcion; }
    public BandejaSolicitudes getBandeja() { return bandeja; }
    public BandejaRevision getRevision() { return revision; }
    public BandejaResultados getResultados() { return resultados; }
    public Impresora getImpresora() { return impresora; }
    public ZonaDescanso getDescanso() { return descanso; }
    public boolean isActiva() { return activa; }
    public String getMensaje() { return mensaje; }

    public List<AgenteOficina> getAgentes() {
        return Collections.unmodifiableList(agentes);
    }
}
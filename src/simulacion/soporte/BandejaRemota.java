package simulacion.soporte;

import agentes.AgenteOficina;

import java.io.IOException;
import java.util.*;

public class BandejaRemota {
    private final String sesion = UUID.randomUUID().toString();
    private final String host, recurso;
    private final int puerto, capacidad;
    private final Set<CanalPedidos> canales = new HashSet<>();
    private boolean cancelada;
    private long version = -1;
    private int ocupados;

    public BandejaRemota(String host, int puerto, int capacidad, String recurso) {
        this.host = host;
        this.puerto = puerto;
        this.capacidad = capacidad;
        this.recurso = recurso;
    }

    public void abrir() throws IOException {
        pedir("ABRIR", String.valueOf(capacidad), null, "");
    }

    public void avisar() throws IOException {
        pedir("AVISAR", "", null, "");
    }

    public void finalizarProduccion() throws IOException {
        pedir("FIN_PRODUCCION", "", null, "");
    }

    protected String[] pedir(String accion, String dato, AgenteOficina agente,
                             String espera) throws IOException {
        try (CanalPedidos canal = new CanalPedidos(host, puerto)) {
            synchronized (this) {
                if (cancelada) throw new IOException("Simulacion detenida");
                canales.add(canal);
            }

            try {
                canal.enviar(recurso + "|" + accion + "|" + sesion + "|" + dato);

                while (true) {
                    String[] respuesta = canal.leer().split("\\|", 4);

                    if (respuesta[0].equals("ERROR")) {
                        throw new IOException(respuesta[1]);
                    }

                    actualizar(respuesta);

                    if (!respuesta[0].equals("ESPERA")) return respuesta;
                    if (agente != null) agente.cambiarEstado(espera);

                    canal.esperarCupo();
                }
            } finally {
                synchronized (this) { canales.remove(canal); }
            }
        }
    }

    private synchronized void actualizar(String[] respuesta) {
        long nuevaVersion = Long.parseLong(respuesta[1]);

        if (nuevaVersion >= version) {
            version = nuevaVersion;
            ocupados = Integer.parseInt(respuesta[2]);
        }
    }

    public synchronized int getOcupados() { return ocupados; }

    public synchronized void cancelar() {
        cancelada = true;

        for (CanalPedidos canal : canales) {
            try { canal.close(); } catch (IOException ignorada) { }
        }
    }

    public void cerrar() throws IOException {
        try (CanalPedidos canal = new CanalPedidos(host, puerto)) {
            canal.enviar(recurso + "|CERRAR|" + sesion + "|");
            canal.leer();
        } finally {
            cancelar();
        }
    }
}
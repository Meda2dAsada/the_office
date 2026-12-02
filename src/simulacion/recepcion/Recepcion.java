package simulacion.recepcion;

import agentes.AgenteOficina;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;

public class Recepcion {
    private final Queue<Solicitud> fila = new LinkedList<>();
    private final Solicitud[] lugares;
    private final Map<AgenteOficina, Solicitud> puestos = new HashMap<>();
    private int esperandoEntrada, registradas;
    private boolean cerrada;

    public Recepcion(int capacidadFila) {
        if (capacidadFila < 1 || capacidadFila > 3) {
            throw new IllegalArgumentException("B3 admite de 1 a 3 clientes");
        }
        lugares = new Solicitud[capacidadFila];
    }

    private int lugarLibre() {
        for (int i = 0; i < lugares.length; i++) {
            if (lugares[i] == null) return i;
        }
        return -1;
    }

    private void liberarLugar(Solicitud solicitud) {
        for (int i = 0; i < lugares.length; i++) {
            if (lugares[i] == solicitud) lugares[i] = null;
        }
    }

    public synchronized int entrar(Solicitud solicitud, AgenteOficina cliente)
            throws InterruptedException {
        while (!cerrada && lugarLibre() == -1) {
            cliente.cambiarEstado("Esperar fuera: B3 llena");
            esperandoEntrada++;
            try {
                wait();
            } finally {
                esperandoEntrada--;
            }
        }
        if (cerrada) throw new InterruptedException("Recepcion cerrada");
        int lugar = lugarLibre();
        lugares[lugar] = solicitud;
        fila.offer(solicitud);
        notifyAll();
        return lugar;
    }

    public synchronized void llegarFila(Solicitud solicitud) {
        solicitud.llegarFila();
        notifyAll();
    }

    public synchronized Solicitud siguiente(AgenteOficina recepcionista)
            throws InterruptedException {
        while (!cerrada && (puestos.containsKey(recepcionista) || fila.isEmpty() || !fila.peek().estaEnFila())) {
            recepcionista.cambiarEstado(puestos.containsKey(recepcionista)
                    ? "Esperar B1 libre"
                    : "Esperar cliente en B3");
            wait();
        }

        if (cerrada) return null;
        Solicitud solicitud = fila.poll();
        puestos.put(recepcionista, solicitud);
        liberarLugar(solicitud);
        recepcionista.cambiarEstado("Llamar al siguiente cliente: paso de B3 a B1");
        solicitud.llamar(recepcionista.getPosicion());
        notifyAll();
        return solicitud;
    }

    public synchronized void registrar(Solicitud solicitud) {
        if (puestos.containsValue(solicitud) && solicitud.finalizar(true)) {
            registradas++;
        }
    }

    public synchronized void liberarPuesto(Solicitud solicitud) {
        puestos.values().remove(solicitud);
        notifyAll();
    }

    public synchronized void retirar(Solicitud solicitud) {
        fila.remove(solicitud);
        liberarLugar(solicitud);
        solicitud.finalizar(false);
        solicitud.salirPuesto();
        notifyAll();
    }

    public synchronized int[] getDatos() {
        return new int[]{
                puestos.size(), fila.size(), esperandoEntrada, registradas
        };
    }

    public synchronized void cerrar() {
        cerrada = true;
        notifyAll();
    }
}
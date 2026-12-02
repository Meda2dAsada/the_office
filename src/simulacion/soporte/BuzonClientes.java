package simulacion.soporte;

import simulacion.negocio.AtencionFinal;
import simulacion.negocio.Pedido;

import java.util.HashMap;
import java.util.Map;

public class BuzonClientes {
    private final Map<String, String> avisos = new HashMap<>();
    private boolean cerrado;

    public synchronized void publicar(AtencionFinal atencion) {
        if (cerrado) {
            throw new IllegalStateException("Buzon cerrado");
        }

        Pedido pedido = atencion.getResultado().getCotizacion().getPedido();
        String clave = pedido.getNumero() + ":" + pedido.getIdCliente();
        String mensaje = atencion.paraServidor();

        String anterior = avisos.putIfAbsent(clave, mensaje);

        if (anterior != null && !anterior.equals(mensaje)) {
            throw new IllegalStateException(
                    "Ya existe otro resultado para el pedido");
        }

        notifyAll();
    }

    public synchronized String esperar(int pedido, int cliente)
            throws InterruptedException {
        String clave = pedido + ":" + cliente;

        while (!avisos.containsKey(clave) && !cerrado) {
            wait();
        }

        if (cerrado) {
            throw new IllegalStateException("Buzon cerrado");
        }

        return avisos.get(clave);
    }

    public synchronized void cerrar() {
        cerrado = true;
        notifyAll();
    }
}
package simulacion.recepcion;

import agentes.AgenteOficina;
import simulacion.negocio.ArticuloPedido;
import simulacion.negocio.Pedido;

import java.awt.Point;

public class Solicitud {
    private final int numero;
    private final String tipoCliente;
    private Pedido pedido;
    private boolean enFila, llamada, enPuesto, salida;
    private boolean terminada, registrada, correccion;
    private Point destinoB1;

    public Solicitud(int numero, String tipoCliente) {
        this.numero = numero;
        this.tipoCliente = tipoCliente;
        int papel = numero % 3 == 0 ? 0 : 30;
        int cuadernos = numero % 3 == 1 ? 20 : numero % 3 == 2 ? 21 : 5;

        pedido = new Pedido(numero, numero, java.util.List.of(
                new ArticuloPedido("Papel", papel),
                new ArticuloPedido("Cuaderno", cuadernos)));
    }

    public Solicitud(Pedido pedido, String tipoCliente) {
        if (pedido.getNumero() != pedido.getIdCliente() || tipoCliente.isBlank()) {
            throw new IllegalArgumentException("Datos del cliente no validos");
        }

        numero = pedido.getNumero();
        this.pedido = pedido;
        this.tipoCliente = tipoCliente;
    }

    public int getNumero() { return numero; }
    public String getTipoCliente() { return tipoCliente; }
    public synchronized Pedido getPedido() { return pedido; }
    public synchronized boolean estaEnFila() { return enFila; }
    public synchronized boolean estaEnPuesto() { return enPuesto; }
    public synchronized boolean isRegistrada() { return registrada; }
    public synchronized Point getDestinoB1() { return new Point(destinoB1); }
    public synchronized void llegarFila() { enFila = true; }

    public synchronized void llamar(Point recepcionista) {
        destinoB1 = new Point(recepcionista.x - 50, recepcionista.y);
        enFila = false;
        llamada = true;
        notifyAll();
    }

    public synchronized boolean esperarLlamado(AgenteOficina cliente)
            throws InterruptedException {
        while (!llamada && !terminada) {
            cliente.cambiarEstado("Esperar turno en B3");
            wait();
        }
        return llamada && !terminada;
    }

    public synchronized void llegarPuesto() {
        enPuesto = true;
        notifyAll();
    }

    public synchronized boolean esperarLlegada(AgenteOficina agente)
            throws InterruptedException {
        while (!enPuesto && !terminada) {
            agente.cambiarEstado("Esperar llegada del cliente a B1");
            wait();
        }
        return enPuesto && !terminada;
    }

    public synchronized void solicitarCorreccion(AgenteOficina agente)
            throws InterruptedException {
        correccion = true;
        notifyAll();
        while (correccion && !terminada) {
            agente.cambiarEstado("Solicitar correccion y esperar datos (B1 ocupado)");
            wait();
        }
    }

    public boolean esperarRespuesta(AgenteOficina cliente, int tiempo)
            throws InterruptedException {
        while (true) {
            synchronized (this) {
                while (!terminada && !correccion) {
                    cliente.cambiarEstado("Recibir atencion en B1");
                    wait();
                }
                if (terminada) return registrada;
            }
            cliente.cambiarEstado("Corregir productos y cantidades");
            Thread.sleep(tiempo);
            synchronized (this) {
                pedido = pedido.corregido();
                correccion = false;
                notifyAll();
            }
        }
    }

    public synchronized boolean finalizar(boolean registro) {
        if (terminada) return false;
        registrada = registro;
        terminada = true;
        notifyAll();
        return registro;
    }

    public synchronized void salirPuesto() {
        enPuesto = false;
        salida = true;
        notifyAll();
    }

    public synchronized void esperarSalida(AgenteOficina agente)
            throws InterruptedException {
        while (!salida) {
            agente.cambiarEstado("Entregar el numero y esperar que el cliente deje B1");
            wait();
        }
    }
}
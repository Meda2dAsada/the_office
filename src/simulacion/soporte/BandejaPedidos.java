package simulacion.soporte;

import simulacion.negocio.AtencionFinal;

import java.util.function.Consumer;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class BandejaPedidos {
    private static final Map<String, BandejaPedidos> sesiones = new ConcurrentHashMap<>();
    private final Queue<String> pedidos = new LinkedList<>();
    private final Set<String> recibidos = new HashSet<>();
    private final int capacidad;
    private long version;
    private boolean cerrada, finProduccion;
    private final BuzonClientes buzon = new BuzonClientes();

    private BandejaPedidos(int capacidad) {
        this.capacidad = capacidad;
    }

    public static void atender(String mensaje, Consumer<String> salida)
            throws InterruptedException {
        String[] partes = mensaje.split("\\|", 4);

        if (partes.length < 3 || (!partes[0].equals("B4")  && !partes[0].equals("B5") && !partes[0].equals("B6"))) {
            salida.accept("ERROR|Mensaje no valido");
            return;
        }

        String accion = partes[1], clave = partes[0] + ":" + partes[2];

        if (accion.equals("ABRIR")) {
            try {
                int capacidad = Integer.parseInt(partes[3]);
                int maximo = partes[0].equals("B5") ? 3 : 5;

                if (capacidad < 1 || capacidad > maximo) {
                    throw new IllegalArgumentException();
                }

                sesiones.putIfAbsent(clave, new BandejaPedidos(capacidad));
            } catch (RuntimeException error) {
                salida.accept("ERROR|Capacidad no valida");
                return;
            }
        }

        BandejaPedidos bandeja = sesiones.get(clave);

        if (bandeja == null) {
            salida.accept("ERROR|Sesion inexistente");
            return;
        }

        String dato = partes.length == 4 ? partes[3] : "";

        try {
            if (accion.equals("NOTIFICAR")) {
                if (!partes[0].equals("B6")) {
                    throw new IllegalArgumentException("Aviso fuera de B6");
                }

                bandeja.buzon.publicar(AtencionFinal.desdeServidor(dato));
                bandeja.responder("OK", "", salida);
                return;
            }

            if (accion.equals("ESPERAR_AVISO")) {
                if (!partes[0].equals("B6")) {
                    throw new IllegalArgumentException("Aviso fuera de B6");
                }

                String[] ids = dato.split(";", -1);

                if (ids.length != 2) {
                    throw new IllegalArgumentException("Faltan IDs");
                }

                bandeja.responder("ESPERA", "", salida);

                String aviso = bandeja.buzon.esperar(
                        Integer.parseInt(ids[0]),
                        Integer.parseInt(ids[1]));

                bandeja.responder("OK", aviso, salida);
                return;
            }
        } catch (IllegalArgumentException | IllegalStateException error) {
            salida.accept("ERROR|" + error.getMessage());
            return;
        }

        bandeja.procesar(accion, dato, salida);

        if (accion.equals("CERRAR")) {
            bandeja.buzon.cerrar();
            sesiones.remove(clave, bandeja);
        }
    }

    private synchronized void procesar(String accion, String dato, Consumer<String> salida)
            throws InterruptedException {
        if (cerrada) {
            salida.accept("ERROR|Bandeja cerrada");
            return;
        }

        if (accion.equals("PONER")) {
            String id = dato.split(";", 2)[0];

            while (pedidos.size() == capacidad && !recibidos.contains(id)
                    && !cerrada && !finProduccion) {
                responder("ESPERA", "", salida);
                wait();
            }

            if (cerrada || finProduccion) {
                salida.accept("ERROR|La bandeja ya no recibe pedidos");
                return;
            }

            if (recibidos.add(id)) {
                pedidos.offer(dato);
                version++;
            }
        } else if (accion.equals("TOMAR")) {
            while (pedidos.isEmpty() && !finProduccion && !cerrada) {
                responder("ESPERA", "", salida);
                wait();
            }

            if (cerrada) {
                salida.accept("ERROR|Bandeja cerrada");
                return;
            }

            if (pedidos.isEmpty()) {
                responder("FIN", "", salida);
                return;
            }

            dato = pedidos.remove();
            version++;
        } else if (accion.equals("FIN_PRODUCCION")) {
            finProduccion = true;
        } else if (accion.equals("CERRAR")) {
            cerrada = true;
        } else if (!accion.equals("ABRIR") && !accion.equals("AVISAR")) {
            salida.accept("ERROR|Operacion desconocida");
            return;
        }

        notifyAll();
        responder("OK", dato, salida);
    }

    private synchronized void responder(
            String estado, String dato, Consumer<String> salida) {
        salida.accept(estado + "|" + version + "|" + pedidos.size() + "|" + dato);
    }
}
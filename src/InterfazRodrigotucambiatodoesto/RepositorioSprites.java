package InterfazRodrigotucambiatodoesto;

import agentes.AgenteOficina;
import agentes.ClienteOficina;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Carga y almacena en cache todos los sprites pixel-art de la carpeta sprites/
 * y selecciona dinamicamente el cuadro de animacion adecuado segun el rol,
 * personaje de The Office y actividad BPMN actual del agente.
 */
public final class RepositorioSprites {

    private static final Map<String, BufferedImage> CACHE = new ConcurrentHashMap<>();
    private static final BufferedImage FALTANTE = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);

    private RepositorioSprites() {
    }

    public static BufferedImage obtener(String nombreArchivo) {
        BufferedImage img = CACHE.computeIfAbsent(nombreArchivo, RepositorioSprites::cargar);
        return img == FALTANTE ? null : img;
    }

    private static BufferedImage cargar(String nombreArchivo) {
        File[] candidatos = {
                new File("sprites", nombreArchivo),
                new File("the_office/sprites", nombreArchivo),
                new File("../sprites", nombreArchivo)
        };

        for (File archivo : candidatos) {
            if (archivo.isFile()) {
                try {
                    BufferedImage leida = ImageIO.read(archivo);
                    if (leida != null) return leida;
                } catch (IOException ignored) {
                }
            }
        }

        try (InputStream stream = RepositorioSprites.class.getResourceAsStream("/sprites/" + nombreArchivo)) {
            if (stream != null) {
                BufferedImage leida = ImageIO.read(stream);
                if (leida != null) return leida;
            }
        } catch (IOException ignored) {
        }

        return FALTANTE;
    }

    public static BufferedImage spriteParaAgente(AgenteOficina agente, boolean enMovimiento, int pasoAnimacion) {
        String tipo = agente.getTipo();
        String estado = agente.getEstadoBpmn() == null ? "" : agente.getEstadoBpmn().toLowerCase(Locale.ROOT);
        int numero = extraerNumero(agente.getName());
        boolean caminando = enMovimiento || estado.contains("caminar") || estado.contains("salir de b1") || estado.contains("salir de b7");
        String walkFrame = (pasoAnimacion % 2 == 0) ? "walk1" : "walk2";

        if ("Cliente".equals(tipo)) {
            String prefijo = prefijoCliente(agente, numero);
            if (caminando) {
                return obtener(prefijo + "_" + walkFrame + ".png");
            }
            if (estado.contains("confirmacion") || estado.contains("comprobante")) {
                return obtener(prefijo + "_ok.png");
            }
            if (estado.contains("rechazo")) {
                return obtener(prefijo + "_no.png");
            }
            if (estado.contains("esperar")) {
                return obtener(prefijo + "_wait.png");
            }
            return obtener(prefijo + "_idle.png");
        }

        String prefijo = switch (tipo) {
            case "Recepcionista" -> "receptionist";
            case "Vendedor" -> (numero % 2 == 1) ? "seller" : "seller_branch";
            case "Supervisor" -> "supervisor";
            case "Administrador" -> "admin";
            default -> "person";
        };

        if ("person".equals(prefijo)) {
            return obtener("person.png");
        }

        if (caminando) {
            return obtener(prefijo + "_" + walkFrame + ".png");
        }

        if (estado.contains("descanso") || estado.contains("en b7")) {
            return obtener(prefijo + "_rest.png");
        }

        if ((estado.contains("imprimir") || estado.contains("ocupar b2"))
                && ("seller".equals(prefijo) || "seller_branch".equals(prefijo) || "admin".equals(prefijo))) {
            return obtener(prefijo + "_print.png");
        }

        if (esEstadoActivo(estado)) {
            return obtener(prefijo + "_work.png");
        }

        return obtener(prefijo + "_idle.png");
    }

    public static BufferedImage spriteParaBandeja(int ocupados, int capacidad) {
        if (ocupados <= 0) return obtener("tray_empty.png");
        if (ocupados >= capacidad) return obtener("tray_full.png");
        return obtener("tray_low.png");
    }

    public static BufferedImage iconoRol(String tipo, int indice) {
        return switch (tipo) {
            case "Recepcionista" -> obtener("receptionist_idle.png");
            case "Vendedor" -> obtener((indice % 2 == 1) ? "seller_idle.png" : "seller_branch_idle.png");
            case "Supervisor" -> obtener("supervisor_idle.png");
            case "Administrador" -> obtener("admin_idle.png");
            default -> obtener("client_a_idle.png");
        };
    }

    public static int extraerNumero(String nombre) {
        if (nombre == null) return 1;
        int guion = nombre.lastIndexOf('-');
        if (guion >= 0 && guion + 1 < nombre.length()) {
            try {
                return Integer.parseInt(nombre.substring(guion + 1).trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return 1;
    }

    private static String prefijoCliente(AgenteOficina agente, int numero) {
        if (agente instanceof ClienteOficina cliente) {
            String tipoCliente = cliente.getSolicitud().getTipoCliente();
            if ("Escuela".equalsIgnoreCase(tipoCliente)) return "client_a";
            if ("Papeleria".equalsIgnoreCase(tipoCliente)) return "client_b";
            return "client_c";
        }
        int mod = Math.floorMod(numero - 1, 3);
        return mod == 0 ? "client_a" : (mod == 1 ? "client_b" : "client_c");
    }

    private static boolean esEstadoActivo(String estado) {
        return estado.contains("revisar")
                || estado.contains("registrar")
                || estado.contains("calcular")
                || estado.contains("elaborar")
                || estado.contains("sumar")
                || estado.contains("marcar")
                || estado.contains("notificar")
                || estado.contains("insertar")
                || estado.contains("colocar")
                || estado.contains("llamar")
                || estado.contains("entregar")
                || estado.contains("leer")
                || estado.contains("corregir")
                || estado.contains("solicitar");
    }
}

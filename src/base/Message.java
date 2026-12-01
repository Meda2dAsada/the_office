package base;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mensaje del protocolo servidor-sedes. Una línea de texto UTF-8:
 *
 *     TIPO|campo|campo|...
 *
 * Dentro de un campo, '\', '|', salto de línea y retorno de carro se escapan
 * (\\ \p \n \r), así que cualquier texto (perfil, solicitud...) viaja sin ambigüedad.
 * parse() devuelve null ante cualquier línea inválida; nunca lanza excepción.
 *
 * Sedes -> servidor:  HELLO|sede  READY  NOT_READY
 *                     T_REQUEST|id|destino|datos...  T_PREPARED|id  T_COMMIT|id
 *                     T_ACTIVATED|id  T_ABORT|id
 * Servidor -> sedes:  GLOBAL|ACTIVE o WAITING
 *                     T_PREPARE|id|origen|destino|datos...  T_PREPARED|id
 *                     T_ACTIVATE|id|origen|destino|datos...  T_STATE|id|estado
 *                     T_ABORT|id  ERROR|referencia|motivo
 */
public final class Message {

    public static final String HELLO = "HELLO";
    public static final String READY = "READY";
    public static final String NOT_READY = "NOT_READY";
    public static final String GLOBAL = "GLOBAL";
    public static final String T_REQUEST = "T_REQUEST";
    public static final String T_PREPARE = "T_PREPARE";
    public static final String T_PREPARED = "T_PREPARED";
    public static final String T_COMMIT = "T_COMMIT";
    public static final String T_ACTIVATE = "T_ACTIVATE";
    public static final String T_ACTIVATED = "T_ACTIVATED";
    public static final String T_ABORT = "T_ABORT";
    public static final String T_STATE = "T_STATE";
    public static final String ERROR = "ERROR";

    private static final char SEPARATOR = '|';

    private final String type;
    private final List<String> fields;

    private Message(String type, List<String> fields) {
        this.type = type;
        this.fields = fields;
    }

    public static Message of(String type, String... fields) {
        return of(type, java.util.Arrays.asList(fields));
    }

    public static Message of(String type, List<String> fields) {
        if (type == null || !type.matches("[A-Z_]+")) {
            throw new IllegalArgumentException("Tipo de mensaje inválido: " + type);
        }
        return new Message(type, Collections.unmodifiableList(new ArrayList<>(fields)));
    }

    public String type() { return type; }
    public int size() { return fields.size(); }
    public String field(int i) { return fields.get(i); }

    /** Campos desde la posición 'from' (lista vacía si no hay). */
    public List<String> fieldsFrom(int from) {
        if (from >= fields.size()) return Collections.emptyList();
        return fields.subList(from, fields.size());
    }

    public String toLine() {
        StringBuilder sb = new StringBuilder(type);
        for (String field : fields) {
            sb.append(SEPARATOR).append(escape(field));
        }
        return sb.toString();
    }

    /** Devuelve null si la línea no es un mensaje válido. */
    public static Message parse(String line) {
        if (line == null || line.isEmpty()) return null;

        String[] parts = line.split("\\|", -1);

        if (!parts[0].matches("[A-Z_]+")) return null;

        List<String> fields = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) {
            String value = unescape(parts[i]);
            if (value == null) return null;
            fields.add(value);
        }
        return new Message(parts[0], Collections.unmodifiableList(fields));
    }

    @Override
    public String toString() {
        return toLine();
    }

    private static String escape(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '|':  sb.append("\\p"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                default:   sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String unescape(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '\\') {
                sb.append(c);
                continue;
            }
            if (++i >= s.length()) return null;   // '\' al final: inválido
            switch (s.charAt(i)) {
                case '\\': sb.append('\\'); break;
                case 'p':  sb.append('|'); break;
                case 'n':  sb.append('\n'); break;
                case 'r':  sb.append('\r'); break;
                default:   return null;
            }
        }
        return sb.toString();
    }
}

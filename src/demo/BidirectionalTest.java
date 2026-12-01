package demo;

import base.Agent;
import base.Client;
import base.ClientType;
import base.Server;
import base.Sprite;
import base.SpriteIds;
import base.SpritePublisher;
import base.Window;

import javax.swing.SwingUtilities;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Prueba de aceptación en un solo proceso: dos ventanas reales (matriz y
 * sucursal) conectadas por un socket TCP real. Requiere entorno gráfico
 * (en CI: xvfb-run java -cp out demo.BidirectionalTest).
 */
public class BidirectionalTest {

    private static int failures = 0;

    /** Agente de pruebas: no hace nada solo; se mueve cuando se le ordena. */
    static class Probe extends Agent {
        Probe(Sprite sprite, SpritePublisher publisher) { super(sprite, publisher); }

        @Override public void work() { pause(60_000); }

        void go(float x, float y) { moveTo(x, y); }   // moveTo es protected: se expone solo en la prueba
    }

    public static void main(String[] args) throws Exception {
        final int port = 5055;

        Window matrizWin = newWindow("TEST - Matriz", 0, 0);
        Window branchWin = newWindow("TEST - Sucursal", 820, 0);

        Server server = new Server(port, matrizWin);
        Thread acceptThread = new Thread(server::start, "server-accept");
        acceptThread.setDaemon(true);
        acceptThread.start();
        waitUntil(server::isListening, 3000);

        SpriteIds hqIds = new SpriteIds(SpriteIds.HEADQUARTERS);
        SpriteIds brIds = new SpriteIds(SpriteIds.BRANCH);

        // ---- Prueba 6: conexión tardía (el sprite existe ANTES de que la sucursal se conecte)
        Probe hq = new Probe(new Sprite("sprites/a.png", 10, 10, 1, hqIds.next()), server);
        hq.startAgent();

        Client client = new Client("localhost", port, ClientType.BIDIRECTIONAL, branchWin);
        client.start();
        check("0  la sucursal conecta", waitUntil(client::isConnected, 5000));
        check("6  conexión tardía: la sucursal recibe la escena existente",
                waitUntil(() -> at(branchWin, hq.getIndex(), 10, 10), 3000));

        // ---- Prueba 1: matriz -> sucursal
        hq.go(200, 150);
        check("1  matriz -> sucursal", waitUntil(() -> at(branchWin, hq.getIndex(), 200, 150), 3000));
        check("1b matriz muestra su propio cambio", waitUntil(() -> at(matrizWin, hq.getIndex(), 200, 150), 3000));

        // ---- Prueba 2: sucursal -> matriz
        Probe br = new Probe(new Sprite("sprites/b.png", 400, 400, 2, brIds.next()), client);
        br.startAgent();
        check("2  sucursal -> matriz", waitUntil(() -> at(matrizWin, br.getIndex(), 400, 400), 3000));
        check("2b sucursal muestra su propio sprite", waitUntil(() -> at(branchWin, br.getIndex(), 400, 400), 3000));

        // ---- Prueba 3: modificar un sprite existente no duplica
        br.go(300, 300);
        check("3  se reemplaza en la matriz", waitUntil(() -> at(matrizWin, br.getIndex(), 300, 300), 3000));
        check("3b sin duplicados (2 sprites en cada ventana)",
                waitUntil(() -> matrizWin.getSceneSnapshot().size() == 2 && branchWin.getSceneSnapshot().size() == 2, 3000));

        // ---- Prueba 4: concurrencia (3 agentes por sede, cada uno en su hilo, 300 movimientos)
        List<Probe> hqAgents = new ArrayList<>();
        List<Probe> brAgents = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Probe a = new Probe(new Sprite("sprites/h" + i + ".png", 0, 0, 10 + i, hqIds.next()), server);
            Probe b = new Probe(new Sprite("sprites/s" + i + ".png", 0, 0, 20 + i, brIds.next()), client);
            a.startAgent();
            b.startAgent();
            hqAgents.add(a);
            brAgents.add(b);
        }
        List<Thread> drivers = new ArrayList<>();
        List<Probe> all = new ArrayList<>(hqAgents);
        all.addAll(brAgents);
        for (Probe agent : all) {
            Thread t = new Thread(() -> {
                for (int n = 1; n <= 300; n++) agent.go(n, n * 2);
            });
            drivers.add(t);
        }
        drivers.forEach(Thread::start);
        for (Thread t : drivers) t.join();

        check("4  todas las posiciones finales llegan a ambas ventanas", waitUntil(() -> {
            for (Probe agent : all) {
                if (!at(matrizWin, agent.getIndex(), 300, 600) || !at(branchWin, agent.getIndex(), 300, 600)) return false;
            }
            return true;
        }, 8000));
        check("4b ambas ventanas muestran el mismo estado", waitUntil(() -> sameScene(matrizWin, branchWin), 3000));

        // ---- Prueba 5: permisos y mensajes inválidos (clientes crudos, sin pasar por Client)
        try (Socket raw = new Socket("localhost", port)) {
            raw.setSoTimeout(3000);
            BufferedReader in = new BufferedReader(new InputStreamReader(raw.getInputStream(), StandardCharsets.UTF_8));
            BufferedWriter out = new BufferedWriter(new OutputStreamWriter(raw.getOutputStream(), StandardCharsets.UTF_8));

            out.write("directional\n");
            out.flush();
            String first = in.readLine();
            check("5  DIRECTIONAL recibe la escena", first != null && Sprite.fromSubmissionFormat(first) != null);

            out.write("sprites/evil.png//5.0//5.0//9.0//999999\n");
            out.flush();
            check("5b el servidor corta al DIRECTIONAL que envía", drain(in));
            check("5c su sprite NO fue aplicado", !server.getSceneState().containsKey(999999));
        }

        try (Socket raw = new Socket("localhost", port)) {
            BufferedWriter out = new BufferedWriter(new OutputStreamWriter(raw.getOutputStream(), StandardCharsets.UTF_8));
            out.write("bidirectional\n");
            out.write("esto//no//es//un//sprite//valido\n");        // inválido
            out.write("sprites/x.png//abc//1.0//1.0//5\n");          // número inválido
            out.write("sprites/ok.png//1.0//2.0//3.0//4242\n");      // válido, después de los inválidos
            out.flush();
            check("5d mensajes inválidos se descartan y el siguiente válido se acepta",
                    waitUntil(() -> server.getSceneState().containsKey(4242), 3000));
        }

        try (Socket raw = new Socket("localhost", port)) {
            raw.setSoTimeout(3000);
            BufferedReader in = new BufferedReader(new InputStreamReader(raw.getInputStream(), StandardCharsets.UTF_8));
            BufferedWriter out = new BufferedWriter(new OutputStreamWriter(raw.getOutputStream(), StandardCharsets.UTF_8));
            out.write("hacker\n");
            out.flush();
            check("5e handshake inválido: conexión cerrada", drain(in));
        }

        // ---- Prueba 7: desconexión y recuperación
        waitUntil(() -> server.getClientCount() == 1, 3000);
        client.stop();
        check("7  el servidor retira la conexión caída", waitUntil(() -> server.getClientCount() == 0, 5000));

        hq.go(111, 111);        // cambia la matriz mientras la sucursal está desconectada
        br.go(222, 222);        // cambia la sucursal sin conexión (se conserva, no se pierde)
        client.start();
        check("7b reconecta", waitUntil(client::isConnected, 6000));
        check("7c la sucursal recibe lo que ocurrió en la matriz", waitUntil(() -> at(branchWin, hq.getIndex(), 111, 111), 4000));
        check("7d la matriz recibe lo acumulado sin conexión", waitUntil(() -> at(matrizWin, br.getIndex(), 222, 222), 4000));
        check("7e ambas ventanas vuelven a coincidir", waitUntil(() -> sameScene(matrizWin, branchWin), 4000));

        System.out.println(failures == 0 ? "\nTODAS LAS PRUEBAS PASARON" : "\nFALLARON " + failures + " PRUEBA(S)");
        System.exit(failures == 0 ? 0 : 1);
    }

    // ---------------------------------------------------------------- utilidades

    private static Window newWindow(String title, int x, int y) throws Exception {
        Window[] holder = new Window[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new Window(title);
            holder[0].setLocation(x, y);
        });
        return holder[0];
    }

    private static boolean at(Window w, int index, float x, float y) {
        for (Sprite s : w.getSceneSnapshot()) {
            if (s.getIndex() == index) return s.getX() == x && s.getY() == y;
        }
        return false;
    }

    /** Las dos ventanas tienen exactamente los mismos sprites, en el mismo orden de dibujo. */
    private static boolean sameScene(Window a, Window b) {
        List<Sprite> sa = a.getSceneSnapshot();
        List<Sprite> sb = b.getSceneSnapshot();
        return !sa.isEmpty() && sa.equals(sb);
    }

    /** Lee hasta el fin de la conexión; true si el servidor la cerró dentro del tiempo límite. */
    private static boolean drain(BufferedReader in) {
        try {
            while (in.readLine() != null) { /* descarta */ }
            return true;
        } catch (java.io.IOException e) {
            return false;   // timeout: no la cerró
        }
    }

    private static boolean waitUntil(BooleanSupplier condition, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) return true;
            Thread.sleep(20);
        }
        return condition.getAsBoolean();
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "  PASS  " : "  FAIL  ") + name);
        if (!ok) failures++;
    }
}

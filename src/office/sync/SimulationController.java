package office.sync;

import office.agents.AdminAgent;
import office.agents.ClientAgent;
import office.agents.DistributedBranchAgent;
import office.agents.ReceptionistAgent;
import office.agents.SellerAgent;
import office.agents.SupervisorAgent;
import office.graphics.DistributedGraphicsSession;
import office.graphics.OfficeScenePublisher;
import office.model.SimulationConfig;

/**
 * Orquesta el inicio, creacion de agentes, generacion gradual de clientes y detencion segura.
 * Puede ejecutarse en modo headless (sin interfaz grafica) o enlazado a una
 * {@link DistributedGraphicsSession} sobre base.Server / base.Client.
 */
public class SimulationController {
    private final OfficeContext context;
    private final DistributedGraphicsSession graphicsSession;
    private DistributedBranchAgent distributedAgent;
    private Thread clientSpawnerThread;

    public SimulationController(SimulationConfig config) {
        this(config, null);
    }

    public SimulationController(SimulationConfig config, DistributedGraphicsSession graphicsSession) {
        this.context = new OfficeContext(config);
        this.graphicsSession = graphicsSession;
        if (graphicsSession != null) {
            this.context.setGraphicsSession(graphicsSession);
        }
    }

    public OfficeContext getContext() {
        return context;
    }

    public DistributedGraphicsSession getGraphicsSession() {
        return graphicsSession;
    }

    public void start() {
        SimulationConfig cfg = context.getConfig();
        String site = cfg.getDistributedMode() == SimulationConfig.DistributedMode.MATRIZ_SERVIDOR
                ? "Matriz"
                : "Sucursal";

        context.log("Iniciando simulacion en sede: " + site
                + (graphicsSession != null ? " (Sprites :" + cfg.getPort() + ", Control :" + cfg.getControlPort() + ")" : ""));

        // 1. Agente distribuido de control/traslado (usa puerto auxiliar para no chocar con base.Server)
        String distId = site.equals("Matriz") ? "Dist-Matriz" : "Dist-Sucursal";
        distributedAgent = new DistributedBranchAgent(
                context, distId, cfg.getDistributedMode(), cfg.getHost(), cfg.getControlPort()
        );
        context.registerAgent(distributedAgent);
        distributedAgent.start();

        // 2. Empleados de la oficina
        for (int i = 1; i <= cfg.getReceptionistCount(); i++) {
            ReceptionistAgent r = new ReceptionistAgent(context, "R-" + i, site);
            context.registerAgent(r);
            r.start();
        }
        for (int i = 1; i <= cfg.getSellerCount(); i++) {
            SellerAgent s = new SellerAgent(context, "V-" + i, site);
            context.registerAgent(s);
            s.start();
        }
        for (int i = 1; i <= cfg.getSupervisorCount(); i++) {
            SupervisorAgent sup = new SupervisorAgent(context, "S-" + i, site);
            context.registerAgent(sup);
            sup.start();
        }
        for (int i = 1; i <= cfg.getAdminCount(); i++) {
            AdminAgent adm = new AdminAgent(context, "A-" + i, site);
            context.registerAgent(adm);
            adm.start();
        }

        // 3. Generador de clientes segun timer de llegada
        clientSpawnerThread = new Thread(() -> {
            try {
                for (int i = 0; i < cfg.getClientCount() && context.isRunning(); i++) {
                    context.checkPause();
                    spawnClient(site);
                    if (i < cfg.getClientCount() - 1) {
                        Thread.sleep(cfg.getClientArrivalIntervalMs());
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "Client-Spawner");
        clientSpawnerThread.setDaemon(true);
        clientSpawnerThread.start();
    }

    /**
     * Sincroniza la apariencia de las estaciones interactivas (impresora B2,
     * bandejas B4/B5/B6 y puerta de acceso a sucursal) desde la Matriz hacia
     * todas las pantallas conectadas.
     */
    public void syncDynamicSceneProps() {
        if (graphicsSession == null || !graphicsSession.isMatriz()) return;
        OfficeScenePublisher pub = graphicsSession.getScenePublisher();
        if (pub == null) return;

        boolean printerBusy = context.getB2Printer().getCurrentCount() > 0;
        boolean branchConnected = context.getConnectedBranches() > 0
                || graphicsSession.getConnectedClientsCount() > 0;

        pub.updateDynamicProps(
                printerBusy,
                context.getB4RequestTray().getCurrentCount(), context.getB4RequestTray().getConfig().getM(),
                context.getB5ReviewTray().getCurrentCount(), context.getB5ReviewTray().getConfig().getM(),
                context.getB6ResultTray().getCurrentCount(), context.getB6ResultTray().getConfig().getM(),
                branchConnected
        );
    }

    public void spawnClient(String site) {
        if (!context.isRunning()) return;
        int num = context.nextClientNumber();
        ClientAgent c = new ClientAgent(context, "C-" + num, site);
        context.registerAgent(c);
        c.start();
    }

    public void requestFirstSellerTransfer() {
        for (var agent : context.getAgents()) {
            if (agent instanceof SellerAgent seller && seller.isAlive()) {
                seller.requestTransfer();
                if (distributedAgent != null) {
                    distributedAgent.sendSellerTransfer(seller.getAgentId());
                }
                context.log("Solicitado traslado de " + seller.getAgentId() + " hacia otra sede.");
                return;
            }
        }
        context.log("No hay vendedores activos disponibles para trasladar.");
    }

    public void stop() {
        if (clientSpawnerThread != null) {
            clientSpawnerThread.interrupt();
        }
        context.stopAll();
        context.log("Simulacion detenida.");
    }
}

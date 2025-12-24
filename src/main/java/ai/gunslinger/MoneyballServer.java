package ai.gunslinger;

public class MoneyballServer {
    private final static String configFile = "moneyball-server.json";

    public static void main(String[] args) {
        new MoneyballServer();
    }

    public MoneyballServer() {
        Settings settings = new Settings(configFile);

        String logFile = settings.getLogfile();
        Tools.log("Logfile: " + logFile);

        // Start WebSocket server on port 8887
        int wsPort = 8887;
        LogWebSocketServer wsServer = new LogWebSocketServer(wsPort, logFile);
        wsServer.start();
        Tools.log("WebSocket server starting on ws://localhost:" + wsPort);

        // Keep the server running
        Runtime.getRuntime().addShutdownHook(new Thread(wsServer::shutdown));
    }
}
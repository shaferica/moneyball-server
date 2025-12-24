package ai.gunslinger;

import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;
import org.json.JSONObject;

import java.io.File;
import java.io.RandomAccessFile;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LogWebSocketServer extends WebSocketServer {
    private final String logFilePath;
    private volatile boolean running = true;
    private Thread tailThread;

    public LogWebSocketServer(int port, String logFilePath) {
        super(new InetSocketAddress(port));
        this.logFilePath = logFilePath;
    }

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        Tools.log("New connection: " + conn.getRemoteSocketAddress());

        // Send last 10 lines to the new client
        List<String> lastLines = getLastNLines(10);
        for (String line : lastLines) {
            conn.send(createLogMessage(line));
        }
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        Tools.log("Connection closed: " + conn.getRemoteSocketAddress());
    }

    @Override
    public void onMessage(WebSocket conn, String message) {
        // We don't expect messages from clients, but could handle commands here
    }

    @Override
    public void onError(WebSocket conn, Exception ex) {
        Tools.log("WebSocket error: " + ex.getMessage());
        ex.printStackTrace();
    }

    @Override
    public void onStart() {
        Tools.log("WebSocket server started on port " + getPort());
        startTailing();
    }

    private String createLogMessage(String line) {
        JSONObject log = new JSONObject();
        JSONObject logContent = new JSONObject();
        logContent.put("message", line);
        log.put("LOG", logContent);
        return log.toString();
    }

    private List<String> getLastNLines(int n) {
        List<String> lines = new ArrayList<>();
        File file = new File(logFilePath);

        if (!file.exists()) {
            return lines;
        }

        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            long fileLength = raf.length();
            if (fileLength == 0) {
                return lines;
            }

            StringBuilder sb = new StringBuilder();
            long pointer = fileLength - 1;

            // Read backwards to find last N lines
            while (pointer >= 0 && lines.size() < n) {
                raf.seek(pointer);
                char c = (char) raf.readByte();

                if (c == '\n') {
                    if (sb.length() > 0) {
                        lines.add(sb.reverse().toString());
                        sb = new StringBuilder();
                    }
                } else {
                    sb.append(c);
                }
                pointer--;
            }

            // Don't forget the first line if we reached the beginning
            if (sb.length() > 0) {
                lines.add(sb.reverse().toString());
            }

            Collections.reverse(lines);
        } catch (Exception e) {
            Tools.log("Error reading last lines: " + e.getMessage());
        }

        return lines;
    }

    private void startTailing() {
        tailThread = new Thread(() -> {
            File file = new File(logFilePath);
            long lastKnownPosition = file.exists() ? file.length() : 0;

            while (running) {
                try {
                    if (file.exists() && file.length() > lastKnownPosition) {
                        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
                            raf.seek(lastKnownPosition);
                            String line;
                            while ((line = raf.readLine()) != null) {
                                if (!line.isEmpty()) {
                                    broadcast(createLogMessage(line));
                                }
                            }
                            lastKnownPosition = raf.getFilePointer();
                        }
                    }
                    Thread.sleep(100); // Poll every 100ms
                } catch (Exception e) {
                    Tools.log("Error tailing log: " + e.getMessage());
                }
            }
        });
        tailThread.setDaemon(true);
        tailThread.start();
    }

    public void shutdown() {
        running = false;
        if (tailThread != null) {
            tailThread.interrupt();
        }
        try {
            stop();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

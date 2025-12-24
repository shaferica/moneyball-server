package ai.gunslinger;

import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;
import org.json.JSONObject;

import java.io.File;
import java.io.RandomAccessFile;
import java.net.InetSocketAddress;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LogWebSocketServer extends WebSocketServer {
    private final String logFilePath;
    private volatile boolean running = true;
    private Thread tailThread;

    private static final Pattern LOG_TIMESTAMP_PATTERN = Pattern.compile("^\\[(\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2})\\] (.*)$");
    private static final DateTimeFormatter LOG_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS");

    public LogWebSocketServer(int port, String logFilePath) {
        super(new InetSocketAddress(port));
        this.logFilePath = logFilePath;
    }

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        Tools.log("New connection: " + conn.getRemoteSocketAddress());

        // Send last 10 lines to the new client
        List<String> lastLines = getLastNLines(10);
        Tools.log("Sending " + lastLines.size() + " historical lines to new client");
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

        String message;
        String timestamp;

        Matcher matcher = LOG_TIMESTAMP_PATTERN.matcher(line);
        if (matcher.matches()) {
            String logTimestamp = matcher.group(1);
            message = matcher.group(2);
            try {
                LocalDateTime dateTime = LocalDateTime.parse(logTimestamp, LOG_DATE_FORMAT);
                timestamp = dateTime.format(ISO_FORMAT);
            } catch (Exception e) {
                timestamp = LocalDateTime.now().format(ISO_FORMAT);
            }
        } else {
            message = line;
            timestamp = LocalDateTime.now().format(ISO_FORMAT);
        }

        logContent.put("message", message);
        logContent.put("timestamp", timestamp);
        log.put("LOG", logContent);
        return log.toString();
    }

    private List<String> getLastNLines(int n) {
        List<String> lines = new ArrayList<>();
        File file = new File(logFilePath);

        if (!file.exists()) {
            Tools.log("Log file does not exist: " + logFilePath);
            return lines;
        }

        Tools.log("Reading last " + n + " lines from: " + logFilePath + " (size: " + file.length() + " bytes)");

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
            boolean fileExisted = file.exists();
            long lastKnownPosition = fileExisted ? file.length() : 0;

            Tools.log("Starting tail on: " + logFilePath);
            Tools.log("File exists: " + fileExisted + ", starting position: " + lastKnownPosition);

            while (running) {
                try {
                    boolean fileExists = file.exists();
                    long currentLength = fileExists ? file.length() : 0;

                    if (fileExists && currentLength > lastKnownPosition) {
                        Tools.log("File grew: " + lastKnownPosition + " -> " + currentLength + " bytes, reading new content");
                        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
                            raf.seek(lastKnownPosition);
                            String line;
                            int lineCount = 0;
                            while ((line = raf.readLine()) != null) {
                                if (!line.isEmpty()) {
                                    broadcast(createLogMessage(line));
                                    lineCount++;
                                }
                            }
                            lastKnownPosition = raf.getFilePointer();
                            Tools.log("Broadcasted " + lineCount + " new lines to " + getConnections().size() + " clients");
                        }
                    } else if (!fileExists && fileExisted) {
                        Tools.log("Log file was deleted, resetting position");
                        lastKnownPosition = 0;
                        fileExisted = false;
                    } else if (fileExists && !fileExisted) {
                        Tools.log("Log file was created");
                        fileExisted = true;
                        lastKnownPosition = 0;
                    }
                    Thread.sleep(100); // Poll every 100ms
                } catch (InterruptedException e) {
                    Tools.log("Tail thread interrupted");
                    break;
                } catch (Exception e) {
                    Tools.log("Error tailing log: " + e.getMessage());
                    e.printStackTrace();
                }
            }
            Tools.log("Tail thread stopped");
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

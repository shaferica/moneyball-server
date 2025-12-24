package ai.gunslinger;

import java.nio.file.Files;
import java.nio.file.Paths;
import org.json.JSONObject;

public class Settings {
    private String configFile, logFile;

    public Settings(String configFile) {
        this.configFile = configFile;
        loadConfiguration(configFile);
    }

    public String getConfigFile() {
        return configFile;
    }

    public String getLogfile() {
        return logFile;
    }

    private void loadConfiguration(String filePath) {
        try {
            String content = Files.readString(Paths.get(filePath));

            JSONObject json = new JSONObject(content);
            logFile = json.getString("log-file");

        } catch (Exception ex) {
            ex.printStackTrace();
            System.exit(1);
        }
    }
}

package ai.gunslinger;

import java.io.InputStream;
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
            InputStream is = getClass().getClassLoader().getResourceAsStream(filePath);
            if (is == null) {
                throw new RuntimeException("Could not find resource: " + filePath);
            }
            String content = new String(is.readAllBytes());

            JSONObject json = new JSONObject(content);
            logFile = json.getString("log-file");

        } catch (Exception ex) {
            ex.printStackTrace();
            System.exit(1);
        }
    }
}

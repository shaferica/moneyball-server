package ai.gunslinger;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
public class Tools {
    private final static String pushoverKey = "ubra763evf3vj4z6f9wy53y8bubuv5", pushoverToken = "au22fb494hua2kmzzd2ytwgphurma7";


    public static void log(String message) {
        final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        String timestamp = LocalDateTime.now().format(formatter);
        System.out.println("[" + timestamp + "] " + message);
    }

}

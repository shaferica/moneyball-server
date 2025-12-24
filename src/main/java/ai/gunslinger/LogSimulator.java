package ai.gunslinger;

import java.util.Random;
import java.util.UUID;

public class LogSimulator {
    private final static int max_random = 4000, min_random = 100;

    public static void main(String[] args) {
        new LogSimulator();
    }

    public LogSimulator() {

        Random random = new Random();
        while (true) {
            Tools.log("random-text-" + generateRandomHash());
            try {
                int randomNum = random.nextInt(max_random - min_random + 1) + min_random;
                Thread.sleep(randomNum); // sleeps for 250-4000ms randomly
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    public String generateRandomHash() {
        String hash = UUID.randomUUID().toString().replace("-", "") +
                      UUID.randomUUID().toString().replace("-", "") +
                      UUID.randomUUID().toString().replace("-", "") +
                      UUID.randomUUID().toString().replace("-", "");
        return hash.substring(0, 100);
    }
}

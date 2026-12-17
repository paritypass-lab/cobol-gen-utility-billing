package lab.paritypass.billing;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BillingApplication {
    public static void main(String[] args) throws IOException {
        if (args.length > 0) {
            switch (args[0]) {
                case "--adapter" -> {
                    DifferentialAdapter.run(System.in, System.out);
                    return;
                }
                case "BLRATE", "BLCLOSE" -> {
                    System.exit(runBatch(Batch.valueOf(args[0]), args));
                    return;
                }
                default -> { }
            }
        }
        SpringApplication.run(BillingApplication.class, args);
    }

    private static int runBatch(Batch batch, String[] args) {
        Map<String, String> env = System.getenv();
        if (args.length != 1 && args.length != 3) {
            System.err.println("Usage: java -jar utility-billing-1.0.0.jar " + batch + " [INPUT OUTPUT]");
            return 2;
        }
        Path input = Path.of(args.length == 3 ? args[1] : Batch.binding(env, batch.inputDd));
        Path output = Path.of(args.length == 3 ? args[2] : Batch.binding(env, batch.outputDd));
        Batch.Result result = batch.run(input, output);
        System.err.print(result.stderr());
        return result.returnCode();
    }
}

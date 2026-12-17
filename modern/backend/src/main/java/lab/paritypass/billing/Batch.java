package lab.paritypass.billing;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Map;

enum Batch {
    BLRATE("USAGEIN", "CHARGES", "USAGE-FILE", "CHARGE-FILE", Records.USAGE_WIDTH, Records.CHARGE_WIDTH),
    BLCLOSE("CHARGES", "BILLRPT", "CHARGE-FILE", "REPORT-FILE", Records.CHARGE_WIDTH, Records.REPORT_WIDTH);

    final String inputDd;
    final String outputDd;
    final int outputWidth;
    private final String inputFile;
    private final String outputFile;
    private final int inputWidth;

    Batch(String inputDd, String outputDd, String inputFile, String outputFile, int inputWidth, int outputWidth) {
        this.inputDd = inputDd;
        this.outputDd = outputDd;
        this.inputFile = inputFile;
        this.outputFile = outputFile;
        this.inputWidth = inputWidth;
        this.outputWidth = outputWidth;
    }

    @FunctionalInterface
    interface Open<T> {
        T open() throws IOException;
    }

    record Result(int returnCode, String stderr) {}

    Result run(Path input, Path output) {
        return run(() -> Files.newInputStream(input), () -> {
            if (Files.isDirectory(output)) {
                throw new AccessDeniedException(output.toString());
            }
            return Files.newOutputStream(output);
        });
    }

    Result run(Open<InputStream> source, Open<OutputStream> sink) {
        InputStream in;
        OutputStream out;
        try {
            in = source.open();
        } catch (IOException e) {
            return failure(inputDd, openStatus(e, true), false, false);
        }
        try {
            out = sink.open();
        } catch (IOException e) {
            closeQuietly(in);
            return failure(outputDd, openStatus(e, false), true, false);
        }
        try {
            Result result = process(in, out);
            if (result != null) {
                return result;
            }
            try {
                in.close();
            } catch (IOException e) {
                return failure(inputDd, "30", false, true);
            }
            try {
                out.close();
            } catch (IOException e) {
                return failure(outputDd, "30", false, false);
            }
            return new Result(0, "");
        } finally {
            closeQuietly(in);
            closeQuietly(out);
        }
    }

    private Result process(InputStream in, OutputStream out) {
        Billing.Totals totals = Billing.Totals.ZERO;
        while (true) {
            byte[] record;
            try {
                record = in.readNBytes(inputWidth);
            } catch (IOException e) {
                return failure(inputDd, "30", true, true);
            }
            if (record.length == 0) {
                break;
            }
            if (record.length != inputWidth) {
                return failure(inputDd, "04", true, true);
            }
            try {
                if (this == BLRATE) {
                    out.write(Records.writeCharge(Records.rate(record)));
                } else {
                    totals = totals.add(Records.readCharge(record));
                }
            } catch (IllegalArgumentException e) {
                return failure(inputDd, "04", true, true);
            } catch (IOException e) {
                return failure(outputDd, "30", true, true);
            }
        }
        if (this == BLCLOSE) {
            try {
                out.write(Records.writeReport(totals));
            } catch (IOException e) {
                return failure(outputDd, "30", true, true);
            }
        }
        return null;
    }

    static String binding(Map<String, String> env, String dd) {
        for (String key : new String[]{"DD_" + dd, "dd_" + dd, dd}) {
            String value = env.get(key);
            if (value != null && !value.isEmpty()) {
                return value;
            }
        }
        return dd;
    }

    private static String openStatus(IOException e, boolean input) {
        if (e instanceof NoSuchFileException && input) {
            return "35";
        }
        if (e instanceof AccessDeniedException) {
            return "37";
        }
        return "30";
    }

    private Result failure(String dd, String status, boolean inputOpen, boolean outputOpen) {
        return new Result(8, dd + " FILE STATUS " + status + "\n"
                + (outputOpen ? implicitClose(outputFile, outputDd) : "")
                + (inputOpen ? implicitClose(inputFile, inputDd) : ""));
    }

    private static String implicitClose(String file, String dd) {
        return "libcob: warning: implicit CLOSE of " + file + " ('" + dd + "')\n";
    }

    private static void closeQuietly(AutoCloseable stream) {
        try {
            stream.close();
        } catch (Exception ignored) {
            // The original COBOL file status takes precedence.
        }
    }
}

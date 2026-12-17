package lab.paritypass.billing;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

class BatchTest {
    @TempDir
    Path work;

    @Test
    void passesExactFixedWidthChargesFromRateToClose() throws Exception {
        Path usage = Files.writeString(work.resolve("usage.dat"), "A001+0001A002+0002A003-0003A004+0005");
        Path charges = work.resolve("charges.dat");
        Path report = work.resolve("report.dat");

        assertThat(Batch.BLRATE.run(usage, charges)).isEqualTo(new Batch.Result(0, ""));
        assertThat(Files.readString(charges)).isEqualTo(
                "A001+00000002+00000001A002+00000003+00000003A003-00000005-00000004A004+00000008+00000007");
        assertThat(Batch.BLCLOSE.run(charges, report)).isEqualTo(new Batch.Result(0, ""));
        assertThat(Files.readString(report)).isEqualTo("NET:+00000000.08+00000000.07");
    }

    @Test
    void missingInputDoesNotOpenOutput() throws Exception {
        Path charges = Files.writeString(work.resolve("charges.dat"), "leave intact");
        assertThat(Batch.BLRATE.run(work.resolve("missing"), charges))
                .isEqualTo(new Batch.Result(8, "USAGEIN FILE STATUS 35\n"));
        assertThat(Files.readString(charges)).isEqualTo("leave intact");
    }

    @Test
    void shortTrailingRecordPreservesOnlyChargesAlreadyWritten() throws Exception {
        Path usage = Files.writeString(work.resolve("usage.dat"), "A001+0001A002+000");
        Path charges = work.resolve("charges.dat");
        assertThat(Batch.BLRATE.run(usage, charges)).isEqualTo(new Batch.Result(8, """
                USAGEIN FILE STATUS 04
                libcob: warning: implicit CLOSE of CHARGE-FILE ('CHARGES')
                libcob: warning: implicit CLOSE of USAGE-FILE ('USAGEIN')
                """));
        assertThat(Files.readString(charges)).isEqualTo("A001+00000002+00000001");
    }

    @Test
    void emptyInputProducesAnEmptyChargeFileAndZeroTotals() throws Exception {
        Path usage = Files.createFile(work.resolve("usage.dat"));
        Path charges = work.resolve("charges.dat");
        Path report = work.resolve("report.dat");
        assertThat(Batch.BLRATE.run(usage, charges)).isEqualTo(new Batch.Result(0, ""));
        assertThat(Files.size(charges)).isZero();
        assertThat(Batch.BLCLOSE.run(charges, report)).isEqualTo(new Batch.Result(0, ""));
        assertThat(Files.readString(report)).isEqualTo("NET:+00000000.00+00000000.00");
    }
}

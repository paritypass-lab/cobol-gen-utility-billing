package lab.paritypass.billing;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BillingTest {
    @Test
    void roundsHalfAwayFromZeroAndTruncatesTowardZero() {
        assertThat(Billing.rate("A001", 1)).isEqualTo(charge("A001", "0.02", "0.01"));
        assertThat(Billing.rate("A003", -3)).isEqualTo(charge("A003", "-0.05", "-0.04"));
        assertThat(Billing.rate("A004", 5)).isEqualTo(charge("A004", "0.08", "0.07"));
        assertThat(Billing.rate("A005", -9999)).isEqualTo(charge("A005", "-149.99", "-149.98"));
    }

    @Test
    void sumsEachColumnIndependentlyWithoutRoundingAgain() {
        assertThat(Billing.close(List.of(Billing.rate("A001", 1), Billing.rate("A002", 2),
                Billing.rate("A003", -3), Billing.rate("A004", 5))))
                .isEqualTo(new Billing.Totals(new BigDecimal("0.08"), new BigDecimal("0.07")));
    }

    @Test
    void truncatesHighDigitsInTheComp3AccumulatorPerAdd() {
        Billing.Totals nearLimit = new Billing.Totals(new BigDecimal("99999999.99"),
                new BigDecimal("-99999999.99"));
        assertThat(nearLimit.add(charge("A001", "0.02", "-0.02")))
                .isEqualTo(new Billing.Totals(new BigDecimal("0.01"), new BigDecimal("-0.01")));
    }

    private static Billing.Charge charge(String id, String rounded, String truncated) {
        return new Billing.Charge(id, new BigDecimal(rounded), new BigDecimal(truncated));
    }
}

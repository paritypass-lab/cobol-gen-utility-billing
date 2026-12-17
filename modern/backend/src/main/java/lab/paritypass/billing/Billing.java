package lab.paritypass.billing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

final class Billing {
    private static final BigDecimal RATE = new BigDecimal("0.015");
    private static final BigDecimal EXACT_LIMIT = new BigDecimal("1000000");
    private static final BigDecimal NET_LIMIT = new BigDecimal("100000000");

    record Charge(String accountId, BigDecimal rounded, BigDecimal truncated) {}

    record Totals(BigDecimal rounded, BigDecimal truncated) {
        static final Totals ZERO = new Totals(new BigDecimal("0.00"), new BigDecimal("0.00"));

        Totals add(Charge charge) {
            return new Totals(rounded.add(charge.rounded()).remainder(NET_LIMIT),
                    truncated.add(charge.truncated()).remainder(NET_LIMIT));
        }
    }

    static Charge rate(String accountId, int kwh) {
        BigDecimal exact = RATE.multiply(BigDecimal.valueOf(kwh))
                .setScale(3, RoundingMode.DOWN).remainder(EXACT_LIMIT);
        return new Charge(accountId, exact.setScale(2, RoundingMode.HALF_UP),
                exact.setScale(2, RoundingMode.DOWN));
    }

    static Totals close(List<Charge> charges) {
        Totals totals = Totals.ZERO;
        for (Charge charge : charges) {
            totals = totals.add(charge);
        }
        return totals;
    }

    private Billing() {}
}

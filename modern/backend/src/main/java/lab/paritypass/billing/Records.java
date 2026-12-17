package lab.paritypass.billing;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

final class Records {
    static final int USAGE_WIDTH = 9;
    static final int CHARGE_WIDTH = 22;
    static final int REPORT_WIDTH = 28;

    static Billing.Charge rate(byte[] usage) {
        return Billing.rate(new String(usage, 0, 4, StandardCharsets.ISO_8859_1),
                readSigned(usage, 4, 4));
    }

    static Billing.Charge readCharge(byte[] charge) {
        return new Billing.Charge(new String(charge, 0, 4, StandardCharsets.ISO_8859_1),
                BigDecimal.valueOf(readSigned(charge, 4, 8), 2),
                BigDecimal.valueOf(readSigned(charge, 13, 8), 2));
    }

    static byte[] writeCharge(Billing.Charge charge) {
        return (charge.accountId() + signed(charge.rounded(), 8) + signed(charge.truncated(), 8))
                .getBytes(StandardCharsets.ISO_8859_1);
    }

    static byte[] writeReport(Billing.Totals totals) {
        return ("NET:" + edited(totals.rounded()) + edited(totals.truncated()))
                .getBytes(StandardCharsets.US_ASCII);
    }

    private static int readSigned(byte[] bytes, int offset, int digits) {
        int value = 0;
        for (int i = offset + 1; i <= offset + digits; i++) {
            int digit = bytes[i] - '0';
            if (digit < 0 || digit > 9) {
                throw new IllegalArgumentException("Invalid numeric DISPLAY digit");
            }
            value = value * 10 + digit;
        }
        return bytes[offset] == '-' ? -value : value;
    }

    private static String edited(BigDecimal amount) {
        String digits = signed(amount, 10);
        return digits.substring(0, 9) + "." + digits.substring(9);
    }

    private static String signed(BigDecimal amount, int width) {
        String digits = amount.movePointRight(2).abs().toBigIntegerExact().toString();
        return (amount.signum() < 0 ? "-" : "+") + "0".repeat(width - digits.length()) + digits;
    }

    private Records() {}
}

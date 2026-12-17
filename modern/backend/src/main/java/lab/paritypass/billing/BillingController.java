package lab.paritypass.billing;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class BillingController {
    record Usage(@NotNull @Pattern(regexp = "[ -~]{4}") String accountId,
                 @NotNull @Min(-9999) @Max(9999) Integer kwh) {}
    record Rated(@NotNull @Pattern(regexp = "[ -~]{4}") String accountId,
                 @NotNull @Digits(integer = 6, fraction = 2) BigDecimal rounded,
                 @NotNull @Digits(integer = 6, fraction = 2) BigDecimal truncated) {
        Billing.Charge toCharge() {
            return new Billing.Charge(accountId, rounded.setScale(2, RoundingMode.UNNECESSARY),
                    truncated.setScale(2, RoundingMode.UNNECESSARY));
        }
    }

    record RateRequest(@NotNull List<@NotNull @Valid Usage> usage) {}
    record CloseRequest(List<@NotNull @Valid Usage> usage, List<@NotNull @Valid Rated> charges) {}
    record Result(int returnCode, List<Billing.Charge> lineItems, Billing.Totals totals) {}

    @PostMapping("/api/billing/rate")
    Result rate(@Valid @RequestBody RateRequest request) {
        return new Result(0, rateRows(request.usage()), null);
    }

    @PostMapping("/api/billing/close")
    Result close(@Valid @RequestBody CloseRequest request) {
        if ((request.usage() == null) == (request.charges() == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide exactly one of usage or charges");
        }
        List<Billing.Charge> charges = request.usage() != null ? rateRows(request.usage())
                : request.charges().stream().map(Rated::toCharge).toList();
        return new Result(0, charges, Billing.close(charges));
    }

    @GetMapping("/api/health")
    Map<String, String> health() {
        return Map.of("status", "UP");
    }

    @GetMapping(value = "/api/billing/parity", produces = MediaType.APPLICATION_JSON_VALUE)
    Resource parity() {
        return new ClassPathResource("parity-status.json");
    }

    private static List<Billing.Charge> rateRows(List<Usage> usage) {
        return usage.stream().map(row -> Billing.rate(row.accountId(), row.kwh())).toList();
    }
}

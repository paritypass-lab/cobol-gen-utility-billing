package lab.paritypass.billing;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BillingApiTest {
    @Autowired
    MockMvc http;

    @Test
    void rateReturnsIndividualRoundedAndTruncatedAmounts() throws Exception {
        http.perform(post("/api/billing/rate").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usage":[{"accountId":"A001","kwh":1},{"accountId":"A003","kwh":-3}]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.returnCode").value(0))
                .andExpect(jsonPath("$.lineItems[0].accountId").value("A001"))
                .andExpect(jsonPath("$.lineItems[0].rounded").value(0.02))
                .andExpect(jsonPath("$.lineItems[1].truncated").value(-0.04))
                .andExpect(jsonPath("$.totals").doesNotExist());
    }

    @Test
    void closeRatesThenNetsUsage() throws Exception {
        http.perform(post("/api/billing/close").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usage":[{"accountId":"A001","kwh":1},{"accountId":"A003","kwh":-3}]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.returnCode").value(0))
                .andExpect(jsonPath("$.totals.rounded").value(-0.03))
                .andExpect(jsonPath("$.totals.truncated").value(-0.03));
    }

    @Test
    void closeAlsoAcceptsAlreadyRatedCharges() throws Exception {
        http.perform(post("/api/billing/close").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"charges":[{"accountId":"A001","rounded":0.02,"truncated":0.01}]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.rounded").value(0.02))
                .andExpect(jsonPath("$.totals.truncated").value(0.01));
    }

    @Test
    void rejectsInvalidRecordsAndAmbiguousClose() throws Exception {
        http.perform(post("/api/billing/rate").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usage":[{"accountId":"ABC","kwh":10000}]}
                                """))
                .andExpect(status().isBadRequest());
        http.perform(post("/api/billing/rate").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usage":[{"accountId":"A001","kwh":0.5}]}
                                """))
                .andExpect(status().isBadRequest());
        http.perform(post("/api/billing/close").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usage":[],"charges":[]}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void servesHealthAndDifferentialEvidence() throws Exception {
        http.perform(get("/api/health"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        http.perform(get("/api/billing/parity"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.suite").value("Parity Pass Differential Test Suite"));
    }
}

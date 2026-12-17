# Utility billing migration

## Architecture

- **Spring Boot 3 / Java 17** in `backend/`. The API and command-line modes share the same calculation code. BLRATE multiplies signed kWh by the exact decimal rate `0.015` at scale 3, then produces separate cent amounts with `HALF_UP` (ties away from zero) and `DOWN` (toward zero). BLCLOSE sums the two columns independently at scale 2, retaining only the digits that fit in each signed `S9(8)V99 COMP-3` accumulator after each addition.
- **Batch compatibility:** fixed-width, newline-free usage (9 bytes), charges (22 bytes), and report (28 bytes). Input is opened before output; an empty input is a successful EOF, not a file error. Batch failures use the legacy business return code and file-status diagnostic. The COBOL source and copybook specify the layouts and arithmetic; the committed ledger, specs, and summary distinguish confirmed I/O from open native replay gaps.
- **React / TypeScript / Vite** in `frontend/`. Operators can paste fixed-width usage and run either action, inspect rounded and truncated account amounts and close totals, see the business return code, and view the recorded public differential result. The status is evidence from this migration run, not a live test or holdout result.

## Run locally

```sh
# From the repository root
(cd modern/backend && mvn test)
(cd modern/backend && mvn -DskipTests package)
java -jar modern/backend/target/utility-billing-1.0.0.jar
# In a second terminal
cd modern/frontend
npm ci
npm run build
npm run dev
```

Vite proxies `/api` to `http://localhost:8080` by default. For a deployment, serve `frontend/dist` and route `/api` to the backend on the same origin.

| Endpoint | Request and result |
| --- | --- |
| `POST /api/billing/rate` | `{"usage":[{"accountId":"A001","kwh":1}]}` → `returnCode`, `lineItems`, and `totals: null` |
| `POST /api/billing/close` | The same usage payload, or `{"charges":[{"accountId":"A001","rounded":0.02,"truncated":0.01}]}` → `returnCode`, `lineItems`, and both net totals |
| `GET /api/health` | `{"status":"UP"}` |
| `GET /api/billing/parity` | Recorded public suite totals |

The standalone CLI runs each batch step on files. Supply both paths as shown, or omit both and bind the legacy DDs in the environment (`DD_USAGEIN`, `DD_CHARGES`, `DD_BILLRPT`).

```sh
jar=modern/backend/target/utility-billing-1.0.0.jar
tr -d '\n' < fixtures/usage.txt > usage.dat
java -jar "$jar" BLRATE usage.dat charges.dat
java -jar "$jar" BLCLOSE charges.dat report.dat
```

## Step A — Parity Pass Differential Test Suite

```sh
bash modern/verify-differential.sh /path/to/ParityPass
```

The runner uses ParityPass revision `e62da4117947360f9ab5baf095c8d734df9a1460` and the committed SQLite oracle and fixture JSON. It launches `java -jar /absolute/path/to/utility-billing-1.0.0.jar --adapter` for each case. The adapter accepts one Parity Pass v1 JSON request on stdin and returns one v1 JSON response on stdout, with the business return code and exact file, record, and stderr bytes. It does not consult the legacy oracle.

| Run | BLRATE | BLCLOSE | Total |
| --- | ---: | ---: | ---: |
| Baseline migration | 4/4 | 4/4 | **8 passed, 0 failed (100%)** |
| Intentional BLCLOSE EOF regression | 4/4 | 1/4 | **5 passed, 3 failed (62.5%)** |
| After reverting the regression | 4/4 | 4/4 | **8 passed, 0 failed (100%)** |

The temporary regression treated BLCLOSE read status `10` (normal EOF) as a file error instead of writing the totals. The suite exited 1 and detected differences in the business return code, stderr, and report bytes. The mutation is not part of the migration.

The public suite's confirmed cases cover empty input and input-open error scenarios for each program independently. They do **not** prove numeric rounding or the two-step handoff. The Java tests cover signed ties, truncation, accumulator width, REST requests, file errors, and the fixed-width handoff. Both output files from the public sample also matched an unmodified native GnuCOBOL run byte for byte.

## Step B — Blind holdout

Pending. The holdout has not been accessed; scoring must run only after the completed migration and passing Step A are committed.

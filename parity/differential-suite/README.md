# Old-vs-New Differential Test Suite

`fixtures.json` supplies the exact lowered inputs for each confirmed witness.
`ledger.json` and `ledger.sqlite` contain the legacy RecordedIO used as the oracle.
The replay gaps listed in [the summary](../SUMMARY.md) are not test cases.

From the ParityPass checkout, run this with its Python environment active and
substitute absolute paths for the bundle and your replacement adapter:

```sh
for program in BLCLOSE BLRATE; do
  python -m replay.differential \
    --ledger /path/to/parity/differential-suite/ledger.sqlite \
    --fixtures /path/to/parity/differential-suite/fixtures.json \
    --program "$program" -- /path/to/replacement-adapter || exit
done
```

The adapter receives one v1 request on stdin with the program, witness ID,
and lowered inputs. It returns one v1 JSON response on stdout with the
business return code, exact file and record bytes, stdout/stderr, and any
other captured I/O. See the ParityPass `mcp-server/README.md` target protocol.
The runner isolates each witness and exits nonzero on a mismatch.
These cases cover each program independently, not the two-step handoff.

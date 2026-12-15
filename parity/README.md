# Parity Pass evidence

Generated with ParityPass revision `e62da4117947360f9ab5baf095c8d734df9a1460`
and GnuCOBOL 3.1.2.0. From that ParityPass checkout with its environment
activated, set `project` to the absolute path of this repository and run:

```sh
python -m replay.ledger "$project"/src/*.cbl --include "$project/copy" \
  --base-dir "$project" --output "$project/parity"
```

`ledger.json` and `ledger.sqlite` represent the same scenario ledger.
`fixtures.json` contains replay inputs for confirmed witnesses; the
local holdout and its expected outputs are not inputs to this export.

## Replay result

8 confirmed, 4 lowering gaps, 0 spurious. Both programs have a witness
whose requested output OPEN status 39 has no local fixture. Both also
have a witness expecting a successful fixed-record READ (00) that
instead gets a record length mismatch (04). The bundle analyzes and
replays each program independently; it does not certify the full
two-step handoff. The local holdout verifier exercises that handoff.

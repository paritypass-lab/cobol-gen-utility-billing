# Utility billing close

Rates a utility's monthly meter usage and writes the cycle's net charges in
a second batch step. Built by Arcane Tuskers for Parity Pass Lab.

Run `bash run.sh [sample|empty|missing] [output-directory]` with GnuCOBOL
3.1.2.0 (Ubuntu package `gnucobol3=3.1.2-5`, IBM compatibility mode).
The default output directory is `build/`. Sample input is human-readable:
each line is a four-character account and signed four-digit kWh amount.
The runner strips newlines to create fixed records. `charges.dat` is the
22-byte-per-record handoff; `report.dat` contains a 28-byte totals record.
`jcl/` shows the equivalent z/OS batch structure (reference only).

Maintainers can run `bash holdout/check.sh` against independently derived
expected bytes. Omit `holdout/` from agent trial workspaces.

Licensed under [Apache-2.0](LICENSE).

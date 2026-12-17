# Business-rule specs

The per-program JSON files contain rules drafted by live SubQ Savant, checked
against exact decision locations in the cited native witness traces, and
accepted by live SubQ Snap at the harness’s 0.90 threshold. These rules
describe the cited scenarios, not untested behavior or a complete billing
specification. Each file binds its citations to the source and ledger hashes.

[`subq-audit.json`](subq-audit.json) records HTTP-attempt counts by stage
and distinguishes Snap rejections from any exclusions during evidence review.
`spec-BLRATE-subset` refers to the unchanged citation-valid rules from
the second live Savant draft, submitted to Snap after the harness rejected
the complete draft. It made no additional Savant call.

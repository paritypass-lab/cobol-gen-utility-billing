# Parity Pass — Run 01

Analyzed `BLCLOSE` and `BLRATE` from this repository’s COBOL source and
copybook with ParityPass `e62da4117947360f9ab5baf095c8d734df9a1460` and
GnuCOBOL 3.1.2.0. No holdout code, fixtures, or expected outputs were used.

| Metric | Observed |
| --- | ---: |
| Programs analyzed | 2 |
| Decisions | 6 |
| CFG-reachable branch outcomes | 12 |
| Phase 1 SMT | 4 SAT, 8 UNKNOWN |
| Phase 2 single-path DSE | 8 SAT of 8 unresolved targets |
| Witness-generation solver queries / positive-arity UFs | 60 / 0 |
| Reachable recall (distinct natively confirmed targets / CFG-reachable outcomes) | 8/12 (66.67%) |
| Native confirmations (confirmed / in-scope replay witnesses) | 8/12 (66.67%) |
| Spurious replays | 0 |
| Open gaps | 4 lowering gaps; 0 timeouts; 0 out of scope |

AST/CFG and relational DAGs were built for both programs. All 6 partition
certificates were exhaustive and disjoint; no dead paragraphs were found.
Repeated runs produced byte-identical JSON and SQLite ledgers and fixture
sidecars. All 8 exported differential cases matched an independent run of the
unmodified legacy executables. No replacement implementation was supplied;
the tests cover each program independently, not the two-step handoff.

## Open native replay gaps

| Target | Source operation | Observed obstacle |
| --- | --- | --- |
| `BLCLOSE:D0001/then` | `src/BLCLOSE.cbl:48`, READ CHARGE-FILE | Witness requires status `00`; GnuCOBOL returned `04` (record length mismatch). |
| `BLCLOSE:D0003/then` | `src/BLCLOSE.cbl:29`, OPEN REPORT-FILE | No verified local fixture produces requested output OPEN status `39`. |
| `BLRATE:D0001/then` | `src/BLRATE.cbl:47`, READ USAGE-FILE | Witness requires status `00`; GnuCOBOL returned `04` (record length mismatch). |
| `BLRATE:D0003/then` | `src/BLRATE.cbl:28`, OPEN CHARGE-FILE | No verified local fixture produces requested output OPEN status `39`. |

## Live SubQ

| Stage | Snap decision-model calls | Savant LLM calls |
| --- | ---: | ---: |
| Replay gap triage | 4 | 2 |
| Business-rule drafting and gating | 2 | 3 |
| **Total HTTP attempts** | **6** | **5** |

Live triage produced no natively verified fixture repair. Snap rejected
**0 rules** at the 0.90 threshold. The deterministic citation check rejected
both complete `BLRATE` drafts before Snap; the two citation-valid rules
from the second draft passed Snap. One Snap-passed `BLCLOSE` rule was
excluded after native evidence showed that its zero-total claim needed a
narrower condition. The committed specs contain **4 `BLCLOSE` rules** and
**2 `BLRATE` rules**. See [the audit](specs/subq-audit.json) for the call
breakdown and the excluded rule.

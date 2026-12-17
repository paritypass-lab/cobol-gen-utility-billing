#!/usr/bin/env bash
set -euo pipefail

if (( $# < 1 || $# > 2 )); then
  echo "Usage: bash modern/verify-differential.sh PARITYPASS_CHECKOUT [BILLING_JAR]" >&2
  exit 2
fi

modern=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
paritypass=$(cd -- "$1" && pwd)
jar=$(realpath -- "${2:-$modern/backend/target/utility-billing-1.0.0.jar}")
bundle="$modern/../parity/differential-suite"
python=${PYTHON:-"$paritypass/.venv/bin/python"}

if [[ ! -f "$jar" ]]; then
  echo "Build the Spring Boot JAR before running the differential suite: $jar" >&2
  exit 2
fi

cd -- "$paritypass"
result=0
for program in BLRATE BLCLOSE; do
  "$python" -m replay.differential --ledger "$bundle/ledger.sqlite" \
    --fixtures "$bundle/fixtures.json" --program "$program" -- java -jar "$jar" --adapter || result=1
done
exit "$result"

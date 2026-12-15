#!/usr/bin/env bash
set -euo pipefail
root=$(cd -- "$(dirname -- "$0")" && pwd)
case ${1:-sample} in
  sample|empty|missing) mode=${1:-sample} ;;
  *) echo 'Usage: bash run.sh [sample|empty|missing] [output-directory]' >&2; exit 2 ;;
esac
work=${2:-"$root/build"}
mkdir -p -- "$work"
cd -- "$work"
case $mode in
  sample) input="$PWD/usage.dat"; tr -d '\n' < "$root/fixtures/usage.txt" > "$input" ;;
  empty) input=/dev/null ;;
  missing) input="$PWD/nonexistent/usage.dat" ;;
esac
for program in BLRATE BLCLOSE; do
  cobc -x -std=ibm -fixed -Wall -Werror -I "$root/copy" \
    -o "$program" "$root/src/$program.cbl"
done
export DD_USAGEIN=$input DD_CHARGES="$PWD/charges.dat" DD_BILLRPT="$PWD/report.dat"
./BLRATE
./BLCLOSE

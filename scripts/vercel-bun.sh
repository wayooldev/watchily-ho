#!/usr/bin/env bash
set -euo pipefail

PIN="1.5.0"

host="unavailable"
if command -v bun >/dev/null 2>&1; then
  host="$(bun --version || true)"
fi
echo "vercel-bun: host bun ${host}, pin ${PIN}"

if [[ "${host}" == "${PIN}" ]]; then
  BUN=(bun)
else
  DIR="${TMPDIR:-/tmp}/watchily-bun-${PIN}"
  mkdir -p "${DIR}"
  if [[ ! -x "${DIR}/node_modules/.bin/bun" ]]; then
    echo "vercel-bun: installing bun@${PIN} with npm into ${DIR}"
    npm install --no-save --no-audit --no-fund --prefix "${DIR}" "bun@${PIN}"
  fi
  BUN=("${DIR}/node_modules/.bin/bun")
fi

ver="$("${BUN[@]}" --version)"
echo "vercel-bun: using bun ${ver}"
if [[ "${ver}" != "${PIN}" ]]; then
  echo "vercel-bun: expected bun ${PIN}, got ${ver}" >&2
  exit 1
fi

exec "${BUN[@]}" "$@"

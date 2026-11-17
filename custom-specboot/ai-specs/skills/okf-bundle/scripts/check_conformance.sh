#!/usr/bin/env bash
# check_conformance.sh — executable form of the OKF conformance checklist.
#
# NORMATIVE SOURCE: docs/knowledge-format.md §6 defines these checks; this script
# only executes them. If the two ever disagree, the document is right and this
# script has a bug. Keep them paired when either changes.
#
#   Check 1 — no [[wikilinks]] anywhere in the bundle           (§5)
#   Check 2 — no residual relative links to bundle documents    (§5)
#   Check 3 — every non-reserved .md has parseable frontmatter
#             with a non-empty `type`                            (§3)
#
# Usage:  check_conformance.sh <bundle-root>
# Exit:   0 conformant · 1 violations found · 2 cannot run (bad arguments, or a
#         root with no .md files at all — almost always the wrong path, and an
#         empty result must never be read as PASS)
#
# Dependency-free: bash + find/grep/awk only. Check 2 is written in awk rather
# than the document's `grep -rnP` one-liner so the script does not require a
# PCRE-capable grep; the matching semantics are the same — an internal `.md`
# link target that does not start with `/`, `http://`, `https://` or `#`.

set -euo pipefail

root="${1:-}"
if [ -z "$root" ]; then
    echo "usage: check_conformance.sh <bundle-root>" >&2
    exit 2
fi
if [ ! -d "$root" ]; then
    echo "check_conformance: not a directory: $root" >&2
    exit 2
fi

cd "$root"
echo "── OKF conformance checklist (docs/knowledge-format.md §6)"
echo "  bundle root: $PWD"

# Bundle documents. .git is pruned: its contents are not bundle documents.
md_files=()
while IFS= read -r -d '' f; do
    md_files+=("$f")
done < <(find . -path ./.git -prune -o -name '*.md' -print0)

if [ "${#md_files[@]}" -eq 0 ]; then
    echo "  no .md files found under $PWD — nothing to check" >&2
    exit 2
fi
echo "  documents: ${#md_files[@]}"

failed=0

# ── Check 1 — no [[wikilinks]] ───────────────────────────────────────────────
echo ""
echo "[1/3] wikilinks — no [[...]] anywhere in the bundle"
hits="$(grep -rn --include='*.md' --exclude-dir=.git -F '[[' . || true)"
if [ -n "$hits" ]; then
    echo "$hits" | sed 's/^/      /'
    echo "  FAIL — prohibited [[wikilinks]] found (§5)"
    failed=1
else
    echo "  ok"
fi

# ── Check 2 — no residual relative links to bundle documents ─────────────────
echo ""
echo "[2/3] link form — internal .md links must be absolute bundle-relative (start with /)"
hits="$(awk '
    {
        line = $0
        while ((i = index(line, "](")) > 0) {
            rest = substr(line, i + 2)
            j = index(rest, ")")
            if (j == 0) break
            target = substr(rest, 1, j - 1)
            line = substr(rest, j + 1)
            if (target ~ /\.md$/ && target !~ /^\// && target !~ /^https?:\/\// && target !~ /^#/)
                print FILENAME ":" FNR ": ](" target ")"
        }
    }
' "${md_files[@]}" || true)"
if [ -n "$hits" ]; then
    echo "$hits" | sed 's/^/      /'
    echo "  FAIL — relative links to bundle documents found (§5)"
    failed=1
else
    echo "  ok"
fi

# ── Check 3 — frontmatter with a non-empty type ──────────────────────────────
echo ""
echo "[3/3] frontmatter — every non-reserved .md has parseable frontmatter with a non-empty type"
hits=""
for f in "${md_files[@]}"; do
    case "$(basename "$f")" in index.md|log.md) continue ;; esac
    if [ "$(head -1 "$f")" != "---" ]; then
        hits="$hits
MISSING FRONTMATTER: $f"
    elif ! awk '/^---$/{c++; next} c==1' "$f" | grep -q '^type:[[:space:]]*[^[:space:]]'; then
        hits="$hits
MISSING OR EMPTY type: $f"
    fi
done
hits="${hits#$'\n'}"
if [ -n "$hits" ]; then
    echo "$hits" | sed 's/^/      /'
    echo "  FAIL — frontmatter contract violated (§3)"
    failed=1
else
    echo "  ok"
fi

echo ""
if [ "$failed" -eq 0 ]; then
    echo "OKF conformance: PASS — all three checks clean"
    exit 0
fi
echo "OKF conformance: FAIL — fix the files listed above before treating the bundle as conformant"
exit 1

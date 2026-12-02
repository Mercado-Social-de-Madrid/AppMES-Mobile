#!/usr/bin/env bash
# setup.sh — recreate the custom-specboot symlink structure in the workspace
#
# Run from the workspace root (where your project repos live):
#   bash custom-specboot/setup.sh
#
# Safe to re-run: updates stale symlinks, skips correct ones, warns on conflicts.
# Never overwrites regular files.

set -euo pipefail

# ── Resolve paths ────────────────────────────────────────────────────────────

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
WORKSPACE_ROOT="$(dirname "$SCRIPT_DIR")"
HARNESS_DIR="$SCRIPT_DIR"
HARNESS_NAME="$(basename "$SCRIPT_DIR")"  # e.g. "custom-specboot" — used for symlink targets

CLAUDE_DIR="$WORKSPACE_ROOT/.claude"
CLAUDE_SKILLS_DIR="$CLAUDE_DIR/skills"
CURSOR_DIR="$WORKSPACE_ROOT/.cursor"
CURSOR_SKILLS_DIR="$CURSOR_DIR/skills"
OPENCODE_DIR="$WORKSPACE_ROOT/.opencode"
OPENCODE_SKILLS_DIR="$OPENCODE_DIR/skills"
KILOCODE_SKILLS_DIR="$WORKSPACE_ROOT/.kilocode/skills"
LEGACY_AGENT_DIR="$WORKSPACE_ROOT/.agent"
SHARED_AGENTS_SKILLS_DIR="$WORKSPACE_ROOT/.agents/skills"

PASS=0; SKIP=0; CLEANED=0; WARN=0

# ── Helpers ──────────────────────────────────────────────────────────────────

make_symlink() {
    local link="$1"
    local rel_target="$2"   # relative path string for ln -s

    if [ -L "$link" ]; then
        current="$(readlink "$link")"
        if [ "$current" = "$rel_target" ]; then
            echo "  ✓  $(basename "$link") (already correct)"
            ((SKIP++)) || true
            return
        else
            echo "  ↻  $(basename "$link") (updating: $current → $rel_target)"
            rm "$link"
        fi
    elif [ -e "$link" ]; then
        echo "  ✗  $(basename "$link") — CONFLICT: regular file/dir exists at $link, skipping"
        ((WARN++)) || true
        return
    fi

    ln -s "$rel_target" "$link"
    echo "  +  $(basename "$link") → $rel_target"
    ((PASS++)) || true
}

# Link an agent entry point (e.g. CLAUDE.md). Brownfield-safe: if a REAL file
# already exists (project's own CLAUDE.md), never overwrite it — instead append
# the @import line (idempotent) so the harness guide loads alongside the
# project's. A warning alone proved easy to miss during init/update.
#
# Optional third argument: a plain-language line to append instead of the
# @import. AGENTS.md readers (OpenCode, Codex, …) are not known to expand
# @imports, so for AGENTS.md the line itself tells the agent where the harness
# guide is. Either way, the file counts as already wired when it mentions the
# harness entry point anywhere — so a line the user moved is respected.
link_entrypoint() {
    local link="$1"        # e.g. <workspace>/CLAUDE.md
    local rel_target="$2"  # e.g. custom-specboot/CLAUDE.md
    local line="${3:-@$rel_target}"
    local kind="import" verb="imports" detect="@$rel_target"
    if [ -n "${3:-}" ]; then
        kind="pointer"; verb="points to"; detect="$rel_target"
    fi

    if [ -L "$link" ] || [ ! -e "$link" ]; then
        make_symlink "$link" "$rel_target"
        return
    fi

    # A real (non-symlink) file exists → keep it, but ensure it references the harness.
    if grep -qF "$detect" "$link" 2>/dev/null; then
        echo "  ✓  $(basename "$link") already $verb the harness ($detect)"
        ((SKIP++)) || true
    else
        printf '\n<!-- custom-specboot SDD harness (line appended by setup.sh; safe to move, do not remove) -->\n%s\n' "$line" >> "$link"
        echo "  +  $(basename "$link") kept; appended harness $kind ($detect)"
        ((PASS++)) || true
    fi
}

# Remove symlinks in <dir> whose targets no longer exist — the skills a later
# harness version dropped. Anything that is not a dangling symlink is left
# alone, so the real directories `openspec init` installs alongside ours
# (openspec-*) survive untouched.
#
# The glob must be "$dir"/* and not "$dir"/*/: a dangling symlink is not a
# directory, so the trailing slash excluded exactly the entries this function
# exists to remove, and nothing was ever cleaned.
cleanup_stale_symlinks() {
    local dir="$1"
    [ -d "$dir" ] || return 0
    for entry in "$dir"/*; do
        if [ -L "$entry" ] && ! [ -e "$entry" ]; then
            echo "  🗑  $(basename "$entry") (stale symlink removed)"
            rm "$entry"
            ((CLEANED++)) || true
        fi
    done
}

sync_skills() {
    local skills_dir="$1"   # destination: .claude/skills or .cursor/skills
    local rel_prefix="$2"   # relative prefix from skills_dir to harness

    mkdir -p "$skills_dir"
    for skill_path in "$HARNESS_DIR/ai-specs/skills"/*/; do
        skill_name="$(basename "$skill_path")"
        make_symlink \
            "$skills_dir/$skill_name" \
            "${rel_prefix}/ai-specs/skills/$skill_name"
    done
}

# ── 1. CLAUDE.md at workspace root ───────────────────────────────────────────

echo ""
echo "── CLAUDE.md"
link_entrypoint \
    "$WORKSPACE_ROOT/CLAUDE.md" \
    "${HARNESS_NAME}/CLAUDE.md"

# ── 1b. AGENTS.md at workspace root ──────────────────────────────────────────
#
# OpenCode reads only AGENTS.md as project instructions (no CLAUDE.md
# fallback), and Codex and other agents read it too. In a brownfield project
# the appended line is a plain-language pointer, not an @import (see
# link_entrypoint).

echo ""
echo "── AGENTS.md"
link_entrypoint \
    "$WORKSPACE_ROOT/AGENTS.md" \
    "${HARNESS_NAME}/AGENTS.md" \
    "Before any task, read \`${HARNESS_NAME}/AGENTS.md\`: it carries the guide to the spec-driven development (SDD) harness this workspace uses."

# ── 2. openspec/ at workspace root ───────────────────────────────────────────

echo ""
echo "── openspec"
make_symlink \
    "$WORKSPACE_ROOT/openspec" \
    "${HARNESS_NAME}/openspec"

# ── 3. .claude/agents directory symlink ──────────────────────────────────────

echo ""
echo "── .claude/agents"
mkdir -p "$CLAUDE_DIR"
make_symlink \
    "$CLAUDE_DIR/agents" \
    "../${HARNESS_NAME}/ai-specs/agents"

# ── 4. .claude/skills/* — one symlink per skill ──────────────────────────────

echo ""
echo "── .claude/skills"
cleanup_stale_symlinks "$CLAUDE_SKILLS_DIR"
sync_skills "$CLAUDE_SKILLS_DIR" "../../${HARNESS_NAME}"

# ── 5. .cursor/agents directory symlink ──────────────────────────────────────

echo ""
echo "── .cursor/agents"
mkdir -p "$CURSOR_DIR"
make_symlink \
    "$CURSOR_DIR/agents" \
    "../${HARNESS_NAME}/ai-specs/agents"

# ── 6. .cursor/skills/* — one symlink per skill ──────────────────────────────

echo ""
echo "── .cursor/skills"
cleanup_stale_symlinks "$CURSOR_SKILLS_DIR"
sync_skills "$CURSOR_SKILLS_DIR" "../../${HARNESS_NAME}"

# ── 6b. .opencode/agents directory symlink ───────────────────────────────────
#
# OpenCode loads Markdown agents from .opencode/agents/ and does not read
# .claude/agents. A directory symlink works (checked with OpenCode 2.0.12).

echo ""
echo "── .opencode/agents"
mkdir -p "$OPENCODE_DIR"
make_symlink \
    "$OPENCODE_DIR/agents" \
    "../${HARNESS_NAME}/ai-specs/agents"

# ── 7. .opencode/skills/* — one symlink per skill ────────────────────────────

echo ""
echo "── .opencode/skills"
cleanup_stale_symlinks "$OPENCODE_SKILLS_DIR"
sync_skills "$OPENCODE_SKILLS_DIR" "../../${HARNESS_NAME}"

# ── 8. .kilocode/skills/* — one symlink per skill ────────────────────────────

echo ""
echo "── .kilocode/skills"
cleanup_stale_symlinks "$KILOCODE_SKILLS_DIR"
sync_skills "$KILOCODE_SKILLS_DIR" "../../${HARNESS_NAME}"

# ── 9. .agents/skills/* — one symlink per skill ──────────────────────────────
#
# The shared, vendor-neutral skills root: Antigravity, Codex, Zed Agent and
# GitHub Copilot all read it. `openspec init` writes here too (its openspec-*
# skills are real directories), so the directory is shared in both senses:
# sync_skills only claims our own skill names, and cleanup_stale_symlinks
# leaves anything that is not a dangling symlink alone.

echo ""
echo "── .agents/skills"
cleanup_stale_symlinks "$SHARED_AGENTS_SKILLS_DIR"
sync_skills "$SHARED_AGENTS_SKILLS_DIR" "../../${HARNESS_NAME}"

# ── 9b. Retire .agent/ — superseded by the shared .agents/ root ──────────────
#
# Earlier versions also linked the skills into `.agent/`. That is not a generic
# directory: it is Antigravity's own, which moved to `.agents/` in its v1.20.5.
# Keeping it made `openspec init` pre-select Antigravity in every project that
# uses this harness, on a directory the harness itself had created.
#
# Remove only our own symlinks, then rmdir. A project that keeps something else
# under `.agent/` (an old assistant's files, workflows from a pre-migration
# `openspec init`) makes rmdir fail, and the directory survives untouched.

retire_legacy_agent_dir() {
    [ -d "$LEGACY_AGENT_DIR" ] || return 0

    echo ""
    echo "── .agent (retired → .agents)"

    local skills_dir="$LEGACY_AGENT_DIR/skills"
    local entry removed=0
    if [ -d "$skills_dir" ]; then
        for entry in "$skills_dir"/*; do
            # Ours only: a symlink pointing into the harness's skills.
            case "$(readlink "$entry" 2>/dev/null)" in
                */ai-specs/skills/*)
                    rm "$entry"
                    removed=$((removed + 1))
                    ;;
            esac
        done
    fi

    rmdir "$skills_dir" 2>/dev/null || true
    if rmdir "$LEGACY_AGENT_DIR" 2>/dev/null; then
        echo "  🗑  .agent removed ($removed harness symlinks); its skills now live in .agents"
        ((CLEANED++)) || true
    else
        echo "  ·  .agent kept — it holds files this harness did not create"
        echo "     (removed $removed harness symlinks; review and delete it by hand if unused)"
    fi
}

retire_legacy_agent_dir

# ── 10. Playwright browser capability (optional; needs npm) ──────────────────
#
# Installs the browser-navigation core used by /ui-verify and /web-capture.
# Tolerant by design: a project without Node/npm simply skips it — that is a
# supported configuration, not an error.

echo ""
echo "── playwright"
PLAYWRIGHT_DIR="$HARNESS_DIR/playwright"
if [ -d "$PLAYWRIGHT_DIR" ]; then
    if command -v npm >/dev/null 2>&1; then
        if (cd "$PLAYWRIGHT_DIR" && npm install --no-fund --no-audit --loglevel=error >/dev/null 2>&1); then
            echo "  ✓  npm dependencies ready (idempotent)"
        else
            echo "  ⚠  npm install failed — browser skills won't work until it succeeds:"
            echo "     cd ${HARNESS_NAME}/playwright && npm install"
            ((WARN++)) || true
        fi
        if (cd "$PLAYWRIGHT_DIR" && npx playwright install chromium >/dev/null 2>&1); then
            echo "  ✓  Chromium ready (shared cache: ~/.cache/ms-playwright)"
        else
            echo "  ⚠  Chromium download failed (offline?) — retry with:"
            echo "     cd ${HARNESS_NAME}/playwright && npx playwright install chromium"
            ((WARN++)) || true
        fi
        if [ ! -f "$PLAYWRIGHT_DIR/.env" ]; then
            echo "  ·  no playwright/.env — /routes and login need it: copy .env.template to .env (git-ignored)"
        fi
    else
        echo "  ·  npm not found — skipping browser install (fine for projects without UI/web needs)"
    fi
fi

# ── MCP servers ──────────────────────────────────────────────────────────────
#
# Add your project-specific MCP server configuration here.
# The general pattern for each MCP server:
#   1. Install the server (e.g. pip/npm in a venv, or a container).
#   2. Load credentials from the environment (never hardcode secrets here).
#   3. Register it per IDE:
#        - Claude Code: `claude mcp add <name> -- <command> <args>`
#        - Cursor / Kilocode / OpenCode: merge a JSON entry into their MCP config.
# Keep secrets out of this file — read them from env vars or a gitignored .env.

# ── Configuration reminders (placeholders still present?) ────────────────────

echo ""
echo "── Checks"
CONFIG_YAML="$HARNESS_DIR/openspec/config.yaml"
if [ -f "$HARNESS_DIR/DEVELOPMENT.md" ]; then
    # Seed checkout / dev wrapper: config.yaml must stay a template (it is what
    # ships to projects), so placeholders here are expected, not a problem.
    echo "  ✓  seed checkout detected (DEVELOPMENT.md present) — template placeholders in config.yaml are expected"
elif [ -f "$CONFIG_YAML" ] && grep -q "\[PROJECT_NAME\]" "$CONFIG_YAML"; then
    echo "  ⚠  openspec/config.yaml still has placeholders ([PROJECT_NAME], …)."
    echo "     Customize docs/, openspec/config.yaml and ai-specs/agents/ before"
    echo "     running the SDD flow — run /init-custom-specboot (README.md,"
    echo "     \"Adaptar el harness a tu proyecto\"). Until then OpenSpec works"
    echo "     against generic context and produces generic artifacts."
    ((WARN++)) || true
else
    echo "  ✓  config.yaml looks customized (no [PROJECT_NAME] placeholder)"
fi
# Installs from before v0.15.1 carry a rules._global key. The OpenSpec CLI only
# accepts artifact IDs under rules:, so it warns on every instructions call and
# its rules reach no agent. config.yaml is project layer, so update cannot fix
# it; this warning is how existing installs find out.
if [ -f "$CONFIG_YAML" ] && grep -qE '^[[:space:]]+_global:' "$CONFIG_YAML"; then
    echo "  ⚠  openspec/config.yaml has a _global: key under rules:. OpenSpec accepts"
    echo "     only artifact IDs there, so it warns and drops those rules. Move them"
    echo "     into the \"Harness Guarantees\" section of context: and delete the key:"
    echo "     re-run /init-custom-specboot, or edit the file by hand."
    ((WARN++)) || true
fi

# ── Summary ──────────────────────────────────────────────────────────────────

echo ""
echo "────────────────────────────────────────"
echo "  Created: $PASS  |  Already ok: $SKIP  |  Cleaned: $CLEANED  |  Warnings: $WARN"
if [ "$WARN" -gt 0 ]; then
    echo "  Review warnings above before continuing."
fi
echo ""

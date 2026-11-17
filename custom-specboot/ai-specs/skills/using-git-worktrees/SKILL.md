---
name: using-git-worktrees
description: Use when starting feature work that needs isolation from the current workspace, or before executing implementation plans. Ensures an isolated workspace exists via native tools or git worktree fallback.
---

# Using Git Worktrees

## Overview

Ensure work happens in an isolated workspace. Prefer the platform's native worktree tools. Fall back to manual git worktrees only when no native tool is available.

**Core principle:** Detect existing isolation first. Then use native tools. Then fall back to git. Never fight the harness.

**Announce at start:** "I'm using the using-git-worktrees skill to set up an isolated workspace."

**Multi-repo note**: When features span multiple repos, create a worktree in each affected repo separately. The worktree branch names should match across repos (e.g., `feature/user-export` in all repos).

## Step 0: Detect Existing Isolation

**Before creating anything, check if already in an isolated workspace.**

```bash
GIT_DIR=$(cd "$(git rev-parse --git-dir)" 2>/dev/null && pwd -P)
GIT_COMMON=$(cd "$(git rev-parse --git-common-dir)" 2>/dev/null && pwd -P)
BRANCH=$(git branch --show-current)
```

**Submodule guard:** `GIT_DIR != GIT_COMMON` is also true inside git submodules. Verify:
```bash
git rev-parse --show-superproject-working-tree 2>/dev/null
```

If in a submodule, treat as normal repo.

**If already in a linked worktree:** Skip to Step 3. Do NOT create another worktree.

**If in a normal repo:** Ask for consent before creating a worktree (unless user already indicated preference).

## Step 1: Create Isolated Workspace

### 1a. Native Worktree Tools (preferred)

If a native tool like `EnterWorktree`, `/worktree`, or `--worktree` flag is available, use it. Skip to Step 3.

### 1b. Git Worktree Fallback

Only if no native tool is available.

#### Safety check first

```bash
git check-ignore -q .worktrees 2>/dev/null
```

If **not** ignored: add `.worktrees/` to `.gitignore` and commit.

#### Create the worktree

```bash
SOURCE_ROOT=$(git rev-parse --show-toplevel)
LOCATION="$SOURCE_ROOT/.worktrees"
mkdir -p "$LOCATION"
path="$LOCATION/$BRANCH_NAME"

git worktree add "$path" -b "$BRANCH_NAME"
cd "$path"
```

#### Copy Claude settings (Step 1b only)

```bash
for claude_settings in ".claude/settings.json" ".claude/settings.local.json"; do
    if [ -f "$SOURCE_ROOT/$claude_settings" ]; then
        mkdir -p ".claude"
        cp -p "$SOURCE_ROOT/$claude_settings" "./$claude_settings"
    fi
done
```

## Step 3: Project Setup

Run project-specific setup in the new worktree. Examples:

```bash
# Python projects
if [ -f requirements.txt ]; then
    python3 -m venv .venv && source .venv/bin/activate
    pip install -r requirements.txt
fi

# Node.js projects
if [ -f package.json ]; then npm install; fi
```

Adapt to your project's build toolchain.

## Step 4: Verify Clean Baseline

Run your project's test suite to confirm the baseline is clean:

```bash
# Python
python3 -m pytest -v --tb=short 2>/dev/null || true

# Node
npm run check 2>/dev/null || true
```

Report results. If tests fail: report failures and ask whether to proceed.

## Step 5: Cleanup

Only when work is complete (branch merged, PR/MR closed, or user confirms done).

```bash
git status --porcelain   # must be empty
git log @{u}.. 2>/dev/null  # must be empty

WORKTREE_PATH=$(git rev-parse --show-toplevel)
BRANCH_NAME=$(git branch --show-current)
cd "$GIT_COMMON/.."
git worktree remove "$WORKTREE_PATH"
git branch -d "$BRANCH_NAME"  # safe delete (refuses if unmerged)
git worktree prune
```

**Never remove a worktree with uncommitted or unpushed work without explicit user confirmation.**

## Quick Reference

| Situation | Action |
|-----------|--------|
| Already in linked worktree | Skip creation (Step 0) |
| In a submodule | Treat as normal repo |
| Native worktree tool available | Use it (Step 1a) |
| No native tool | Git worktree fallback (Step 1b) |
| Multi-repo feature | Create worktree in each affected repo separately |
| Worktree location | `<repo>/.worktrees/<branch-name>` |
| Cleanup | Only when merged/done; verify clean state first |

---
name: code-auditing
description: Comprehensive code quality audit. Covers dead code, security, performance, async patterns, data isolation, and dependency hygiene. Adapt the stack-specific checks to your project.
---

# Code Auditing Skill

Comprehensive methodology for systematic code quality audits.

## When to Use

- Pre-release code reviews
- Technical debt identification
- Security vulnerability assessment
- Before a major refactor
- After significant feature additions

## Audit Phases

### Phase 0: Pre-Analysis Setup

1. Identify the target repo(s) and scope
2. Identify the tech stack (language, framework, database, frontend)
3. Run existing linting/testing as baseline (adapt to your stack):
   ```bash
   # Python
   python3 -m pytest -v --tb=short

   # Node/TypeScript
   npm run check && npm run build
   ```
4. List all files to analyze; group by module/feature

### Phase 1: Discovery

Find all source files and create a tracking list. Group by module for contextual analysis.

### Phase 2: File-by-File Analysis

For each file, analyze for:
- Dead code (unused functions, variables, imports)
- Code smells and anti-patterns
- Security vulnerabilities
- Performance issues
- Missing error handling
- Duplicate logic

**Generic checks (apply to all files):**
- Auth enforcement: all protected endpoints require authentication checks
- Data isolation: user-scoped data queries are properly filtered
- Incomplete state transitions: no stuck-in-intermediate-state paths
- Missing `await` on async calls
- Hardcoded credentials or endpoint URLs
- Input validation missing on user-controlled data

### Phase 3: Best Practices Verification

Adapt these checks to your stack. Examples:

**Backend API:**
- All endpoints are async (if your framework supports it)
- Auth enforced consistently (middleware/dependency injection, not ad-hoc)
- Response models are typed
- Error responses don't leak stack traces

**Async processing / workers:**
- Idempotency: jobs clean previous results before inserting new ones
- Locking pattern prevents concurrent processing of the same item
- Error path updates item status and stores error message

**Frontend:**
- No direct API calls from components — all through data hooks/services
- Optional/nullable values accessed safely
- Loading, error, and empty states handled in all data-fetching components
- Build passes without type errors

### Phase 4: Pattern Detection

Look for:
- Repeated logic that should be extracted to shared utilities
- Inconsistent error handling across similar functions
- Duplicate connection/client initialization outside shared factories
- Naming inconsistencies across modules

### Phase 5: Dead Code Detection

**Python:**
```bash
# Install if needed: pip install deadcode
deadcode . --dry
```

**TypeScript:**
```bash
npx knip --reporter json
```

Always verify tool findings before reporting (check dynamic imports, framework patterns).

### Phase 6: Comprehensive Report

```markdown
## Code Audit Report — <repo> — <date>

### Executive Summary
…

### Critical Issues (fix before next release)
…

### High Priority
…

### Medium Priority
…

### Quick Wins (<30 min each)
…

### Stack-Specific Findings

[Adapt sections to your stack — e.g. data isolation gaps, idempotency gaps, type safety gaps]
```

## Issue Priority Levels

- **Critical** — data loss, auth bypass, security vulnerability, broken state lifecycle
- **High** — likely bug, non-idempotent operation, missing async/await, non-atomic write
- **Medium** — code quality, pattern deviation, missing tests
- **Low** — style, minor improvements
- **Quick Win** — less than 30 minutes to fix

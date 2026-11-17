---
name: writing-skills
description: Use when creating technical documentation, design documents, or diagrams. Applies Mermaid diagram conventions and writing principles for clear technical documentation.
---

# writing-skills Skill

Use when writing technical documentation, architecture diagrams, or design documents.

## Mermaid Conventions

Always use Mermaid for diagrams. Follow these conventions:

- **Notes inline in nodes**: use `<br><small>_text_</small>` (not external `note` blocks)
- **Line breaks in nodes**: use `<br>` (not `\n`)
- **Sequence diagrams**: preferred for showing API flows, async processing flows, and auth flows
- **ER diagrams**: preferred for data model documentation
- **Flowcharts**: preferred for decision trees and lifecycle diagrams

```mermaid
sequenceDiagram
    participant Client
    participant API
    participant DB as Database

    Client->>API: POST /resource
    API->>DB: insert(record)
    DB-->>API: ok
    API-->>Client: 201 Created
```

## Language Rule

- Technical docs in `docs/` → English
- OpenSpec artifacts → English
- Code, comments, commit messages → English
- User-facing strings, README intended for end-users → adapt to your project's convention

## Writing Principles

1. **Be specific**: name the exact file, field, or endpoint — not "the relevant module"
2. **Show the pattern, not the instance**: document conventions that apply broadly, not one-off implementations
3. **Tables for comparisons**: use Markdown tables to compare approaches, show statuses, or map concepts
4. **Code examples in English**: even in non-English documentation, code blocks stay in English

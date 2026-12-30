# #92 Add a license to the repository

Issue: https://github.com/BaburSomer/vyctus/issues/92

## Goal
Visitors of the public repository know what they may do with the code.

## Decisions
- **D1** License: Apache License 2.0 (accepted 2026-12-30).

## Changes
- `LICENSE`: the official text, unchanged, so that GitHub recognizes it.
- `pom.xml`: name, URL and distribution of the license in `<licenses>` instead of the empty element.
- `README.md`: section "License" with the copyright line.
- No license header in the source files; the `LICENSE` file covers the whole repository.
- The application is distributed as source only, so the built jar does not carry a copy of the license. When a jar is
  published, `LICENSE` must be copied into its `META-INF/`.

## Testing
No RED/GREEN: text and Maven metadata only, with nothing a test can drive. The full suite must stay green.

## Commit sequence
1. Add license plan - #92
2. Add the Apache License 2.0 - closes #92

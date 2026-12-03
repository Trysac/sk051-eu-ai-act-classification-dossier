# Usage

Not legal advice. Regulation last verified: 2026-12-03.

## Commands

- `aidossier classify <system.yaml> [--format json|md] [--today YYYY-MM-DD]` classifies the system from the declared facts only.
- `aidossier evidence <system.yaml> [--repo DIR] [--format json|md] [--today YYYY-MM-DD]` also scans the repository (default `.`) for artifacts. It reads at most 2000 files of up to 256 KiB, depth 8, and skips `.git`, `target` and `node_modules`.
- `aidossier rules [--format json|md]` lists the rule ids and the verification date.

Output formats: `--format json` (default) prints JSON; `--format md` prints Markdown.

## system.yaml

Top-level `key: value` pairs, block lists and inline lists only. Keys: `purpose` (required), `role` (provider, deployer, importer, distributor, authorised-representative), `users`, `data`, `automated_decisions`. Optional declared evidence, each `yes` or `true`: `risk_management`, `logging`, `human_oversight`, `transparency_notice`. Input is limited to 256 KiB and 5000 lines.

## Output

JSON fields: `notice`, `rules_verified`, `classification` (prohibited, high-risk, limited-risk, minimal-risk), `role`, `annex3_areas`, `transparency`, `open_questions`, `obligations`, `evidence`, `gaps`. Every obligation links evidence ids or a gap id. Output is byte-identical for the same input and date.

## Date

SK051-R07 compares the rules verification date with today's date. Use `--today` for reproducible runs.

## Exit codes

- 0: no findings
- 1: findings
- 2: usage error or invalid input (error code on stderr: usage, invalid_yaml, invalid_input, input_too_large, io_error)

# Keyword-based classification with a strict YAML subset and bundled rules data

Status: accepted (generated, pending human review)

## Context

The CLI must classify an AI system from a system.yaml without network access, environment reads or third-party libraries, produce byte-identical output, and keep the detection patterns in a data file that is never executed. No dependency is allowed, so no YAML library is available.

## Decision

Parse a strict YAML subset (flat keys, scalars, block and inline lists) with a hand-written reader that has size limits and typed errors. Keep the keyword lists, the verification date and the staleness limit in src/main/resources/data/rules.yaml, because data/ is not an allowed path. Match terms at word boundaries. Evaluate the rules in a fixed order, and sort the repository scan, so output is stable. R07 reads the injected clock, and --today overrides it.

## Consequences

Output is deterministic and auditable, and the rules can be updated without code changes. The heuristics produce false positives and misses, and every report says so and asks for human legal review. Full YAML features (nested mappings, anchors) are rejected with exit code 2. R07 findings depend on the run date unless --today is given.

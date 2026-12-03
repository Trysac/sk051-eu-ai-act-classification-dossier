# eu-ai-act-classification-dossier

Deterministic Java CLI that classifies an AI system under the EU AI Act (role, Annex III area,
transparency duties) from a `system.yaml` and builds an evidence dossier of obligations and gaps.
No network, no environment reads, and the analysed code is never executed.

> Not legal advice. Regulation last verified: 2026-12-03 (re-check before each delivery). A report
> is neither a certification nor a conformity assessment; a human legal review is still needed.

## Install

Requires Java 21 and Maven; the library uses only the standard library.

```sh
mvn -q package
alias aidossier='java -cp target/classes io.github.trysac.eu_ai_act_classification_dossier.Main'
```

The free skill in `skill/eu-ai-act-classification-dossier/` works without building the CLI.

## Usage

```sh
cat > system.yaml <<'EOF'
purpose: Customer support chatbot answering billing questions
role: deployer
users: customers of a retail shop
data: order history
automated_decisions: none
EOF
aidossier classify system.yaml --format md
```

Output:

```text
# EU AI Act classification dossier

> Not legal advice. Keyword checks only; not a conformity assessment; human review needed. Regulation last verified (rules_verified): 2026-12-03.

- Classification: limited-risk
- Role: deployer
- Annex III areas: none
- Transparency duties: yes

## Obligations
- OBL-TRANSPARENCY (Art. 50, Transparency notice to users): gap G1

## Evidence
None.

## Gaps
- G1 [SK051-R06] Transparency duty (Art. 50) applies but no notice was declared or found.

## Open questions
None.
```

Other commands: `aidossier evidence system.yaml --repo .` scans the repository for existing
artifacts, and `aidossier rules` lists the rules. `--format json|md` and `--today YYYY-MM-DD` are
supported. See `docs/usage.md` and `docs/rules.md`.

## Exit codes

| Code | Meaning |
|---|---|
| 0 | no findings |
| 1 | findings (gaps) reported |
| 2 | usage error or invalid input |

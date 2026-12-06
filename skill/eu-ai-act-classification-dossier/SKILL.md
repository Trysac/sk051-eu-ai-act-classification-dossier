---
name: eu-ai-act-classification-dossier
description: "Classify an AI system under the EU AI Act (role, Annex III area, transparency duties) and build an evidence dossier of obligations and gaps. Not legal advice; rules file carries its verification date. Use when asking whether an AI system is high-risk under the EU AI Act or preparing its evidence dossier."
metadata:
  version: "1.0.0"
---

# EU AI Act classification dossier (lite)

Not legal advice. Regulation last verified: 2026-12-03 (re-check before each delivery). This skill never claims certification or conformity; a human must review the result with a lawyer.

## When to use

- "Is my system high-risk under the EU AI Act?"
- "Are we provider or deployer?"
- "Prepare the evidence dossier for Annex III."
- A `system.yaml` or `ai-system.md` file is present.

## When NOT to use

- A legal opinion or a final classification decision: the output is evidence for counsel, not legal advice.
- Personal data processing that needs a DPIA: use dpia-privacy-by-design.
- Building an ISO/IEC 42001 management system: use iso42001-evidence-pack.
- Listing the models, datasets and providers behind the system: use ai-bom-system-card first and feed its output here.
- Rules newer than the verification date in the rules file: check the current official text before relying on the result.

## Agent flow

1. Ask for or create `system.yaml` with `purpose`, `role`, `users`, `data`, `automated_decisions`.
2. Run `sh scripts/classify.sh system.yaml`. It prints `file:line: RULE message` and exits 0 (no findings), 1 (findings) or 2 (usage error).
3. Walk through `references/decision-tree.md` and `references/questions.md` to settle role, Annex III area and transparency duties.
4. Draft the dossier per obligation with owner, date and the linked evidence or gap.
5. Always show the notice "Not legal advice." and the verification date 2026-12-03.

## Rules covered by the script

SK051-R01 role not declared; SK051-R02 purpose matches an Annex III area; SK051-R03 potentially prohibited practice; SK051-R06 transparency duty without a notice. The keyword checks are heuristics.

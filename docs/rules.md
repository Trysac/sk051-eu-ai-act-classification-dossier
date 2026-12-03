# Rules

Not legal advice. Rules last verified: 2026-12-03. The keyword lists live in `src/main/resources/data/rules.yaml` (data only, never executed). All rules are heuristics: they read words, not meaning, and a human must review every finding.

## SK051-R01

**What:** the role is missing or not one of provider, deployer, importer, distributor, authorised-representative.
**Why:** obligations differ by role, so the dossier cannot be assigned without it.
**Fix:** add `role:` to `system.yaml`.
**Caveat:** a system can hold several roles; the file declares one.

## SK051-R02

**What:** the purpose, users, data or decisions match an Annex III area keyword.
**Why:** such systems are presumed high-risk unless an Art. 6(3) exemption is documented.
**Fix:** confirm the area, or document the exemption with counsel.
**Caveat:** keyword matching gives false positives and misses unusual wording.

## SK051-R03

**What:** the description matches a potentially prohibited practice (Art. 5).
**Why:** prohibited practices must not be placed on the market or used.
**Fix:** stop and review with counsel; reword only if the practice is not performed.
**Caveat:** a negated mention (for example "no social scoring") still matches.

## SK051-R04

**What:** a high-risk system has no declared or found risk management evidence (Art. 9).
**Why:** providers must keep a documented risk management system.
**Fix:** declare `risk_management: yes` once it exists, or keep a risk register in the repository.
**Caveat:** the scan finds keywords, not the quality of the document.

## SK051-R05

**What:** a high-risk system lacks evidence of event logging (Art. 12) or human oversight (Art. 14).
**Why:** both are required for traceability and oversight.
**Fix:** declare `logging` and `human_oversight`, or document them in the repository.
**Caveat:** a keyword hit does not prove the control works.

## SK051-R06

**What:** a transparency duty applies (chatbot, synthetic content) with no notice declared or found (Art. 50).
**Why:** people must know they interact with an AI system or see generated content.
**Fix:** add the notice and declare `transparency_notice: yes`.
**Caveat:** only the listed keywords trigger it.

## SK051-R07

**What:** the rules verification date is more than 180 days older than today.
**Why:** the regulation and guidance evolve; stale rules mislead.
**Fix:** re-verify the rules and update the date in `rules.yaml`.
**Caveat:** the check does not follow changes of the regulation.

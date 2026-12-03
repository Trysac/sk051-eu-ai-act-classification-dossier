# Project record

## Objective

Classify an AI system under the EU AI Act (role, Annex III area, transparency duties) and build an evidence dossier of obligations and gaps. Not legal advice; rules file carries its verification date

## Scope

- In scope: the public API documented in [README.md](../README.md), documented and tested.
- Out of scope: anything that needs dependencies or I/O without an accepted ADR.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric | Value |
|---|---|
| Tokens (input / output) | 631876 / 245353 |
| Hours (human) | pending measurement |
| Cost (USD) | 1.5435 |

## Factory run sk051 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 5268 | 128000 | 0 | 8412 | 0.6457 |
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 5268 | 94821 | 0 | 8412 | 0.4798 |
| 2026-12-03 | fix-1 | claude-sonnet-5-5 | no | 8 | 1706 | 10042 | 64839 | 0.0487 |
| 2026-12-03 | audit | claude-sonnet-5-5 | no | 14 | 4903 | 31586 | 175229 | 0.1455 |
| 2026-12-03 | fix-2 | claude-sonnet-5-5 | no | 16 | 6252 | 21389 | 191091 | 0.1351 |
| 2026-12-03 | fix-3 | claude-sonnet-5-5 | no | 8 | 723 | 10627 | 68905 | 0.0407 |
| 2026-12-03 | fix-4 | claude-sonnet-5-5 | no | 8 | 869 | 9896 | 65315 | 0.0400 |
| 2026-12-03 | docs | claude-haiku-5-5 | no | 39083 | 8079 | 0 | 0 | 0.0079 |

Total: $1.5435. Prices: Anthropic list prices. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).

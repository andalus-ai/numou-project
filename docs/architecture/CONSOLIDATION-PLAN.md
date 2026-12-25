# Project Domain Consolidation Plan

Status: execution plan
Canonical ownership: [DOMAIN-AND-CAPABILITY-OWNERSHIP.md](DOMAIN-AND-CAPABILITY-OWNERSHIP.md)

## M01 — Baseline and inventory

- [x] Establish neutral Project / Construction / IT ownership decision.
- [x] Define dependency direction and integration rules.
- [ ] Inventory every public API, aggregate, entity, repository, event, migration and Maven dependency in all three repositories.
- [ ] Classify each item: KEEP-PROJECT, KEEP-CONSTRUCTION, KEEP-IT, REUSE-EXTERNAL, DUPLICATE, or NEEDS-DECISION.
- [ ] Record evidence (repository path, symbol, tests and downstream consumers) for each classification.
- [ ] Identify stale architecture documents and reconcile claims against current source.

## M02 — Contract design

- [ ] Define stable Project reference contracts for extension repositories.
- [ ] Define generic work-item/WBS extension points without importing industry types.
- [ ] Define versioned events and tenant/correlation metadata requirements.
- [ ] Define synchronous ports only where a use case needs an immediate response.
- [ ] Add contract compatibility tests and examples.

## M03 — Project Core consolidation

- [ ] Move only verified generic capabilities into Project Core.
- [ ] Remove industry-specific imports from Core.
- [ ] Keep Finance, Workforce, Document, Asset, Identity, Notification and Workflow optional.
- [ ] Verify persistence ownership and tenant-scoped uniqueness.
- [ ] Add deprecation and migration plans for any duplicate public contracts.

## M04 — Construction alignment

- [ ] Retain BOQ/BQ, quantity surveying, site operations, construction commercial workflows, HSE and construction QA/QC in Construction.
- [ ] Replace duplicate generic project/task models with Project contracts.
- [ ] Keep construction-specific WBS and progress rules as extension types/policies.
- [ ] Verify construction persistence, migrations and financial integration boundaries.

## M05 — IT capability foundation

- [ ] Define IT bounded contexts and avoid an undifferentiated IT mega-module.
- [ ] Keep backlog/sprint/release/DevOps/ITSM specialist behavior in IT only where no more specific owner exists.
- [ ] Map IT work items to generic Project work-item contracts.
- [ ] Integrate source-control and CI/CD providers through adapters.
- [ ] Decide whether ITSM needs a separate repository as capabilities mature.

## M06 — Integration and runtime

- [ ] Ensure one-way compile-time dependency from extensions to Project contracts.
- [ ] Add event outbox/inbox, idempotency and retry/dead-letter policies where applicable.
- [ ] Add modular-monolith and standalone service composition profiles.
- [ ] Verify Quarkus 4.x / Java baseline against Numou Foundation and repository BOMs.

## M07 — Verification and rollout

- [ ] Unit, architecture, contract, integration and tenant-isolation tests.
- [ ] Build each repository independently and in supported composition profiles.
- [ ] Document upgrade, migration, rollback and compatibility procedures.
- [ ] Publish a capability catalog entry for each owned module.

## Classification record template

| Repository/path/symbol | Current responsibility | Proposed owner | Action | Evidence/consumer | Migration risk |
|---|---|---|---|---|---|
| _Add audited item_ | | | | | |

Do not move or delete code until the inventory has evidence for ownership, consumers, tests and persisted-data impact.

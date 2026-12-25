# M03 — Project / Construction capability ownership audit

Date: 2026-12-25
Status: audited proposal; no source or schema moves authorized by this document.

## Evidence inspected

The Project branch contains domain/application/SPI/adapter modules and the following relevant areas:
- `project-domain/.../domain/commercial`: ProjectContract, ProjectClaim, ProjectAdvance, ProjectRetention, ChangeOrder, ChangeRequest, related value objects and domain events.
- `project-application/.../application/commercial`: commands and handlers for contracts, claims, advances, change orders and retention.
- `project-adapter/.../adapter/memory`: in-memory repositories for commercial aggregates.
- `project-application/.../application/project`: ProjectFinanceService and ProjectProfitability.
- `project-domain/.../domain/project`: ProjectCostEntry and ProjectRevenueEntry.

Construction independently contains:
- `construction-domain/.../domain/contract`: ConstructionContract and construction contract parties/value/status.
- `construction-domain/.../domain/variation`: construction ChangeOrder and its lifecycle.
- `construction-domain/.../domain/payment`: PaymentCertificate.
- `construction-domain/.../domain/boq`: BOQ, items, quantities, rates and revision snapshots.
- `construction-domain/.../domain/cost`: ConstructionCostEntry and related types.
- Construction application handlers for contracts, variations, payment certificates, progress measurement and BOQ.
- Construction adapters already include PostgreSQL persistence, idempotency, transactional command execution and outbox components.

The inspected Project and Construction root POMs also use different parent coordinates/strategies: Project uses a relative `numou-framework` parent; Construction uses `numou-parent` with an empty relativePath. This is a separate build alignment concern, not proof either parent is published.

## Ownership decisions

| Capability | Target owner | Project disposition |
|---|---|---|
| Project identity, lifecycle, generic phases/milestones/tasks/dependencies | Project | Keep |
| Generic change request / project governance workflow | Project | Keep generic request and governance semantics only |
| Construction contract, parties, construction value and contract lifecycle | Construction | Candidate extraction of Project commercial contract implementation after migration audit |
| Construction change order / variation | Construction | Consolidate duplicate ChangeOrder implementations; retain generic change request in Project |
| Construction claim / payment application / certification | Construction | Candidate extraction of ProjectClaim and related commands after mapping to Construction payment/certification |
| Construction advance / mobilization advance | Construction | Candidate extraction; distinguish contractual advance entitlement from actual billing/cash receipt |
| Construction retention / holdback | Construction | Candidate extraction; align with contract and payment certificate lifecycle |
| BOQ, quantity takeoff, progress measurement, site evidence | Construction | Do not place in Project |
| Generic project cost/revenue ledger entries | Finance | Project should consume Finance-owned facts or projections, not own transaction records |
| Project profitability / cost and revenue summary | Project read model, sourced from Finance | May remain as projection only; no ledger or posting authority |
| Generic project risk/issue governance | Project | Keep generic risk and issue lifecycle |
| Construction HSE, QA/QC, site instructions, RFI, drawings, field reports | Construction | Do not place in Project |

## Important semantic distinction

Project's `ChangeOrder` is explicitly a contractual change instrument tied to a ProjectContract and has approve/apply semantics. Construction's `ChangeOrder` has construction variation semantics and a separate lifecycle. These are not safe candidates for a mechanical class rename or direct substitution. Construction should own construction variations; Project should retain a generic `ChangeRequest` or governance request where useful. Cross-context references must be identifiers and versioned events, not shared aggregates.

Project's `ProjectContract` and Construction's `ConstructionContract` overlap materially, but neither should be deleted until all contract terms, parties, values, status transitions, event consumers, persistence and external API usage are mapped. Decide whether the generic contract concept is truly reusable in another Numou capability before extracting it; do not create a second generic contract framework merely to avoid duplication.

Project's `ProjectClaim`, `ProjectAdvance` and `ProjectRetention` are currently under Project commercial packages, while Construction already owns construction contract and payment/certification contexts. Construction is the natural owner when these records represent construction contract entitlements, measured work, progress claims, mobilization advances or construction retention. Finance owns accounting, receivables/payables and cash/ledger truth.

## Risks and required safeguards

1. Project and Construction currently have different ID representations in inspected aggregates (Project uses `ProjectId`; Construction contract uses raw `UUID`). Define canonical cross-context Project ID mapping before integration; do not cast or silently re-key persisted IDs.
2. Construction's `ConstructionContract.close()` currently assigns CLOSED without a visible state guard or event in the inspected class. Strengthen lifecycle invariants before treating it as a migration target.
3. Construction `ChangeOrder` and Project `ChangeOrder` have different transition semantics. Preserve each state machine's business meaning and map events explicitly.
4. Construction `PaymentCertificate` is linked to a contract ID and has certify semantics; it is not automatically equivalent to ProjectClaim or a Finance invoice.
5. ProjectCostEntry/ProjectRevenueEntry use local BigDecimal/currency strings while shared Money is available in Foundation; verify canonical Finance contract before any compatibility change.
6. Project in-memory repositories are not evidence of production persistence completeness. Inventory adapters, migrations, API consumers and published events before extraction.
7. Never use cross-context foreign keys with cascading deletes or share repository/table ownership.

## Safe extraction sequence

1. Freeze an inventory of Project and Construction domain classes, commands, handlers, repositories, migrations, API DTOs and event consumers.
2. Define canonical Construction contracts for contract, variation, claim/payment application, advance and retention with explicit versioned IDs/events.
3. Add compatibility adapters and dual-read/dual-write only where required and with a bounded retirement plan; prefer a controlled migration with reconciliation for persisted records.
4. Migrate consumers and persistence while preserving source IDs, audit history, tenant ownership and idempotency keys.
5. Add cross-repository contract tests using the published Project SPI and clean external Maven consumer.
6. Remove Project commercial aggregates only after no callers, persisted rows or event consumers remain.
7. Keep Finance ledger and billing as canonical financial transaction owners; Construction may emit commercial entitlements and certified work facts.

## Not performed in M03

No Java implementation, schema, event, migration, Maven dependency or public API was moved or deleted. No Maven build/test result is claimed. This is an evidence-based ownership audit and migration plan.

# Project domain ownership and extension contract

**Status:** Proposed architecture baseline  
**Applies to:** `numou-project`, `numou-construction`, `numou-it`

## Decision

`numou-project` is the canonical, industry-neutral owner of project-management primitives and lifecycle. Industry repositories depend on its published public contracts; Project must not depend on industry repositories.

- `numou-construction` owns construction-specific execution, measurement, evidence and commercial rules.
- `numou-it` owns software/IT delivery and service-management rules.
- Shared capabilities such as identity, finance, workforce, documents, assets, notifications and workflow remain with their canonical Numou owners.

This document establishes ownership. It does not authorize blind source moves, package renames, schema changes or deletion.

## Ownership matrix

| Capability | Canonical owner | Industry extension |
|---|---|---|
| Project identity, lifecycle, status and archival | Project | Construction/IT consume |
| Generic task, work item, WBS, phase and milestone | Project | Industry-specific types may reference/extend |
| Generic dependencies, scheduling, baselines | Project | Industry-specific constraints and calendars |
| Portfolio/program and cross-project views | Project | Industry-specific portfolio metrics |
| Generic risks, issues, governance and approvals | Project | Industry-specific policies |
| Generic resource assignment and progress reporting | Project | Industry-specific resource/evidence semantics |
| BOQ, quantity takeoff, measurement and site execution | Construction | Construction |
| Construction contract, variation, claim, certification, retention, handover, HSE and QA/QC | Construction | Construction |
| Backlog, epic/story/bug, sprint and software delivery workflow | IT | IT |
| Source control, build/release/deployment and DevOps integrations | IT | IT |
| ITSM incidents, service requests, problems, changes and configuration items | IT | IT |
| Money, ledger, billing and payment | Finance | Both integrate |
| Workforce lifecycle and people records | Workforce | Both integrate |
| Document storage/versioning | Document | Both integrate |
| Asset lifecycle | Asset | Both integrate |
| Identity, tenant and authorization primitives | Identity/Security/Core canonical owners | Both integrate |

## Contract rules

1. Project domain must not import Construction or IT packages, schemas, persistence tables or private implementation classes.
2. Industry modules may depend only on published Project API/domain contracts and documented extension SPIs.
3. Project IDs, tenant context, actor context and shared Money/Document/Asset identifiers use canonical Numou contracts; do not create competing identifiers or models.
4. Industry extensions must not redefine generic project lifecycle, task identity, tenant ownership or generic scheduling semantics.
5. Use versioned APIs/events for cross-repository integration. Do not share database tables or repositories across bounded contexts.
6. Keep optional integrations optional. A Project-only deployment must not require Construction, IT, Finance or Workforce.
7. Preserve domain invariants, immutable evidence/revision history, tenant-scoped uniqueness and idempotency during consolidation.
8. A source move requires a dependency/call-site audit, migration plan, compatibility decision, tests and ownership approval. Do not delete the original implementation until consumers are migrated and verified.
9. Distinguish source presence, Maven model validity, artifact publication and clean external-consumer resolution. A declared coordinate is not proof that an artifact is available.
10. Industry modules can provide profiles, policies and specialized projections, but generic policy remains owned by Project.

## Repository module boundaries

### numou-project

Retain the existing domain/application/SPI/adapter separation. Organize code by capability, not by a single large project service or aggregate. Candidate capability areas: lifecycle, work, planning/scheduling, portfolio, resources, risk/governance and reporting. Commercial functionality must be reviewed item-by-item: generic project financial summaries may remain as integration-facing projections; construction contracts, claims, variations and retention belong to Construction; accounting remains Finance-owned.

### numou-construction

Own construction-specific domain behavior: construction WBS extensions, BOQ/quantity surveying, site execution, measurement evidence, progress certification, construction contracts, variations/claims, retention, quality, HSE and handover. Consume generic Project contracts; do not maintain a second project lifecycle.

### numou-it

Own IT/software delivery and IT service-management behavior: backlog and agile workflow, sprint execution, release/deployment, DevOps integration, incidents, problems, service requests, change enablement and configuration/service relationships. Consume generic Project contracts; do not recreate generic projects, tasks, milestones or portfolio.

## Consolidation workflow

1. Inventory packages, classes, Maven coordinates, schema/migrations, events, API endpoints and tests in all three repositories.
2. Assign each existing artifact one owner: Project, Construction, IT, another Numou owner, or retire after consumer proof.
3. Build a duplicate/call-site/dependency matrix and identify incompatible semantics before moving code.
4. Publish and verify Project contracts using a clean external consumer fixture.
5. Move or refactor one capability at a time, preserving migrations and compatibility.
6. Add cross-repository contract tests and tenant-isolation tests.
7. Update repository catalogs, README, AGENTS.md, ADRs and release notes.

## Open verification items

- The Project root currently inherits `numou-framework` using `../core/framework/pom.xml`; verify this parent is available in independent checkout and align with the canonical Numou parent strategy.
- Project README currently contains only a placeholder and needs real module/build/ownership documentation.
- Construction's existing cross-repository matrix contains a historical statement that Project was empty. Preserve it as historical evidence but append a current reconciliation.
- IT currently contains only a placeholder README; its initial module layout and public contracts must be designed from its actual capability inventory before implementation.
- Verify artifact publication and consumer resolution separately for all cross-repository Maven dependencies.

## Non-goals

This decision does not prescribe one universal project methodology (Agile, waterfall, hybrid), force Construction or IT dependencies into Project, or authorize deleting existing domain code before a safe migration is proven.

# Domain and Capability Ownership

Status: proposed architecture baseline
Scope: `numou-project`, `numou-construction`, and `numou-it`

## Decision

`numou-project` is the neutral project-management bounded context. It owns generic project lifecycle and reusable project-management primitives. Industry repositories own their specialist workflows and domain models and extend Project through published contracts. They must not fork or reimplement Project Core.

This document is the canonical ownership decision for the three repositories. Changes to ownership require an explicit architecture decision recorded here and mirrored by the affected repositories.

## Repository responsibilities

### numou-project — neutral foundation

Owns:
- Project identity, lifecycle, status transitions, ownership and membership references.
- Generic project metadata, classification, dates and configurable attributes.
- Generic work breakdown structures, tasks, subtasks and work-item relationships.
- Generic milestones, deliverables, dependencies and schedule abstractions.
- Generic project planning, baselines and progress measurements.
- Generic project risks, issues, decisions and change-control primitives where domain-neutral.
- Project/program/portfolio relationships and portfolio-level aggregation.
- Generic resource allocation references and capacity-planning abstractions.
- Project-level governance hooks, audit integration points and reporting contracts.
- Extension SPIs, integration events and compatibility policies for project extensions.

Does not own:
- Construction measurement rules, BOQ/BQ, site execution, HSE field procedures, construction contracts or payment certificates.
- Software engineering concepts such as repositories, epics/stories semantics, sprint execution, CI/CD pipelines, release engineering or source-control workflows.
- General-purpose accounting, workforce, document, identity, asset, notification or workflow engines already owned by other Numou bounded contexts.

### numou-construction — construction industry extension

Owns construction-specific models and workflows, including (where implemented and validated):
- BOQ/BQ, quantity takeoff, measurement sheets and valuation rules.
- Construction work packages, site diaries, daily reports and field execution.
- Construction contracts, subcontract administration and construction-specific claims.
- Variations, progress certificates, retention and advance recovery rules.
- Construction quality inspections, defects, HSE/site safety workflows and handover.
- Construction-specific progress measurement and cost-control rules.

Consumes Project Core for project identity, generic work breakdown, tasks, milestones, dependencies, risks and portfolio relationships. Construction may add typed extensions and specialist policies but must not create parallel generic project aggregates.

### numou-it — IT and software delivery extension

Owns IT-specific models and workflows, including:
- Product backlogs, epics, stories, defects and engineering work-item semantics.
- Agile boards, sprint planning, iteration execution and velocity rules.
- Software requirements traceability and technical delivery workflows.
- Source-control/repository links, build pipelines, CI/CD and deployment orchestration references.
- Software release/version management and environment promotion.
- IT service management capabilities such as incidents, problems, service requests and IT change enablement, subject to explicit boundary with any dedicated Numou ITSM repository.
- Technical debt, architecture decisions and software delivery metrics.

Consumes Project Core for project identity, generic work breakdown, tasks, milestones, dependencies, risks and portfolio relationships. IT-specific work items should map to or extend generic work-item contracts rather than duplicate the generic task lifecycle.

## Capability ownership matrix

| Capability | Owner | Extension/consumer |
|---|---|---|
| Project lifecycle and identity | numou-project | Construction, IT |
| Generic WBS and task lifecycle | numou-project | Construction, IT |
| Generic milestones and dependencies | numou-project | Construction, IT |
| Generic scheduling and baselines | numou-project | Construction, IT |
| Program and portfolio | numou-project | Construction, IT |
| Generic risk and issue primitives | numou-project | Construction, IT |
| Generic resource allocation contracts | numou-project | Construction, IT |
| BOQ/BQ and quantity surveying | numou-construction | Project references only |
| Site execution and site diary | numou-construction | Project references only |
| Construction contracts and claims | numou-construction | Finance integration |
| Construction QA/QC and HSE | numou-construction | Project references only |
| Backlog and sprint semantics | numou-it | Project references only |
| Source control and CI/CD delivery | numou-it | Project references only |
| Software releases and deployments | numou-it | Project references only |
| ITSM workflows | numou-it, pending boundary review | Project references only |

## Integration rules

1. Project Core owns its aggregate state and persistence. Extension repositories own only their specialist state.
2. Cross-context references use stable identifiers and explicit tenant context; do not share persistence tables or repositories.
3. Prefer versioned integration events for asynchronous propagation and explicit application ports for synchronous use cases.
4. Events must carry tenant and correlation metadata, have stable event identifiers, and support idempotent consumption.
5. Do not make Finance, Workforce, Document, Asset, Identity, Notification or Workflow mandatory dependencies of Project Core. Integrate through optional adapters/contracts.
6. Use shared Numou Foundation value objects and contracts; do not introduce duplicate Money, tenant, identity or audit primitives.
7. Industry extensions may add specialized WBS node types, work-item types, fields and policies, but must preserve generic Project invariants.
8. Do not expose internal domain entities as cross-repository API contracts. Publish versioned DTOs/events/ports.
9. Avoid bidirectional compile-time dependencies. Extensions depend on Project contracts; Project Core must not depend on Construction or IT.
10. Any capability with an existing dedicated Numou owner must be integrated rather than copied.

## Dependency direction

```text
numou-construction ─┐
                    ├──> numou-project public contracts
numou-it ───────────┘

numou-project ───────> numou-foundation contracts

numou-project ───────> optional integration SPIs
                         ├── Finance
                         ├── Workforce
                         ├── Document
                         ├── Asset
                         ├── Identity / Security
                         ├── Notification
                         └── Workflow
```

There must be no dependency from `numou-project` to `numou-construction` or `numou-it`.

## Consolidation policy

For every overlapping class, API, table, event or feature:
- Keep generic project behavior in `numou-project`.
- Keep specialist construction behavior in `numou-construction`.
- Keep specialist IT/software behavior in `numou-it`.
- Reuse an existing Numou bounded context when it already owns the capability.
- Deprecate duplicates before removal; document migration and compatibility impact.
- Preserve data and migration history. Never delete or move persisted data as part of a code-only refactor.

## Acceptance criteria

- Project Core builds and runs without Construction or IT on the classpath.
- Construction and IT can be independently installed with Project contracts.
- Tenant boundaries are enforced in all cross-context operations.
- No duplicate generic project/task aggregate is maintained by extensions.
- Contract/event compatibility and idempotency tests cover integrations.
- Each repository documents its owned capabilities and external dependencies.

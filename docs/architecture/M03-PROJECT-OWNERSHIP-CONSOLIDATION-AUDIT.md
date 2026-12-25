# M03 — Project capability ownership and consolidation audit

**Status:** evidence-based inventory; no source moves or removals in this milestone  
**Scope:** `numou-project`, `numou-construction`, `numou-it`

## Findings from the current source tree

The Project repository is not an empty placeholder. Its current source contains distinct domain and application modules for:

- Project lifecycle: create, plan, start, hold, resume, complete and cancel.
- Generic structure and execution: phases, milestones, tasks, task state, assignments and dependencies.
- Generic risk and issue lifecycle: risk register, treatment actions, issue investigation and resolution.
- Commercial project records: project contracts, change requests/orders, claims, advances and retention.
- Query/application services and in-memory repository implementations.

The canonical generic task aggregate is `project-domain/.../domain/task/ProjectTask.java`. It references project, phase, milestone and parent task by identifiers. Its own documentation explicitly leaves assignment, dependencies, comments, attachments, checklists and time entries to separate aggregates.

## Ownership decisions

| Capability | Authoritative owner | Decision |
|---|---|---|
| Project identity and lifecycle | Project | Keep |
| Generic phases and milestones | Project | Keep |
| Generic tasks/work items and lifecycle | Project | Keep |
| Generic task assignment/dependency contracts | Project | Keep; specialist extensions may add semantics |
| Generic risk register and issue lifecycle | Project | Keep generic baseline; specialist contexts own specialist risk/issue taxonomies |
| Generic portfolio and project-level scheduling/baselines | Project | Project owns reusable semantics; domain-specific controls remain extensions |
| Construction WBS, BOQ, takeoff, measurement, site plans and site controls | Construction | Keep specialist |
| Construction contracts, payment certificates, retention, advance recovery, claims and variations | Construction / Finance boundary | Needs a dedicated commercial ownership decision; do not assume generic Project commercial aggregates are the final owner |
| IT backlog, sprint, source control, CI/CD, release and deployment | IT | IT owns specialist semantics; generic project/work-item references remain Project-owned |

## Confirmed overlap requiring controlled migration

The Construction source currently contains:
- `WbsNode`, which stores project and parent identifiers, construction WBS code/type, and an optional `projectTaskId` link.
- `ConstructionPlan` and `ProjectControlBaseline`, which represent construction planning/control records associated with a project.
- Construction-specific `ChangeOrder` and `ConstructionContract` aggregates.
- A `ConstructionProjectProfile` aggregate.

The Project source contains generic `ProjectTask`, plus generic commercial `ProjectContract` and `ChangeOrder` aggregates. These similarly named records are not proven semantic duplicates: their invariants and lifecycle differ. They are classified as **boundary overlap / needs decision**, not safe-to-delete duplicates.

## Required migration sequence

1. Add Project public contracts and stable artifact publication/consumer verification.
2. Add explicit Project references to specialist records; keep specialist persistence and identifiers authoritative.
3. Map construction WBS nodes to Project work-item references only where the node represents executable work. Preserve WBS hierarchy, coding, classification and construction attributes in Construction.
4. Decide whether ConstructionPlan and ProjectControlBaseline are specialist control aggregates or should consume Project schedule/baseline contracts. Do not conflate a construction control baseline with a generic schedule baseline.
5. Decide the commercial boundary with Numou Finance and Construction owners before consolidating contracts, claims, change orders, advances or retention.
6. Introduce versioned integration events, tenant propagation, correlation/causation, inbox deduplication and transactional outbox.
7. Add data migration, compatibility and contract tests before deprecating any old API/table/event.
8. Remove duplicate code only after consumer search, data migration rehearsal and deprecation window.

## Explicit non-goals for M03

- No mass class moves or package renames.
- No deletion of Construction WBS, planning, baseline, contract or change-order aggregates.
- No IT domain implementation invented before the IT source modules exist.
- No Project dependency on Construction or IT.
- No claim that cross-repository Maven builds or published artifact resolution have been verified.

## Acceptance gates

- Project remains buildable and deployable without specialist repositories.
- Construction and IT depend only on stable Project public contracts.
- Specialist state, invariants and migrations remain with the specialist owner.
- Cross-context references are tenant-scoped and do not embed foreign aggregates.
- Contract tests cover compatibility, duplicate delivery and tenant isolation.
- Quarkus 4.x / Java compatibility is verified by CI for every affected repository.

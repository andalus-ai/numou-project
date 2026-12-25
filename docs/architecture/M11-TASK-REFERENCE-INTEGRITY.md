# M11 — Tenant-safe ProjectTask reference integrity

## Scope

Validate the optional references carried by the generic ProjectTask aggregate at the in-memory persistence boundary. This covers its owning Project, optional phase, optional milestone, and optional parent task.

## Implemented

- Added tenant-explicit lookup ports for ProjectPhase and ProjectMilestone.
- Added tenant-keyed in-memory implementations for those lookup ports.
- Task save resolves its owning Project under the supplied TenantId.
- A referenced phase or milestone must be visible under that tenant and belong to the same ProjectId as the task.
- A parent task must already exist under the same tenant and belong to the same project. Self-parenting is rejected.
- Added tests for valid references, wrong-project phase references, cross-tenant/missing references, parent visibility, and self-parenting.

## Important limits

- These are test/local-development adapters only.
- The check-then-write sequence is not atomic against concurrent deletion or mutation. Production adapters must enforce the relations transactionally.
- The phase/milestone lookup ports currently provide lookup only; their production write/query ports and persistence implementations are not part of this milestone.
- Parent validation checks immediate parent existence and same-project ownership. It does not prevent longer cycles in a multi-level task hierarchy. Cycle prevention needs an explicit hierarchy operation/transaction contract.
- A ProjectTask still carries identifiers, not TenantId. Tenant remains a trusted application/persistence concern.

## Production requirements

A relational implementation should persist tenant ownership on each row and enforce composite relations, for example:
- phase (tenant_id, project_id, phase_id) -> project (tenant_id, project_id);
- milestone (tenant_id, project_id, milestone_id) -> project;
- task (tenant_id, project_id, phase_id) -> phase;
- task (tenant_id, project_id, milestone_id) -> milestone;
- parent task (tenant_id, project_id, parent_task_id) -> task.

Use tenant-leading indexes and transactionally validate hierarchy changes. Cross-tenant and missing references should have indistinguishable external behavior where authorization policy requires it.

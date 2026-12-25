# M10 — Task-to-project tenant ownership

## Goal

A generic ProjectTask must not be stored under a tenant unless its owning
Project is visible through the tenant-scoped Project repository for that same
tenant. Tenant identity is supplied by the trusted application boundary.

## Implemented

- The tenant-scoped in-memory task adapter now requires a
  `TenantScopedProjectRepository` dependency.
- Task save resolves `task.projectId()` using the same `TenantId` supplied to
  the task repository operation.
- A missing or other-tenant Project rejects the task write with the same
  application-level outcome.
- Tests cover valid same-tenant writes, missing projects, cross-tenant project
  references, and tenant-scoped task lookup/list/delete.

## Boundaries and limitations

- This is an in-memory adapter safeguard for tests/local development, not a
  production transaction guarantee. A production adapter must enforce the
  task-to-project relation with tenant-constrained SQL and a composite
  foreign key such as `(tenant_id, project_id)`.
- The in-memory check and task insertion are not atomic with concurrent
  project deletion. Do not use this adapter to claim referential integrity
  under concurrent production writes.
- Optional phase, milestone, and parent-task references on ProjectTask are
  not yet resolved by tenant-scoped ports in this change. They require their
  own ownership-aware contracts before being accepted as authoritative links.
- Assignment and dependency aggregates are separate lifecycles and remain
  outside this change. Their ownership and reference semantics need a source
  inventory before new ports are introduced.
- Project domain objects still do not embed TenantId; tenant ownership remains
  a persistence/application boundary concern.

## Follow-up

1. Add tenant-scoped phase and milestone ports only after auditing the current
   aggregate and repository inventory.
2. Resolve optional phase/milestone/parent references within the same tenant
   and project before task writes.
3. Add a real relational adapter with tenant-leading indexes, unique
   constraints, composite foreign keys, and transaction-level isolation tests.
4. Audit independent assignment/dependency aggregates and their ownership
   rules before extending tenant contracts.

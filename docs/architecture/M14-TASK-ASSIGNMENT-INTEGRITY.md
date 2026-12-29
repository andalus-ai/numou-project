# M14 — Task assignment integrity

## Existing model and ownership

The Project domain already has a separate `TaskAssignment` aggregate. It references a
resource by `ResourceType` and UUID, supports planned/actual hours, and has an
assigned/unassigned lifecycle. M14 does not add assignee fields to `ProjectTask`
or create employee, team, supplier, vehicle, or asset master data.

The resource UUID is an opaque reference. Identity resolution, membership,
employment, team composition, supplier records, fleet/asset ownership, capacity,
availability, and workforce scheduling remain with their owning Numou modules.
Project tenant filtering is not a substitute for authorization to assign a resource.

## Implemented

- Added `TenantScopedTaskAssignmentRepository` with tenant-explicit save,
  lookup, task listing, and deletion.
- Added a tenant-keyed in-memory adapter for tests/local development.
- Assignment writes require the referenced generic Project task to be visible
  in the supplied tenant and to belong to the assignment's declared Project.
- An assignment ID cannot be reused for a different task/project/resource/role.
- Duplicate active assignments for the same tenant, task, resource type,
  resource UUID, and role are rejected. Different roles and different resources
  remain valid. Unassigned historical records do not block a later assignment.
- Added tests for missing and cross-tenant tasks, project mismatch, tenant
  visibility/deletion, duplicate active assignments, multiple roles, and
  multiple resources.

## Production requirements not solved here

The in-memory adapter is not durable production persistence. A production
implementation must validate task ownership and write the assignment in one
transaction, enforce tenant/project/task composite foreign keys, and enforce
the active-assignment uniqueness rule with a database constraint or equivalent
serialized command. It must define task-deletion behavior (restrict, cascade, or
retain historical assignments) and preserve audit history as required.

Resource existence and assignability checks require explicit contracts/adapters
to the owning resource modules; they must not be inferred from a UUID or
duplicated inside Project. Authorization remains distinct from tenant scoping.

No relational adapter, migration, resource-directory integration, capacity
planner, scheduler, or outbox integration is introduced by M14.

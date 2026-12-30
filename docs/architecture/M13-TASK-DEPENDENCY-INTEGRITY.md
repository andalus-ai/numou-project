# M13 — Task dependency integrity

## Existing model and ownership

The repository already contains a separate `TaskDependency` domain aggregate
and dependency types (finish-to-start, start-to-start, finish-to-finish, and
start-to-finish). M13 does not add dependency fields to `ProjectTask`, and
does not conflate dependencies with parent/child hierarchy.

The generic Project module owns only the relationship between generic Project
tasks. Specialist modules retain their own execution graphs and may integrate
through explicit references/contracts. Scheduling calculations, calendars,
critical-path computation, resource leveling, and automatic date changes are
not part of this persistence integrity milestone.

## Implemented

- Added `TenantScopedTaskDependencyRepository` with tenant-explicit save,
  lookup, project listing, and deletion operations.
- Added a tenant-keyed in-memory adapter for tests/local development.
- A dependency can be stored only when both endpoint tasks are visible under
  the supplied tenant and belong to the dependency's declared Project.
- Self-dependencies are rejected by the existing domain aggregate.
- Duplicate predecessor/successor edges are rejected within a tenant/project.
- The adapter treats dependencies as directed edges (predecessor -> successor)
  and rejects an edge when its successor can already reach its predecessor.
- Cycle detection uses iterative traversal and a visited set rather than
  recursive calls.
- Added tests for valid tenant-scoped edges, hidden/missing endpoints,
  cross-project references, duplicate edges, and indirect cycles.

## Production requirements not solved here

The in-memory adapter is not a durable or production persistence solution.
Although the graph check and insertion are synchronized within this adapter,
endpoint lookups and the map are not a substitute for a database transaction
or cross-process serialization.

A production implementation must:

- validate both endpoints under tenant and project in the same transaction
  as inserting the dependency;
- enforce endpoint foreign keys with tenant/project composite keys;
- enforce uniqueness for (tenant, project, predecessor, successor);
- serialize concurrent edge additions per project (or use a proven
  serializable/locking strategy) so concurrent writes cannot introduce a
  cycle;
- provide bounded dependency/ancestor traversal and explicit behavior for
  deleting a task that participates in dependencies;
- keep authorization separate from tenant filtering.

No production relational adapter, migration, scheduling engine, critical-path
calculation, or event/outbox integration is introduced by M13.

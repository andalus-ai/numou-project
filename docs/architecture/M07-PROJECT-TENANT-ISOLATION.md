# M07 — Project tenant-isolation contract

## Decision

The canonical tenant identity is `tech.kayys.numou.foundation.domain.tenant.TenantId`
from Numou Foundation. It wraps a UUID. Project must use this shared type and
must not introduce a local tenant identifier or parse arbitrary tenant strings
at repository boundaries.

Project aggregates currently do not implement Foundation's `TenantAware`,
and the current `ProjectRepository` / `ProjectTaskRepository` inherit
identifier-only operations from Foundation's generic `Repository`. Their
existing in-memory implementations therefore do not provide tenant isolation.
The generic project domain remains neutral; tenant ownership is a persistence
and application boundary concern for this milestone.

## New ports

- `TenantScopedProjectRepository` requires `TenantId` for save, lookup,
  business-number lookup, existence checks and deletion.
- `TenantScopedProjectTaskRepository` requires `TenantId` for save, lookup,
  existence checks, project listing and deletion.
- These ports intentionally do not extend the legacy unscoped repository
  interfaces. An adapter must not implement tenant scoping by loading an
  unscoped result and checking tenant ownership afterwards.

## Mandatory adapter semantics

1. Tenant identity comes from authenticated server-side execution context.
   Never accept a tenant ID from a request body as authority.
2. Every query and mutation includes tenant ID and resource ID in the same
   persistence predicate. Task listing includes tenant ID and project ID.
3. Cross-tenant and nonexistent resources are indistinguishable to callers.
4. Business-number uniqueness is scoped to `(tenant_id, project_number)`.
5. Updates/deletes must be tenant constrained; a prior authorized read is not
   a substitute for a tenant predicate on the write.
6. Relational implementations should use tenant-leading indexes and composite
   foreign keys where supported. Database row-level security may be added as
   defense in depth, not as a substitute for application predicates.
7. Tenant authorization (membership/role/capability) remains separate from
   tenant filtering and must be enforced at the application boundary.

## Migration status and explicit limitations

This change introduces the safe SPI contracts only. Existing
`ProjectRepository` and `ProjectTaskRepository` remain for compatibility,
and existing in-memory adapters remain non-production/test/local adapters.
No production relational persistence adapter or migration currently exists in
this repository, so this milestone does not claim database-enforced isolation.

Application handlers are not yet switched to these new ports. That requires
propagating the trusted Foundation `TenantId` from the runtime execution
context through command/query handlers, then removing or quarantining
identifier-only access in production wiring. Do not expose legacy repository
adapters as production multi-tenant storage.

Construction's M06 resolver can adopt these ports through a Project-owned
tenant-aware lookup adapter once the application wiring and canonical
authenticated context are available. The resolver must not convert UUIDs or
bypass the new contracts.

## Acceptance criteria for the next integration step

- Runtime supplies a verified Foundation `TenantId` and actor identity.
- Project application handlers use only tenant-explicit ports for tenant-owned
  reads and writes.
- Persistent adapters enforce tenant predicates atomically on reads and writes.
- Tests prove cross-tenant isolation for ID lookup, project-number lookup,
  task lookup/listing, update and deletion.
- Schema constraints/indexes enforce tenant-scoped business keys and
  tenant-consistent task-to-project relationships.
- Production dependency injection does not expose legacy unscoped adapters.

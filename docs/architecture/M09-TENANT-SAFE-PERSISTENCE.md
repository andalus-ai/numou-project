# M09 — Tenant-safe persistence

## Findings

The Project repository currently contains in-memory adapters only. There is no
relational/JPA/PostgreSQL adapter, migration set, or production persistence
composition to harden in this milestone. M09 therefore adds tenant-keyed
in-memory implementations for tests and local development, not a claim of
durable database isolation.

## Implemented

- `TenantScopedInMemoryProjectRepository` keys projects by
  `(TenantId, ProjectId)` and business numbers by
  `(TenantId, ProjectNumber)`.
- `TenantScopedInMemoryProjectTaskRepository` keys tasks by
  `(TenantId, ProjectTaskId)` and filters task listings by both tenant and
  project.
- Project number uniqueness is enforced within a tenant and may be reused by
  another tenant.
- Deletion is tenant-specific; deleting one tenant's resource does not delete
  another tenant's resource with the same identifier.
- Tests cover cross-tenant lookup, duplicate business keys, tenant-specific
  deletion and task listing.

## Limitations

- In-memory maps are volatile and process-local. They are not production
  persistence and do not provide transaction durability, database constraints,
  cross-process coordination, or row-level security.
- Project and task domain objects still do not carry TenantId. Ownership is
  associated by the persistence key supplied by the trusted application port.
  Application-level authorization must ensure that the task's project belongs
  to the same tenant before accepting task writes.
- The adapter does not verify task-to-project existence or phase/milestone
  ownership. Those checks belong in a tenant-aware application transaction or
  future persistence constraints.
- Existing legacy in-memory repositories remain for compatibility and should
  not be wired into tenant-facing production handlers.

## Production follow-up

A production adapter should persist tenant identity alongside each row and use:
1. `WHERE tenant_id = ? AND id = ?` for lookups and mutations;
2. unique `(tenant_id, project_number)` constraint;
3. composite foreign keys for task-to-project and related references;
4. tenant-leading indexes for project/task list access;
5. anti-enumeration behavior (cross-tenant and missing both not found);
6. transaction-level tests with two tenants and a real database.

Do not treat PostgreSQL RLS alone as the application authorization boundary.

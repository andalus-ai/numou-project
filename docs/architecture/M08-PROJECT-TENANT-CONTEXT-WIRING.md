# M08 — Project tenant-context wiring

## Runtime context

Project reuses Foundation's `ExecutionContextProvider` and
`ExecutionContext.requireTenant()`. The application must receive this context
from authenticated server-side runtime composition. Project does not parse
tenant IDs from commands, query objects, headers, or request bodies.

## Contextual repository adapters

- `ContextualProjectRepository` adapts the existing handler-facing
  `ProjectRepository` API to `TenantScopedProjectRepository`.
- `ContextualProjectTaskRepository` adapts the existing handler-facing
  `ProjectTaskRepository` API to `TenantScopedProjectTaskRepository`.
- Each method resolves the tenant synchronously before invoking asynchronous
  persistence. A missing context or tenant fails closed; no unscoped fallback
  exists in either adapter.
- Existing handlers can retain their current constructor/API while production
  dependency injection binds these contextual adapters.

## Composition requirements

Production composition must:
1. Provide an `ExecutionContextProvider` backed by the authenticated request/job
   execution context, not a caller-controlled tenant field.
2. Bind the contextual adapters as the only `ProjectRepository` and
   `ProjectTaskRepository` implementations available to tenant-facing handlers.
3. Supply implementations of the tenant-explicit ports whose database queries
   include tenant predicates atomically on every read and write.
4. Keep test-only/in-memory unscoped repositories out of production wiring.
5. Propagate the execution context through asynchronous boundaries using the
   runtime's supported context propagation mechanism. Do not assume the
   Foundation ThreadLocal holder is safe across arbitrary reactive scheduling.

## Scope and limitations

This milestone wires the Project and generic ProjectTask repository boundary.
It does not yet tenant-scope the separate ProjectPhase, ProjectMilestone,
risk/issue, finance/commercial or other specialist repository ports. Those
require their own tenant-explicit ports and migration plan; they must not be
represented as covered by this change.

The contextual adapters are safe only when production DI uses them and their
delegates enforce the M07 contract. This repository currently has no production
relational persistence implementation, so database-level isolation is still
not delivered here.

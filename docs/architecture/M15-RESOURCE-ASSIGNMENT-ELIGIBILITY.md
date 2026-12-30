# M15 — Resource assignment eligibility and reference contracts

## Purpose

M14 established tenant-scoped persistence for the existing Project
`TaskAssignment` aggregate. M15 defines the cross-context contract needed to
check whether a resource may be assigned before the application persists that
assignment.

## Contract

- `ResourceAssignmentEligibilityRequest` carries the trusted tenant and actor
  IDs, Project and task IDs, resource type and opaque resource UUID, and
  optional assignment role.
- `ResourceAssignmentEligibilityPort` is the Project-owned outbound port.
  Adapters route the request to the bounded context that owns the resource.
- `ResourceAssignmentEligibilityDecision` has three outcomes:
  - `ELIGIBLE`: owner-side checks succeeded.
  - `INELIGIBLE`: authoritative checks rejected the assignment.
  - `UNAVAILABLE`: the owner-side check could not be completed.
- Provider failures, timeouts, missing responses, and unknown outcomes must
  fail closed. They must never be treated as approval.
- Reason codes are stable machine-readable codes, not raw provider messages
  or sensitive resource details.

## Owner responsibilities

The resource-owning context is authoritative for existence, tenant membership,
resource state, assignability, and resource-specific policy. Actor authorization
must be evaluated using trusted actor context, not caller-supplied identity.
The adapter must not disclose whether a resource exists in another tenant.

Project remains authoritative for the generic task, project, and assignment
relationship. The application must independently verify that the task belongs
to the requested Project and tenant, then invoke eligibility, then persist
through `TenantScopedTaskAssignmentRepository`. These steps must be composed
with appropriate consistency handling; this SPI alone does not provide an
atomic distributed transaction.

## Boundaries and limitations

- No HR, employee, team, supplier, asset, or vehicle domain model is imported.
- Resource UUIDs remain opaque references; no resource master data is copied
  into Project.
- No concrete connector, remote protocol, cache, retry policy, or resource
  directory is selected here.
- No assignment is automatically persisted by this port.
- No availability, capacity, shift, or workforce scheduling calculation is
  implied by a positive eligibility decision.
- Existing in-memory assignment persistence remains a test/local adapter and
  does not invoke this external eligibility port automatically.

## Integration guidance

Production adapters should use versioned owner-side APIs/events and propagate
tenant, actor, correlation, and causation context. Apply bounded timeouts,
idempotent read semantics, circuit breaking where appropriate, and explicit
handling for `UNAVAILABLE`. Revalidate at the authoritative write boundary
when resource eligibility can change between check and assignment.


## M18 boundary clarification
Actor authorization to assign resources within a Project/task is handled by the
separate TaskAssignmentAuthorizationPort. ResourceAssignmentEligibilityPort
remains responsible for resource-owner facts such as resource existence,
tenant membership, assignability, and resource-side policy. Both fail closed.

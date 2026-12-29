# M16 — Assignment application orchestration

## Purpose

M16 composes the Project-owned task and assignment ports with the M15
resource-eligibility contract. It adds an application use case without moving
resource master data or resource policy into Project.

## Execution sequence

1. Resolve tenant and actor from the trusted Foundation ExecutionContext.
   Tenant and actor are intentionally absent from the command DTO.
2. Fail closed when tenant context is absent or the actor is anonymous.
3. Load the task using the tenant-scoped task repository.
4. Verify that the task belongs to the Project requested by the command.
5. Ask the resource-owning bounded context to evaluate eligibility.
6. Persist the existing TaskAssignment aggregate only for an explicit
   ELIGIBLE decision.

INELIGIBLE, UNAVAILABLE, a missing decision, a missing provider stage, or a
provider exception never results in assignment persistence.

## Ownership and consistency

- Project owns generic task/project/assignment relationships.
- The resource-owning context remains authoritative for resource existence,
  tenant membership, assignability, and resource-specific authorization.
- Resource IDs remain opaque UUID references.
- The use case does not implement capacity, availability, workforce scheduling,
  resource directory, or cross-context persistence.
- The assignment repository must independently enforce tenant/task/project
  ownership at its write boundary.
- Eligibility and persistence are not a distributed transaction. A resource
  may change state after eligibility succeeds; production owner adapters should
  revalidate at the authoritative write boundary where the business workflow
  requires stronger consistency.

## Identity compatibility

Foundation ActorId is a string identifier, so the M15 eligibility request
uses the same opaque string rather than assuming all platform actor IDs are
UUIDs. The application forwards the trusted value unchanged.

## Limitations

No HTTP/gRPC endpoint, DI binding, concrete resource-owner adapter, idempotency
key, outbox event, or production relational transaction is introduced. The
generated assignment ID means clients requiring retry-safe command semantics
will need a separately designed idempotency contract.

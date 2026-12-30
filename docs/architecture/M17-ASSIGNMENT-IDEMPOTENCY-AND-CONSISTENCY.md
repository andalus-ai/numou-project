# M17 — Assignment idempotency and persistence consistency

## Intent
M17 adds a caller-generated idempotency key and a tenant-scoped repository
operation that binds the key to one assignment intent and its persisted result.

## Contract
- The command requires an opaque UUID idempotency key. Tenant and actor remain
  resolved exclusively from trusted Foundation execution context.
- Idempotency scope is the pair (tenantId, idempotencyKey).
- Repeating the same key and same project/task/resource type/resource ID/role/
  planned-hours intent returns the original assignment.
- Reusing the key for a different intent is rejected as a conflict.
- Distinct keys do not bypass active-assignment uniqueness.
- A production adapter must atomically commit the key binding and assignment.

## Persistence invariants
The repository remains responsible for verifying that the task is visible in
the tenant and belongs to the assignment Project. Production persistence should
enforce this in the same transaction, with tenant/project/task composite foreign
keys and a unique partial index (or equivalent serialized constraint) for
active assignment identity: tenant, task, resource type, resource ID, normalized
role.

Task deletion and historical assignment retention need an explicit lifecycle
policy; this change does not silently choose cascade semantics.

## Eligibility boundary
Eligibility remains an owner-context check before the first assignment commit.
M18 adds a tenant-scoped receipt lookup after current actor/task authorization and
before eligibility. A confirmed replay returns the committed assignment without
re-running eligibility; a new command still requires owner-side eligibility.
Eligibility and persistence are not a distributed transaction. See
M18-ASSIGNMENT-TRANSACTION-BOUNDARIES.md for the transaction and concurrency contract.

## Limitations
The in-memory implementation is for tests/local development only. No relational adapter, schema migration, distributed lock, outbox, or production
idempotency retention/expiry policy is added. The M18 contract specifies the
required future database behavior but does not claim it is implemented. Production adapters must define retention and
protect keys from unbounded growth.

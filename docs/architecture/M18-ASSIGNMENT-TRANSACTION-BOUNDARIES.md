# M18 — Assignment transaction boundaries

## Scope

M18 strengthens the generic Project assignment command's retry contract and
defines the production relational persistence boundary. Project remains neutral:
resource master data, membership, eligibility policy, capacity, and scheduling
remain with their owning modules.

The repository currently has in-memory adapters only. This document is a
production implementation contract, **not** a claim that a relational adapter,
migration, or database constraint has been shipped.

## Application command sequence

1. Resolve tenant and actor only from the trusted Foundation execution context.
   Reject anonymous actors. Never accept tenant or actor identity from the
   command payload.
2. Call TaskAssignmentAuthorizationPort with the trusted tenant/actor and
   project/task references. Fail closed on denial or provider failure. Then
   resolve the task using the tenant-scoped task repository and verify that it
   belongs to the requested Project. This authorization check runs on every
   request, including a replay.
3. Build the canonical TaskAssignmentIntent from project, task, resource type,
   resource ID, normalized role, and planned hours.
4. Call findIdempotency(tenantId, key, intent):
   - REPLAY: return the original assignment; do not call the external
     eligibility provider again.
   - CONFLICT: reject with IDEMPOTENCY_KEY_REUSED.
   - ABSENT: continue to owner-side resource eligibility.
5. Fail closed if eligibility is ineligible, unavailable, null, or errors.
6. Call saveIdempotently. This operation is the concurrency authority: it
   must atomically create the assignment and its idempotency receipt. It must
   re-check the key because another request may have committed after step 4.

The lookup-before-eligibility path is safe only because the service still
re-authenticates the current actor and verifies tenant-scoped task/project
ownership before replay. Resource eligibility is not re-run for a confirmed
replay of an already committed command.

## Production transaction contract

A relational adapter must execute the following in one database transaction:

1. Insert an idempotency receipt for the tenant ID + idempotency key, protected by
   a unique constraint. The receipt records a versioned canonical request
   fingerprint and a state such as PENDING / COMPLETED.
2. If the key already exists, load the committed receipt:
   - same fingerprint and completed result: return its assignment;
   - different fingerprint: return an idempotency conflict;
   - an in-flight receipt: wait/retry according to database-specific transaction
     semantics; never create a second assignment.
3. Validate the task belongs to the supplied tenant and Project using
   tenant/project/task predicates and composite foreign keys.
4. Insert the assignment.
5. Store the resulting assignment ID in the receipt and mark it completed.
6. Commit both rows together. Any failure rolls back both.

The initial receipt insert is the serialization point for concurrent requests
using the same tenant/key. A unique-constraint loser must re-read the committed
receipt in a fresh transaction (or after savepoint recovery) and apply the
same fingerprint comparison. Do not rely on process-local locks or a
check-then-insert sequence.

## Relational schema requirements

The following is a logical schema, not a ready-to-run migration. Adapt names,
types, identity conventions, and migration tooling to the established Numou
persistence platform when that foundation is selected.

### Assignment

- Primary key: assignment ID.
- Required columns: tenant ID, project ID, task ID, resource type, resource ID,
  role key, planned hours, actual hours, status, assigned timestamp, optional
  unassigned timestamp.
- Composite foreign key (tenant_id, project_id, task_id) must reference the
  same tenant/project/task tuple in the generic Project task table.
- Tenant ID must be included in every read, update, and delete predicate.
- Resource ID is an opaque owner reference; do not add foreign keys to HR,
  asset, fleet, or supplier tables owned by other modules.

### Idempotency receipt

- Primary key: receipt ID.
- Unique key: (tenant_id, idempotency_key).
- Store a fingerprint algorithm/version, canonical request fingerprint,
  receipt state, assignment ID, created/updated timestamps, and optional
  expiry/tombstone metadata.
- Composite foreign key (tenant_id, assignment_id) references the assignment
  row, preventing a receipt from resolving to another tenant's assignment.
- Never store access tokens or credentials. Actor identity may be retained only
  when required by the audit policy; it is not part of the idempotency key.
- Retain receipts at least for the published client retry window. Expiry must
  not silently permit a late retry to create a duplicate; use tombstones or an
  explicit documented expiry policy.

### Constraints and indexes

- Unique (tenant_id, idempotency_key) on receipts.
- Unique (tenant_id, assignment_id) where needed for receipt-to-result
  integrity.
- Tenant-leading index for assignment lookups by task:
  (tenant_id, task_id, assigned_at).
- Enforce one active assignment for a task/resource/role with a database
  constraint. On PostgreSQL, a partial unique index can use
  (tenant_id, task_id, resource_type, resource_id, role_key) where status is
  ASSIGNED. Other database engines must provide an equivalent filtered
  unique constraint or serialized write strategy.
- role_key must be generated using one stable normalization rule shared by
  the domain and persistence adapter. Do not independently lowercase or trim
  roles in the database until that rule is adopted in the domain contract.
- Ensure the task table exposes a unique key on
  (tenant_id, project_id, task_id) for the composite foreign key.

## Failure and concurrency behavior

| Situation | Required result |
|---|---|
| Same tenant/key, same intent, completed receipt | Return original assignment |
| Same tenant/key, different intent | Conflict; no new assignment |
| Two concurrent first requests with same tenant/key/intent | One assignment and one receipt; both callers converge on it |
| Different keys, same active task/resource/role | One succeeds; database uniqueness rejects the other |
| Same key used by another tenant | Independent key scope; no cross-tenant visibility |
| Eligibility provider unavailable before first commit | Fail closed; no assignment or receipt marked completed |
| Assignment insert fails | Receipt and assignment both roll back |
| Process crashes before commit | Neither assignment nor completed receipt is visible |
| Process crashes after commit but before response | Retry returns the committed assignment |

Map database uniqueness conflicts to stable application error codes. Do not expose
whether a conflicting row belongs to another tenant.

## Adapter and module boundary

- The SPI owns the tenant-explicit receipt lookup, actor authorization port,
  and atomic save contract. Authorization is separate from resource eligibility.
- The in-memory adapter is test/local-only and synchronizes within one process;
  it is not evidence of cross-process atomicity or durability.
- A future relational adapter belongs in the persistence infrastructure selected
  by Numou's platform, not as a new ad-hoc ORM stack in this module.
- Keep resource eligibility as an owner-side port. Do not hold a database
  transaction open while calling a remote eligibility provider.
- Assignment events and an outbox are deliberately deferred. When introduced,
  write the outbox row in the same transaction as the assignment and receipt.

## Verification still required

- Implement the production adapter and versioned migration in the chosen
  persistence module.
- Add real-database integration tests for tenant isolation, concurrent
  same-key requests, conflicting fingerprints, active-assignment uniqueness,
  rollback, and crash/retry behavior.
- Run module Maven tests and the repository CI workflow before treating these
  guarantees as production-ready.

# M12 — Task hierarchy integrity

## Goal

Keep the generic Project task parent relation a tenant- and project-local,
acyclic hierarchy. Construction WBS and IT-specific planning structures
remain owned by their specialist modules; this contract applies only to
generic `ProjectTask` parent links.

## Implemented

The tenant-scoped in-memory task adapter now walks the proposed parent chain
before saving a task:

- rejects a direct or indirect cycle, including an update that would close a
  longer cycle;
- requires every ancestor to exist under the same tenant and owning project;
- tracks visited task identifiers and fails closed if an already-corrupt
  ancestor chain contains a cycle;
- does not mutate stored state when validation fails.

The adapter remains a test/local-development implementation. The regression
test creates a root and child, then attempts to update the root beneath its
own descendant and verifies the update is rejected without replacing the
stored child relation.

## Production requirements not solved here

This check is not concurrency-safe. Two concurrent writes can each validate
against an earlier state and jointly create a cycle. A production relational
adapter must enforce hierarchy changes atomically, for example by locking the
project's task hierarchy (or a project-level hierarchy version) in a
transaction before validating and updating.

A durable implementation should also:

- constrain parent foreign keys by tenant and project, not only task ID;
- use recursive queries with cycle detection and explicit depth/resource
  limits, or a maintained closure table with transactional updates;
- define deletion behavior for parents with children (restrict, cascade, or
  explicit reparenting);
- provide bounded descendant/ancestor queries rather than loading an
  unbounded project graph;
- preserve tenant authorization separately from tenant filtering.

No production database adapter, migration, hierarchy query API, or atomic
reparent command is introduced by this milestone.

## Verification

A regression test was added. Maven tests/build and GitHub Actions have not
been run or verified as part of this change.

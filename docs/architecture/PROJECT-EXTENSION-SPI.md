# Project Extension SPI

Status: initial public contract, M02
Module: `numou-project-spi`

## Purpose

Provide stable, technology-neutral contracts for optional industry extensions such as `numou-construction` and `numou-it`. Project Core does not import, instantiate or depend on those repositories.

## Contract packages

- `spi.extension`: extension descriptor and contributed work-item type metadata.
- `spi.contract`: stable cross-context references to projects and work items.
- `spi.event`: versioned integration-event metadata and generic lifecycle events.

## Extension registration

An extension implements `ProjectExtension`, provides a stable namespaced `extensionId`, and declares its contributed work-item types. Type keys must be globally unique and namespaced (examples: `construction.work-package`, `it.epic`, `it.story`, `it.sprint`).

The descriptor is metadata only. It does not transfer ownership of specialist state to Project. Construction and IT continue to own their aggregates, repositories, application services and migrations.

## Reference contracts

`ProjectReference` and `WorkItemReference` include `tenantId` as part of the identity context. Consumers must never resolve a referenced identifier without enforcing the tenant boundary. These DTOs are not domain entities and must not expose persistence models.

## Event contract rules

- Integration events are separate from internal domain events.
- Event IDs are stable and unique.
- Include occurrence time, tenant ID, correlation ID and schema version.
- Include causation ID when an event is caused by another event/command.
- Consumers must be idempotent using event ID.
- Use additive, backward-compatible changes within a schema version; breaking changes require a new versioned event type.
- Publish through an outbox in the same transaction as the state change; retries must not create duplicate consumer effects.
- The current V1 event records are contract definitions, not a claim that an outbox publisher is already implemented.

## Generic versus specialist events

Project emits generic project/work-item lifecycle events. Extensions emit specialist events from their own bounded contexts (for example, a construction valuation accepted or an IT release deployed). Do not add industry-specific fields or event names to Project Core.

## Dependency direction

```text
numou-construction ─┐
                    ├──> numou-project-spi
numou-it ──────────┘

numou-project-domain / application / adapters
        └──────────> numou-project-spi (where required)
```

Extensions may depend on the public SPI and required domain/application contracts. Project Core must not depend on Construction or IT.

## Current limitations and follow-up

- Tenant ID is represented as UUID in this initial contract; align it with the canonical Numou Foundation tenant identifier after checking the capability catalog.
- Runtime extension discovery, duplicate type-key rejection and extension compatibility enforcement are follow-up implementation tasks.
- The current contracts do not yet provide a generic persistence port for specialist data. Specialist data remains owned by the extension.
- Integration event publication/outbox implementation is a separate reliability milestone.

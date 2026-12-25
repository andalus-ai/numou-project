# Project extension SPI

Status: initial contract, version 1.

## Purpose
Allow an optional industry module to contribute domain capabilities while keeping numou-project neutral. The extension owns its aggregates, commands, state transitions, persistence, authorization rules and events. Project owns only generic project lifecycle and an optional link to an extension-owned resource.

## Public contracts
Package tech.kayys.numou.project.spi.extension:
- ProjectExtension: marker/descriptor contract implemented by an extension module.
- ProjectExtensionDescriptor: stable lowercase key, positive contract version and display name.
- ProjectExtensionReference: neutral reference from a Project ID to an extension-owned resource. It contains no industry model or arbitrary payload.

Package tech.kayys.numou.project.spi.port:
- ProjectExtensionLinkStore: persistence port for references only. Implementation belongs to Project's adapter/runtime composition.

## Identity and key rules
- Stable lowercase dotted/kebab keys, e.g. construction.site, construction.commercial, it.delivery, it.itsm.
- Resource type is a stable extension-owned type key, e.g. site, boq, release, incident.
- Resource ID is opaque to Project. Project must not parse it or load the referenced aggregate.
- Contract version is a positive integer. Incompatible changes require a new major contract version and explicit compatibility/migration plan.
- Never use display names as identifiers.

## Lifecycle and deletion
Removing a Project-extension link removes only the link. It must not cascade-delete the extension-owned resource. Project archival/deletion policies must be explicit and coordinated through versioned integration events or application workflows; never use cross-context database cascades.

## Tenant and authorization
The store implementation must use trusted tenant and actor context established by the application/runtime boundary. A Project ID or extension resource ID supplied by a caller is not authorization. Enforce tenant-scoped uniqueness and access checks. Do not add tenant identity to this SPI until the canonical Numou tenant-context contract is selected.

## Dependency direction
Project publishes the SPI. Construction and IT may depend on the published SPI artifact; Project must not depend on either industry repository. Do not import extension implementation classes into Project. Verify artifact publication and clean external Maven resolution before wiring dependencies.

## Deliberate non-goals for v1
- No arbitrary JSON metadata bag.
- No industry-specific fields on Project or ProjectTask.
- No generic plugin classloader or runtime discovery framework.
- No shared persistence tables for extension aggregates.
- No event-envelope replacement in this change; versioned integration event envelopes are a separate reliability milestone.
- No claim that link-store persistence is implemented until an adapter and database constraints are supplied.

## Compatibility
The initial SPI is additive. Existing Project commands, aggregates and lifecycle events remain unchanged. Extensions must tolerate absent optional references and must not make Project-only deployment depend on an industry module.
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

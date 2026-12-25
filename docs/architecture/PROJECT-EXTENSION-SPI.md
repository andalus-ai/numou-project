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

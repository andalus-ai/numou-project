# Project extension SPI

Status: initial contract, version 1.

## Purpose

Allow optional industry modules to contribute domain capabilities while keeping
`numou-project` neutral. The extension owns its aggregates, commands, state
transitions, persistence, authorization rules and events. Project owns only
generic project lifecycle and optional references to extension-owned resources.

## Public contracts

Package `tech.kayys.numou.project.spi.extension`:
- `ProjectExtension`: extension descriptor contract.
- `ProjectExtensionDescriptor`: stable lowercase key, contract version and display name.
- `ProjectExtensionReference`: neutral reference to an extension-owned resource.

Package `tech.kayys.numou.project.spi.port`:
- `ProjectExtensionLinkStore`: persistence port for references only.

## Identity and key rules

- Use stable lowercase namespaced keys such as `construction.site`, `construction.commercial`, `it.delivery` and `it.itsm`.
- Resource IDs are opaque to Project. Project must not parse them or load specialist aggregates.
- Breaking contract changes require a new version and explicit compatibility plan.
- Never use display names as identifiers.

## Lifecycle and deletion

Removing a Project-extension link removes only the link. It must not cascade-delete
the extension-owned resource. Coordinate archival/deletion through explicit
application workflows or versioned integration events, never cross-context DB cascades.

## Tenant and authorization

Use the canonical Foundation `TenantId` and trusted tenant/actor context from
the application/runtime boundary. The canonical type is
`tech.kayys.numou.foundation.domain.tenant.TenantId` (UUID-backed).
A Project ID or extension resource ID supplied by a caller is not authorization.
Enforce tenant-scoped lookup and uniqueness separately from membership/role checks.
See `M07-PROJECT-TENANT-ISOLATION.md` for repository requirements.

## Dependency direction

Project publishes the SPI. Construction and IT may depend on the published SPI;
Project must not depend on either industry repository. Do not import extension
implementation classes into Project.

## Deliberate non-goals

- No arbitrary JSON metadata bag or industry-specific fields on Project.
- No generic plugin classloader or runtime discovery framework in this contract.
- No shared persistence tables for extension aggregates.
- No claim that link-store persistence or outbox publication exists until adapters
  and transactional database constraints are implemented.

## Compatibility

The SPI is additive. Existing Project commands, aggregates and lifecycle events
remain unchanged. Extensions must tolerate absent optional references and must
not make Project-only deployment depend on an industry module.

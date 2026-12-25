# Numou Project

Industry-neutral project and portfolio management capability for the Numou ecosystem.

## Ownership

This repository owns generic project lifecycle, project identity, work items/tasks, WBS, phases, milestones, dependencies, scheduling, portfolio, generic resource assignments, risk/governance and reporting contracts.

Industry-specific behavior belongs in [numou-construction](https://github.com/andalus-ai/numou-construction) (BOQ, quantity surveying, site execution, construction contracts, variations, claims, certification, HSE, QA/QC and handover) and [numou-it](https://github.com/andalus-ai/numou-it) (software delivery, backlogs, sprints, releases, deployments and IT service management).

Finance, Workforce, Document, Asset, Identity, Security and other shared capabilities remain with their canonical Numou owners. Integrate through public contracts and versioned events; do not duplicate their models or persistence.

Before changing domain boundaries, follow the ownership rules above. Extension authors must also follow [Project Extension SPI v1](docs/architecture/PROJECT-EXTENSION-SPI.md).

## Modules
- project-domain: domain model and invariants.
- project-application: use cases and orchestration.
- project-spi: ports and extension contracts.
- project-adapter: infrastructure adapters.

Keep domain code independent of Quarkus, persistence vendors, transports and industry modules. Optional integrations remain optional.

## Build
This is a Maven multi-module project. Use the Numou parent/platform versions configured by the root POM. For independent checkouts, verify the declared parent POM is resolvable before treating the build as reproducible.

## Consolidation policy
Do not move or delete code based only on package names. Audit consumers, persistence, migrations, events, APIs and tests first. Preserve tenant isolation, idempotency, revision history and compatibility. A Maven coordinate is not proof of publication or external resolvability.


See [M03 Project–Construction ownership audit](docs/architecture/M03-PROJECT-CONSTRUCTION-OWNERSHIP-AUDIT.md) before changing commercial, cost or construction-specific capabilities.

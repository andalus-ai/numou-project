package tech.kayys.numou.project.spi.port;

import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.phase.ProjectPhase;
import tech.kayys.numou.project.domain.phase.ProjectPhaseId;
import java.util.Optional;
import java.util.concurrent.CompletionStage;

/** Tenant-explicit lookup for project phases. */
public interface TenantScopedProjectPhaseRepository {
    CompletionStage<Optional<ProjectPhase>> findById(TenantId tenantId, ProjectPhaseId phaseId);
}

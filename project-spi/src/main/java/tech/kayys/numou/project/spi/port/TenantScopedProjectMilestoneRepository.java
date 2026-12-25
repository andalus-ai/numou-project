package tech.kayys.numou.project.spi.port;

import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.milestone.ProjectMilestone;
import tech.kayys.numou.project.domain.milestone.ProjectMilestoneId;
import java.util.Optional;
import java.util.concurrent.CompletionStage;

/** Tenant-explicit lookup for project milestones. */
public interface TenantScopedProjectMilestoneRepository {
    CompletionStage<Optional<ProjectMilestone>> findById(TenantId tenantId, ProjectMilestoneId milestoneId);
}

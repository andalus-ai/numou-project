package tech.kayys.numou.project.adapter.memory;

import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.milestone.ProjectMilestone;
import tech.kayys.numou.project.domain.milestone.ProjectMilestoneId;
import tech.kayys.numou.project.spi.port.TenantScopedProjectMilestoneRepository;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;

/** Tenant-keyed milestone lookup adapter for tests and local development only. */
public final class TenantScopedInMemoryProjectMilestoneRepository implements TenantScopedProjectMilestoneRepository {
    private record Key(TenantId tenantId, ProjectMilestoneId milestoneId) {}
    private final Map<Key, ProjectMilestone> milestones = new ConcurrentHashMap<>();

    public CompletionStage<ProjectMilestone> save(TenantId tenantId, ProjectMilestone milestone) {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(milestone, "milestone cannot be null");
        milestones.put(new Key(tenantId, milestone.id()), milestone);
        return CompletableFuture.completedFuture(milestone);
    }

    @Override
    public CompletionStage<Optional<ProjectMilestone>> findById(TenantId tenantId, ProjectMilestoneId milestoneId) {
        return CompletableFuture.completedFuture(Optional.ofNullable(milestones.get(new Key(
                Objects.requireNonNull(tenantId, "tenantId cannot be null"),
                Objects.requireNonNull(milestoneId, "milestoneId cannot be null")))));
    }
}

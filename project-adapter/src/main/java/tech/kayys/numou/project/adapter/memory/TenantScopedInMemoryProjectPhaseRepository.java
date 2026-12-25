package tech.kayys.numou.project.adapter.memory;

import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.phase.ProjectPhase;
import tech.kayys.numou.project.domain.phase.ProjectPhaseId;
import tech.kayys.numou.project.spi.port.TenantScopedProjectPhaseRepository;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;

/** Tenant-keyed phase lookup adapter for tests and local development only. */
public final class TenantScopedInMemoryProjectPhaseRepository implements TenantScopedProjectPhaseRepository {
    private record Key(TenantId tenantId, ProjectPhaseId phaseId) {}
    private final Map<Key, ProjectPhase> phases = new ConcurrentHashMap<>();

    public CompletionStage<ProjectPhase> save(TenantId tenantId, ProjectPhase phase) {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(phase, "phase cannot be null");
        phases.put(new Key(tenantId, phase.id()), phase);
        return CompletableFuture.completedFuture(phase);
    }

    @Override
    public CompletionStage<Optional<ProjectPhase>> findById(TenantId tenantId, ProjectPhaseId phaseId) {
        return CompletableFuture.completedFuture(Optional.ofNullable(phases.get(new Key(
                Objects.requireNonNull(tenantId, "tenantId cannot be null"),
                Objects.requireNonNull(phaseId, "phaseId cannot be null")))));
    }
}

package tech.kayys.numou.project.adapter.memory;

import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.project.Project;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.project.ProjectNumber;
import tech.kayys.numou.project.spi.port.TenantScopedProjectRepository;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tenant-keyed in-memory implementation for tests and local development only.
 *
 * <p>All keys include tenant identity. This adapter is not a production
 * persistence implementation and provides no durable storage or database
 * constraints.</p>
 */
public final class TenantScopedInMemoryProjectRepository implements TenantScopedProjectRepository {

    private record ProjectKey(TenantId tenantId, ProjectId projectId) {}
    private record NumberKey(TenantId tenantId, ProjectNumber projectNumber) {}

    private final Map<ProjectKey, Project> projects = new ConcurrentHashMap<>();
    private final Map<NumberKey, ProjectId> idsByNumber = new ConcurrentHashMap<>();

    @Override
    public synchronized CompletionStage<Project> save(TenantId tenantId, Project project) {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(project, "project cannot be null");

        var key = new ProjectKey(tenantId, project.id());
        var numberKey = new NumberKey(tenantId, project.projectNumber());
        var conflictingId = idsByNumber.get(numberKey);
        if (conflictingId != null && !conflictingId.equals(project.id())) {
            throw new IllegalStateException("Project number already exists in tenant");
        }

        var previous = projects.put(key, project);
        if (previous != null && !previous.projectNumber().equals(project.projectNumber())) {
            idsByNumber.remove(new NumberKey(tenantId, previous.projectNumber()), project.id());
        }
        idsByNumber.put(numberKey, project.id());
        return CompletableFuture.completedFuture(project);
    }

    @Override
    public CompletionStage<Optional<Project>> findById(TenantId tenantId, ProjectId projectId) {
        return CompletableFuture.completedFuture(Optional.ofNullable(
                projects.get(new ProjectKey(
                        Objects.requireNonNull(tenantId, "tenantId cannot be null"),
                        Objects.requireNonNull(projectId, "projectId cannot be null")
                ))
        ));
    }

    @Override
    public CompletionStage<Optional<Project>> findByNumber(TenantId tenantId, ProjectNumber number) {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(number, "number cannot be null");
        var id = idsByNumber.get(new NumberKey(tenantId, number));
        return CompletableFuture.completedFuture(
                id == null ? Optional.empty() : Optional.ofNullable(projects.get(new ProjectKey(tenantId, id)))
        );
    }

    @Override
    public CompletionStage<Boolean> existsById(TenantId tenantId, ProjectId projectId) {
        return CompletableFuture.completedFuture(projects.containsKey(new ProjectKey(
                Objects.requireNonNull(tenantId, "tenantId cannot be null"),
                Objects.requireNonNull(projectId, "projectId cannot be null")
        )));
    }

    @Override
    public synchronized CompletionStage<Void> deleteById(TenantId tenantId, ProjectId projectId) {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(projectId, "projectId cannot be null");
        var removed = projects.remove(new ProjectKey(tenantId, projectId));
        if (removed != null) {
            idsByNumber.remove(new NumberKey(tenantId, removed.projectNumber()), projectId);
        }
        return CompletableFuture.completedFuture(null);
    }
}

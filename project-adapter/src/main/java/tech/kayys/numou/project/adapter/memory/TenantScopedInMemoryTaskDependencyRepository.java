package tech.kayys.numou.project.adapter.memory;

import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.task.ProjectTask;
import tech.kayys.numou.project.domain.task.ProjectTaskId;
import tech.kayys.numou.project.domain.task.TaskDependency;
import tech.kayys.numou.project.domain.task.TaskDependencyId;
import tech.kayys.numou.project.spi.port.TenantScopedProjectTaskRepository;
import tech.kayys.numou.project.spi.port.TenantScopedTaskDependencyRepository;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tenant-keyed in-memory dependency adapter for tests and local development.
 * It is not a durable production adapter.
 */
public final class TenantScopedInMemoryTaskDependencyRepository
        implements TenantScopedTaskDependencyRepository {

    private record DependencyKey(TenantId tenantId, TaskDependencyId dependencyId) {}

    private final TenantScopedProjectTaskRepository tasks;
    private final Map<DependencyKey, TaskDependency> dependencies = new ConcurrentHashMap<>();

    public TenantScopedInMemoryTaskDependencyRepository(TenantScopedProjectTaskRepository tasks) {
        this.tasks = Objects.requireNonNull(tasks, "tasks cannot be null");
    }

    @Override
    public CompletionStage<TaskDependency> save(TenantId tenantId, TaskDependency dependency) {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(dependency, "dependency cannot be null");

        return tasks.findById(tenantId, dependency.predecessorTaskId()).thenCombine(
                tasks.findById(tenantId, dependency.successorTaskId()),
                (predecessor, successor) -> {
                    ProjectTask before = requireTask(predecessor, "Predecessor");
                    ProjectTask after = requireTask(successor, "Successor");
                    if (!before.projectId().equals(dependency.projectId())
                            || !after.projectId().equals(dependency.projectId())) {
                        throw new IllegalArgumentException(
                                "Both dependency tasks must belong to the same tenant and project");
                    }
                    synchronized (this) {
                        var key = new DependencyKey(tenantId, dependency.id());
                        if (dependencies.containsKey(key)) {
                            throw new IllegalArgumentException("Task dependency id already exists in tenant");
                        }
                        validateEdge(tenantId, dependency);
                        dependencies.put(key, dependency);
                    }
                    return dependency;
                });
    }

    private static ProjectTask requireTask(Optional<ProjectTask> task, String role) {
        return task.orElseThrow(() -> new IllegalArgumentException(
                role + " task is not available in tenant"));
    }

    /**
     * A dependency edge points predecessor -> successor. Adding u -> v is
     * invalid exactly when v can already reach u. Traversal is iterative and
     * visited-set bounded, so malformed legacy graphs cannot recurse forever.
     */
    private void validateEdge(TenantId tenantId, TaskDependency candidate) {
        for (var entry : dependencies.entrySet()) {
            var existing = entry.getValue();
            if (entry.getKey().tenantId().equals(tenantId)
                    && existing.projectId().equals(candidate.projectId())
                    && existing.predecessorTaskId().equals(candidate.predecessorTaskId())
                    && existing.successorTaskId().equals(candidate.successorTaskId())) {
                throw new IllegalArgumentException("Task dependency already exists");
            }
        }

        var pending = new ArrayDeque<ProjectTaskId>();
        var visited = new HashSet<ProjectTaskId>();
        pending.add(candidate.successorTaskId());

        while (!pending.isEmpty()) {
            var current = pending.removeFirst();
            if (current.equals(candidate.predecessorTaskId())) {
                throw new IllegalArgumentException("Task dependency graph cannot contain a cycle");
            }
            if (!visited.add(current)) {
                continue;
            }
            for (var entry : dependencies.entrySet()) {
                var existing = entry.getValue();
                if (entry.getKey().tenantId().equals(tenantId)
                        && existing.projectId().equals(candidate.projectId())
                        && existing.predecessorTaskId().equals(current)) {
                    pending.addLast(existing.successorTaskId());
                }
            }
        }
    }

    @Override
    public CompletionStage<Optional<TaskDependency>> findById(
            TenantId tenantId, TaskDependencyId dependencyId) {
        return CompletableFuture.completedFuture(Optional.ofNullable(dependencies.get(
                new DependencyKey(
                        Objects.requireNonNull(tenantId, "tenantId cannot be null"),
                        Objects.requireNonNull(dependencyId, "dependencyId cannot be null")))));
    }

    @Override
    public CompletionStage<List<TaskDependency>> findByProjectId(TenantId tenantId, ProjectId projectId) {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(projectId, "projectId cannot be null");
        var result = dependencies.entrySet().stream()
                .filter(entry -> entry.getKey().tenantId().equals(tenantId))
                .map(Map.Entry::getValue)
                .filter(edge -> edge.projectId().equals(projectId))
                .sorted(Comparator.comparing(edge -> edge.id().value()))
                .toList();
        return CompletableFuture.completedFuture(result);
    }

    @Override
    public CompletionStage<Void> deleteById(TenantId tenantId, TaskDependencyId dependencyId) {
        dependencies.remove(new DependencyKey(
                Objects.requireNonNull(tenantId, "tenantId cannot be null"),
                Objects.requireNonNull(dependencyId, "dependencyId cannot be null")));
        return CompletableFuture.completedFuture(null);
    }
}

package tech.kayys.numou.project.adapter.memory;

import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.task.ProjectTask;
import tech.kayys.numou.project.domain.task.ProjectTaskId;
import tech.kayys.numou.project.spi.port.TenantScopedProjectRepository;
import tech.kayys.numou.project.spi.port.TenantScopedProjectPhaseRepository;
import tech.kayys.numou.project.spi.port.TenantScopedProjectMilestoneRepository;
import tech.kayys.numou.project.spi.port.TenantScopedProjectTaskRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.HashSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;

/** Tenant-keyed in-memory task adapter for tests/local development only. */
public final class TenantScopedInMemoryProjectTaskRepository implements TenantScopedProjectTaskRepository {
    private record TaskKey(TenantId tenantId, ProjectTaskId taskId) {}

    private final TenantScopedProjectRepository projects;
    private final TenantScopedProjectPhaseRepository phases;
    private final TenantScopedProjectMilestoneRepository milestones;
    private final Map<TaskKey, ProjectTask> tasks = new ConcurrentHashMap<>();

    public TenantScopedInMemoryProjectTaskRepository(
            TenantScopedProjectRepository projects,
            TenantScopedProjectPhaseRepository phases,
            TenantScopedProjectMilestoneRepository milestones) {
        this.projects = Objects.requireNonNull(projects, "projects cannot be null");
        this.phases = Objects.requireNonNull(phases, "phases cannot be null");
        this.milestones = Objects.requireNonNull(milestones, "milestones cannot be null");
    }

    @Override
    public CompletionStage<ProjectTask> save(TenantId tenantId, ProjectTask task) {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(task, "task cannot be null");
        return projects.findById(tenantId, task.projectId()).thenCompose(project -> {
            if (project.isEmpty()) {
                return CompletableFuture.failedFuture(new IllegalArgumentException(
                        "Task project is not available in tenant"));
            }
            return validatePhase(tenantId, task)
                    .thenCompose(ignored -> validateMilestone(tenantId, task))
                    .thenApply(ignored -> {
                        validateParent(tenantId, task);
                        tasks.put(new TaskKey(tenantId, task.id()), task);
                        return task;
                    });
        });
    }

    private CompletionStage<Void> validatePhase(TenantId tenantId, ProjectTask task) {
        if (task.phaseId() == null) return CompletableFuture.completedFuture(null);
        return phases.findById(tenantId, task.phaseId()).thenApply(phase -> {
            if (phase.isEmpty() || !phase.get().projectId().equals(task.projectId())) {
                throw new IllegalArgumentException("Task phase is not available in the same tenant and project");
            }
            return null;
        });
    }

    private CompletionStage<Void> validateMilestone(TenantId tenantId, ProjectTask task) {
        if (task.milestoneId() == null) return CompletableFuture.completedFuture(null);
        return milestones.findById(tenantId, task.milestoneId()).thenApply(milestone -> {
            if (milestone.isEmpty() || !milestone.get().projectId().equals(task.projectId())) {
                throw new IllegalArgumentException("Task milestone is not available in the same tenant and project");
            }
            return null;
        });
    }

    /**
     * Walk the proposed parent chain before writing. Besides rejecting a
     * direct self-parent, this prevents an update from closing an indirect
     * cycle (A -> B -> ... -> A). The visited set also fails closed if
     * pre-existing/corrupt data already contains a cycle.
     *
     * <p>This is an in-memory validation only; concurrent writes require an
     * atomic transaction/locking strategy in a durable adapter.</p>
     */
    private void validateParent(TenantId tenantId, ProjectTask task) {
        var nextParentId = task.parentTaskId();
        var visited = new java.util.HashSet<ProjectTaskId>();

        while (nextParentId != null) {
            if (nextParentId.equals(task.id())) {
                throw new IllegalArgumentException("Task hierarchy cannot contain a cycle");
            }
            if (!visited.add(nextParentId)) {
                throw new IllegalStateException("Existing task hierarchy contains a cycle");
            }

            var parent = tasks.get(new TaskKey(tenantId, nextParentId));
            if (parent == null || !parent.projectId().equals(task.projectId())) {
                throw new IllegalArgumentException(
                        "Parent task is not available in the same tenant and project");
            }
            nextParentId = parent.parentTaskId();
        }
    }

    @Override
    public CompletionStage<Optional<ProjectTask>> findById(TenantId tenantId, ProjectTaskId taskId) {
        return CompletableFuture.completedFuture(Optional.ofNullable(tasks.get(new TaskKey(
                Objects.requireNonNull(tenantId, "tenantId cannot be null"),
                Objects.requireNonNull(taskId, "taskId cannot be null")))));
    }

    @Override
    public CompletionStage<Boolean> existsById(TenantId tenantId, ProjectTaskId taskId) {
        return CompletableFuture.completedFuture(tasks.containsKey(new TaskKey(
                Objects.requireNonNull(tenantId, "tenantId cannot be null"),
                Objects.requireNonNull(taskId, "taskId cannot be null"))));
    }

    @Override
    public CompletionStage<List<ProjectTask>> findByProjectId(TenantId tenantId, ProjectId projectId) {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(projectId, "projectId cannot be null");
        var found = tasks.entrySet().stream()
                .filter(entry -> entry.getKey().tenantId().equals(tenantId))
                .map(Map.Entry::getValue)
                .filter(task -> task.projectId().equals(projectId))
                .sorted(Comparator.comparing(task -> task.taskNumber().value()))
                .toList();
        return CompletableFuture.completedFuture(found);
    }

    @Override
    public CompletionStage<Void> deleteById(TenantId tenantId, ProjectTaskId taskId) {
        tasks.remove(new TaskKey(
                Objects.requireNonNull(tenantId, "tenantId cannot be null"),
                Objects.requireNonNull(taskId, "taskId cannot be null")));
        return CompletableFuture.completedFuture(null);
    }
}

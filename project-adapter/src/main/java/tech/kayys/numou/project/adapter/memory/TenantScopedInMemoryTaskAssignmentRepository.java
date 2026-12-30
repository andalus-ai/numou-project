package tech.kayys.numou.project.adapter.memory;

import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.task.AssignmentStatus;
import tech.kayys.numou.project.domain.task.ProjectTask;
import tech.kayys.numou.project.domain.task.ProjectTaskId;
import tech.kayys.numou.project.domain.task.TaskAssignment;
import tech.kayys.numou.project.domain.task.TaskAssignmentId;
import tech.kayys.numou.project.spi.assignment.TaskAssignmentIdempotencyLookup;
import tech.kayys.numou.project.spi.assignment.TaskAssignmentIntent;
import tech.kayys.numou.project.spi.port.TenantScopedProjectTaskRepository;
import tech.kayys.numou.project.spi.port.TenantScopedTaskAssignmentRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;

/** Tenant-keyed in-memory adapter for tests/local development only. */
public final class TenantScopedInMemoryTaskAssignmentRepository
        implements TenantScopedTaskAssignmentRepository {

    private record AssignmentKey(TenantId tenantId, TaskAssignmentId assignmentId) {}
    private record CommandKey(TenantId tenantId, UUID idempotencyKey) {}
    private record CommandResult(TaskAssignmentIntent intent, TaskAssignment assignment) {}

    private final TenantScopedProjectTaskRepository tasks;
    private final Map<AssignmentKey, TaskAssignment> assignments = new ConcurrentHashMap<>();
    private final Map<CommandKey, CommandResult> commandResults = new ConcurrentHashMap<>();

    public TenantScopedInMemoryTaskAssignmentRepository(TenantScopedProjectTaskRepository tasks) {
        this.tasks = Objects.requireNonNull(tasks, "tasks cannot be null");
    }

    @Override
    public CompletionStage<TaskAssignment> save(TenantId tenantId, TaskAssignment assignment) {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(assignment, "assignment cannot be null");

        return tasks.findById(tenantId, assignment.taskId()).thenApply(found -> {
            ProjectTask task = requireTask(found);
            if (!task.projectId().equals(assignment.projectId())) {
                throw new IllegalArgumentException(
                        "Assigned task must belong to the assignment project in the same tenant");
            }

            synchronized (this) {
                var key = new AssignmentKey(tenantId, assignment.id());
                TaskAssignment current = assignments.get(key);
                if (current != null && (!current.taskId().equals(assignment.taskId())
                        || !current.projectId().equals(assignment.projectId())
                        || current.resourceType() != assignment.resourceType()
                        || !current.resourceId().equals(assignment.resourceId())
                        || !Objects.equals(current.role(), assignment.role()))) {
                    throw new IllegalArgumentException(
                            "An assignment id cannot be reused for a different assignment");
                }

                assertNoActiveDuplicate(tenantId, assignment);
                assignments.put(key, assignment);
            }
            return assignment;
        });
    }

    @Override
    public CompletionStage<TaskAssignmentIdempotencyLookup> findIdempotency(
            TenantId tenantId, UUID idempotencyKey, TaskAssignmentIntent intent) {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey cannot be null");
        Objects.requireNonNull(intent, "intent cannot be null");
        synchronized (this) {
            CommandResult result = commandResults.get(new CommandKey(tenantId, idempotencyKey));
            if (result == null) return CompletableFuture.completedFuture(TaskAssignmentIdempotencyLookup.absent());
            if (!result.intent().equals(intent))
                return CompletableFuture.completedFuture(TaskAssignmentIdempotencyLookup.conflict());
            return CompletableFuture.completedFuture(TaskAssignmentIdempotencyLookup.replay(result.assignment()));
        }
    }

    @Override
    public CompletionStage<TaskAssignment> saveIdempotently(
            TenantId tenantId, UUID idempotencyKey, TaskAssignment assignment) {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey cannot be null");
        Objects.requireNonNull(assignment, "assignment cannot be null");
        return tasks.findById(tenantId, assignment.taskId()).thenApply(found -> {
            ProjectTask task = requireTask(found);
            if (!task.projectId().equals(assignment.projectId())) {
                throw new IllegalArgumentException(
                        "Assigned task must belong to the assignment project in the same tenant");
            }
            TaskAssignmentIntent intent = intentOf(assignment);
            synchronized (this) {
                CommandKey key = new CommandKey(tenantId, idempotencyKey);
                CommandResult previous = commandResults.get(key);
                if (previous != null) {
                    if (!previous.intent().equals(intent)) {
                        throw new IllegalArgumentException(
                                "Idempotency key was already used for a different assignment intent");
                    }
                    return previous.assignment();
                }
                AssignmentKey assignmentKey = new AssignmentKey(tenantId, assignment.id());
                if (assignments.containsKey(assignmentKey))
                    throw new IllegalArgumentException("Assignment id already exists");

                assertNoActiveDuplicate(tenantId, assignment);
                assignments.put(assignmentKey, assignment);
                commandResults.put(key, new CommandResult(intent, assignment));
                return assignment;
            }
        });
    }

    private void assertNoActiveDuplicate(TenantId tenantId, TaskAssignment assignment) {
        if (assignment.status() != AssignmentStatus.ASSIGNED) return;
        boolean duplicate = assignments.entrySet().stream()
                .filter(entry -> entry.getKey().tenantId().equals(tenantId))
                .map(Map.Entry::getValue)
                .anyMatch(existing -> !existing.id().equals(assignment.id())
                        && existing.status() == AssignmentStatus.ASSIGNED
                        && existing.taskId().equals(assignment.taskId())
                        && existing.resourceType() == assignment.resourceType()
                        && existing.resourceId().equals(assignment.resourceId())
                        && Objects.equals(existing.role(), assignment.role()));
        if (duplicate) throw new IllegalArgumentException(
                "The resource already has an active assignment for this task and role");
    }

    private static TaskAssignmentIntent intentOf(TaskAssignment assignment) {
        return new TaskAssignmentIntent(assignment.projectId(), assignment.taskId(),
                assignment.resourceType(), assignment.resourceId(), assignment.role(), assignment.plannedHours());
    }

    private static ProjectTask requireTask(Optional<ProjectTask> task) {
        return task.orElseThrow(() -> new IllegalArgumentException(
                "Assigned task is not available in tenant"));
    }

    @Override
    public CompletionStage<Optional<TaskAssignment>> findById(
            TenantId tenantId, TaskAssignmentId assignmentId) {
        return CompletableFuture.completedFuture(Optional.ofNullable(assignments.get(
                new AssignmentKey(
                        Objects.requireNonNull(tenantId, "tenantId cannot be null"),
                        Objects.requireNonNull(assignmentId, "assignmentId cannot be null")))));
    }

    @Override
    public CompletionStage<List<TaskAssignment>> findByTaskId(
            TenantId tenantId, ProjectTaskId taskId) {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(taskId, "taskId cannot be null");
        var found = assignments.entrySet().stream()
                .filter(entry -> entry.getKey().tenantId().equals(tenantId))
                .map(Map.Entry::getValue)
                .filter(assignment -> assignment.taskId().equals(taskId))
                .sorted(Comparator.comparing(assignment -> assignment.id().value()))
                .toList();
        return CompletableFuture.completedFuture(found);
    }

    @Override
    public CompletionStage<Void> deleteById(TenantId tenantId, TaskAssignmentId assignmentId) {
        assignments.remove(new AssignmentKey(
                Objects.requireNonNull(tenantId, "tenantId cannot be null"),
                Objects.requireNonNull(assignmentId, "assignmentId cannot be null")));
        return CompletableFuture.completedFuture(null);
    }
}

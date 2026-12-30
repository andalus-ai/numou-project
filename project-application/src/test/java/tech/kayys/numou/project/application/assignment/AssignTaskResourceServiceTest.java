package tech.kayys.numou.project.application.assignment;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.foundation.application.context.ActorId;
import tech.kayys.numou.foundation.application.context.ExecutionContext;
import tech.kayys.numou.foundation.application.context.ExecutionContextProvider;
import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.task.*;
import tech.kayys.numou.project.spi.assignment.ResourceAssignmentEligibilityDecision;
import tech.kayys.numou.project.spi.assignment.ResourceAssignmentEligibilityRequest;
import tech.kayys.numou.project.spi.assignment.TaskAssignmentIdempotencyLookup;
import tech.kayys.numou.project.spi.assignment.TaskAssignmentIntent;
import tech.kayys.numou.project.spi.port.*;

import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class AssignTaskResourceServiceTest {

    @Test
    void eligibleResourceIsPersistedOnlyAfterTaskOwnershipAndEligibilityChecks() {
        TenantId tenant = TenantId.of(UUID.randomUUID());
        ProjectId projectId = ProjectId.generate();
        ProjectTask task = task(projectId);
        var taskStore = new TaskStore(task);
        var assignmentStore = new AssignmentStore(taskStore);
        ResourceAssignmentEligibilityRequest[] observed = new ResourceAssignmentEligibilityRequest[1];

        ResourceAssignmentEligibilityPort eligibility = request -> {
            observed[0] = request;
            return CompletableFuture.completedFuture(ResourceAssignmentEligibilityDecision.eligible());
        };
        var service = service(tenant, "trusted-actor-7", taskStore, eligibility, assignmentStore);

        var result = service.assign(command(projectId, task.id())).toCompletableFuture().join();

        assertEquals(task.id(), result.taskId());
        assertEquals("trusted-actor-7", observed[0].actorId());
        assertEquals(tenant, observed[0].tenantId());
        assertEquals(1, assignmentStore.saved.size());
    }

    @Test
    void ineligibleResourceIsNeverPersisted() {
        TenantId tenant = TenantId.of(UUID.randomUUID());
        ProjectId projectId = ProjectId.generate();
        ProjectTask task = task(projectId);
        var taskStore = new TaskStore(task);
        var assignmentStore = new AssignmentStore(taskStore);
        ResourceAssignmentEligibilityPort eligibility = request ->
                CompletableFuture.completedFuture(
                        ResourceAssignmentEligibilityDecision.ineligible("NOT_ASSIGNABLE"));
        var service = service(tenant, "trusted-actor-7", taskStore, eligibility, assignmentStore);

        assertThrows(CompletionException.class,
                () -> service.assign(command(projectId, task.id())).toCompletableFuture().join());
        assertTrue(assignmentStore.saved.isEmpty());
    }

    @Test
    void taskFromAnotherProjectIsRejectedBeforeEligibility() {
        TenantId tenant = TenantId.of(UUID.randomUUID());
        ProjectTask task = task(ProjectId.generate());
        var taskStore = new TaskStore(task);
        var assignmentStore = new AssignmentStore(taskStore);
        boolean[] called = {false};
        ResourceAssignmentEligibilityPort eligibility = request -> {
            called[0] = true;
            return CompletableFuture.completedFuture(ResourceAssignmentEligibilityDecision.eligible());
        };
        var service = service(tenant, "trusted-actor-7", taskStore, eligibility, assignmentStore);

        assertThrows(CompletionException.class,
                () -> service.assign(command(ProjectId.generate(), task.id())).toCompletableFuture().join());
        assertFalse(called[0]);
        assertTrue(assignmentStore.saved.isEmpty());
    }


    @Test
    void retryReturnsStoredAssignmentWithoutCallingEligibilityAgain() {
        TenantId tenant = TenantId.of(UUID.randomUUID());
        ProjectId projectId = ProjectId.generate();
        ProjectTask task = task(projectId);
        var taskStore = new TaskStore(task);
        var assignmentStore = new AssignmentStore(taskStore);
        var original = TaskAssignment.assign(TaskAssignmentId.newId(), projectId, task.id(),
                ResourceType.EMPLOYEE, UUID.randomUUID(), "Reviewer", 4.0);
        assignmentStore.lookup = TaskAssignmentIdempotencyLookup.replay(original);
        boolean[] eligibilityCalled = {false};
        ResourceAssignmentEligibilityPort eligibility = request -> {
            eligibilityCalled[0] = true;
            return CompletableFuture.failedFuture(new IllegalStateException("provider should not be called"));
        };
        var service = service(tenant, "trusted-actor-7", taskStore, eligibility, assignmentStore);
        var command = new AssignTaskResourceCommand(UUID.randomUUID(), projectId, task.id(),
                ResourceType.EMPLOYEE, original.resourceId(), "Reviewer", 4.0);

        var result = service.assign(command).toCompletableFuture().join();

        assertSame(original, result);
        assertFalse(eligibilityCalled[0]);
        assertTrue(assignmentStore.saved.isEmpty());
    }

    @Test
    void reusedKeyWithDifferentIntentIsRejectedBeforeEligibility() {
        TenantId tenant = TenantId.of(UUID.randomUUID());
        ProjectId projectId = ProjectId.generate();
        ProjectTask task = task(projectId);
        var taskStore = new TaskStore(task);
        var assignmentStore = new AssignmentStore(taskStore);
        assignmentStore.lookup = TaskAssignmentIdempotencyLookup.conflict();
        boolean[] eligibilityCalled = {false};
        ResourceAssignmentEligibilityPort eligibility = request -> {
            eligibilityCalled[0] = true;
            return CompletableFuture.completedFuture(ResourceAssignmentEligibilityDecision.eligible());
        };
        var service = service(tenant, "trusted-actor-7", taskStore, eligibility, assignmentStore);

        assertThrows(CompletionException.class,
                () -> service.assign(command(projectId, task.id())).toCompletableFuture().join());
        assertFalse(eligibilityCalled[0]);
        assertTrue(assignmentStore.saved.isEmpty());
    }

    @Test
    void unauthorizedActorCannotReceiveAnIdempotentReplay() {
        TenantId tenant = TenantId.of(UUID.randomUUID());
        ProjectId projectId = ProjectId.generate();
        ProjectTask task = task(projectId);
        var taskStore = new TaskStore(task);
        var assignmentStore = new AssignmentStore(taskStore);
        var original = TaskAssignment.assign(TaskAssignmentId.newId(), projectId, task.id(),
                ResourceType.EMPLOYEE, UUID.randomUUID(), "Reviewer", 4.0);
        assignmentStore.lookup = TaskAssignmentIdempotencyLookup.replay(original);
        ExecutionContext context = ExecutionContext.builder()
                .tenantId(tenant).actorId(ActorId.of("trusted-actor-7")).build();
        var service = new AssignTaskResourceService(() -> context, taskStore,
                request -> CompletableFuture.completedFuture(ResourceAssignmentEligibilityDecision.eligible()),
                request -> CompletableFuture.completedFuture(false), assignmentStore);

        assertThrows(CompletionException.class,
                () -> service.assign(new AssignTaskResourceCommand(UUID.randomUUID(), projectId, task.id(),
                        ResourceType.EMPLOYEE, original.resourceId(), "Reviewer", 4.0))
                        .toCompletableFuture().join());
        assertTrue(assignmentStore.saved.isEmpty());
    }

    private static AssignTaskResourceService service(
            TenantId tenant, String actor, TaskStore tasks,
            ResourceAssignmentEligibilityPort eligibility, AssignmentStore assignments) {
        ExecutionContext context = ExecutionContext.builder()
                .tenantId(tenant).actorId(ActorId.of(actor)).build();
        ExecutionContextProvider provider = () -> context;
        return new AssignTaskResourceService(provider, tasks, eligibility,
                request -> CompletableFuture.completedFuture(true), assignments);
    }

    private static AssignTaskResourceCommand command(ProjectId projectId, ProjectTaskId taskId) {
        return new AssignTaskResourceCommand(UUID.randomUUID(), projectId, taskId, ResourceType.EMPLOYEE,
                UUID.randomUUID(), "Reviewer", 4.0);
    }

    private static ProjectTask task(ProjectId projectId) {
        return ProjectTask.create(ProjectTaskId.newId(), projectId, null, null, null,
                TaskNumber.of("TASK-1"), "Review deliverable", null,
                TaskType.WORK, TaskPriority.NORMAL, null);
    }

    private static final class TaskStore implements TenantScopedProjectTaskRepository {
        private final ProjectTask task;
        private TaskStore(ProjectTask task) { this.task = task; }
        @Override public CompletionStage<ProjectTask> save(TenantId tenant, ProjectTask value) {
            return CompletableFuture.completedFuture(value);
        }
        @Override public CompletionStage<Optional<ProjectTask>> findById(TenantId tenant, ProjectTaskId id) {
            return CompletableFuture.completedFuture(task.id().equals(id) ? Optional.of(task) : Optional.empty());
        }
        @Override public CompletionStage<Boolean> existsById(TenantId tenant, ProjectTaskId id) {
            return CompletableFuture.completedFuture(task.id().equals(id));
        }
        @Override public CompletionStage<List<ProjectTask>> findByProjectId(TenantId tenant, ProjectId id) {
            return CompletableFuture.completedFuture(task.projectId().equals(id) ? List.of(task) : List.of());
        }
        @Override public CompletionStage<Void> deleteById(TenantId tenant, ProjectTaskId id) {
            return CompletableFuture.completedFuture(null);
        }
    }

    private static final class AssignmentStore implements TenantScopedTaskAssignmentRepository {
        private final TaskStore tasks;
        private final List<TaskAssignment> saved = new ArrayList<>();
        private TaskAssignmentIdempotencyLookup lookup = TaskAssignmentIdempotencyLookup.absent();
        private AssignmentStore(TaskStore tasks) { this.tasks = tasks; }
        @Override public CompletionStage<TaskAssignmentIdempotencyLookup> findIdempotency(
                TenantId tenant, UUID key, TaskAssignmentIntent intent) {
            return CompletableFuture.completedFuture(lookup);
        }
        @Override public CompletionStage<TaskAssignment> save(TenantId tenant, TaskAssignment assignment) {
            saved.add(assignment);
            return CompletableFuture.completedFuture(assignment);
        }
        @Override public CompletionStage<TaskAssignment> saveIdempotently(TenantId tenant, UUID key, TaskAssignment assignment) { return save(tenant, assignment); }
        @Override public CompletionStage<Optional<TaskAssignment>> findById(TenantId tenant, TaskAssignmentId id) {
            return CompletableFuture.completedFuture(saved.stream().filter(a -> a.id().equals(id)).findFirst());
        }
        @Override public CompletionStage<List<TaskAssignment>> findByTaskId(TenantId tenant, ProjectTaskId id) {
            return CompletableFuture.completedFuture(saved.stream().filter(a -> a.taskId().equals(id)).toList());
        }
        @Override public CompletionStage<Void> deleteById(TenantId tenant, TaskAssignmentId id) {
            saved.removeIf(a -> a.id().equals(id));
            return CompletableFuture.completedFuture(null);
        }
    }
}

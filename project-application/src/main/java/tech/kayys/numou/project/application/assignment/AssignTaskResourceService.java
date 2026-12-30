package tech.kayys.numou.project.application.assignment;

import tech.kayys.numou.foundation.application.context.ExecutionContext;
import tech.kayys.numou.foundation.application.context.ExecutionContextProvider;
import tech.kayys.numou.foundation.application.result.ApplicationError;
import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.task.TaskAssignment;
import tech.kayys.numou.project.domain.task.TaskAssignmentId;
import tech.kayys.numou.project.spi.assignment.ResourceAssignmentEligibilityDecision;
import tech.kayys.numou.project.spi.assignment.ResourceAssignmentEligibilityRequest;
import tech.kayys.numou.project.spi.assignment.TaskAssignmentIdempotencyLookup;
import tech.kayys.numou.project.spi.assignment.TaskAssignmentIntent;
import tech.kayys.numou.project.spi.assignment.TaskAssignmentAuthorizationRequest;
import tech.kayys.numou.project.spi.port.ResourceAssignmentEligibilityPort;
import tech.kayys.numou.project.spi.port.TaskAssignmentAuthorizationPort;
import tech.kayys.numou.project.spi.port.TenantScopedProjectTaskRepository;
import tech.kayys.numou.project.spi.port.TenantScopedTaskAssignmentRepository;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/** Coordinates tenant-scoped task ownership, retry resolution, eligibility and persistence. */
public final class AssignTaskResourceService {
    private final ExecutionContextProvider executionContext;
    private final TenantScopedProjectTaskRepository tasks;
    private final ResourceAssignmentEligibilityPort eligibility;
    private final TaskAssignmentAuthorizationPort authorization;
    private final TenantScopedTaskAssignmentRepository assignments;

    public AssignTaskResourceService(ExecutionContextProvider executionContext,
            TenantScopedProjectTaskRepository tasks, ResourceAssignmentEligibilityPort eligibility,
            TaskAssignmentAuthorizationPort authorization, TenantScopedTaskAssignmentRepository assignments) {
        this.executionContext = Objects.requireNonNull(executionContext);
        this.tasks = Objects.requireNonNull(tasks);
        this.eligibility = Objects.requireNonNull(eligibility);
        this.authorization = Objects.requireNonNull(authorization);
        this.assignments = Objects.requireNonNull(assignments);
    }

    public CompletionStage<TaskAssignment> assign(AssignTaskResourceCommand command) {
        Objects.requireNonNull(command);
        ExecutionContext context = Objects.requireNonNull(executionContext.current(),
                "active execution context cannot be null");
        TenantId tenantId = context.requireTenant();
        String actorId = context.actorId().value();
        if ("anonymous".equals(actorId))
            return failed("ACTOR_CONTEXT_REQUIRED", "A trusted actor is required to assign a resource");

        TaskAssignmentAuthorizationRequest authorizationRequest =
                new TaskAssignmentAuthorizationRequest(tenantId, actorId, command.projectId(), command.taskId());
        CompletionStage<Boolean> authorizationStage;
        try {
            authorizationStage = Objects.requireNonNull(authorization.authorize(authorizationRequest));
        } catch (RuntimeException failure) {
            return failed("TASK_ASSIGNMENT_AUTHORIZATION_UNAVAILABLE",
                    "Task assignment authorization could not be verified");
        }
        return authorizationStage.handle((allowed, failure) -> {
            if (failure != null || allowed == null)
                throw ApplicationError.of("TASK_ASSIGNMENT_AUTHORIZATION_UNAVAILABLE",
                        "Task assignment authorization could not be verified").toException();
            return allowed;
        }).thenCompose(allowed -> {
            if (!allowed)
                return failed("TASK_ASSIGNMENT_FORBIDDEN", "Actor is not authorized to assign resources to this task");
            return tasks.findById(tenantId, command.taskId()).thenCompose(found -> {
                var task = found.orElseThrow(() -> ApplicationError.of("PROJECT_TASK_NOT_FOUND",
                        "Task is not available in the active tenant").toException());
                if (!task.projectId().equals(command.projectId()))
                    throw ApplicationError.of("PROJECT_TASK_OWNERSHIP_MISMATCH",
                            "Task does not belong to the requested project").toException();

                TaskAssignmentIntent intent = new TaskAssignmentIntent(command.projectId(), command.taskId(),
                        command.resourceType(), command.resourceId(), command.role(), command.plannedHours());
                return assignments.findIdempotency(tenantId, command.idempotencyKey(), intent)
                        .thenCompose(lookup -> resolveLookup(lookup, tenantId, actorId, command));
            });
        });
    }

    private CompletionStage<TaskAssignment> resolveLookup(TaskAssignmentIdempotencyLookup lookup,
            TenantId tenantId, String actorId, AssignTaskResourceCommand command) {
        if (lookup.status() == TaskAssignmentIdempotencyLookup.Status.REPLAY)
            return CompletableFuture.completedFuture(lookup.assignment().orElseThrow());
        if (lookup.status() == TaskAssignmentIdempotencyLookup.Status.CONFLICT)
            return failed("IDEMPOTENCY_KEY_REUSED",
                    "The idempotency key was already used for a different assignment intent");

        var request = new ResourceAssignmentEligibilityRequest(tenantId, actorId, command.projectId(),
                command.taskId(), command.resourceType(), command.resourceId(), command.role());
        CompletionStage<ResourceAssignmentEligibilityDecision> stage;
        try {
            stage = Objects.requireNonNull(eligibility.evaluate(request));
        } catch (RuntimeException failure) {
            return failed("RESOURCE_ELIGIBILITY_UNAVAILABLE", "Resource eligibility could not be verified");
        }
        return stage.handle((decision, failure) -> {
            if (failure != null || decision == null)
                throw ApplicationError.of("RESOURCE_ELIGIBILITY_UNAVAILABLE",
                        "Resource eligibility could not be verified").toException();
            return decision;
        }).thenCompose(decision -> {
            if (decision.status() == ResourceAssignmentEligibilityDecision.Status.INELIGIBLE)
                return failed("RESOURCE_NOT_ELIGIBLE", "Resource is not eligible for this task");
            if (decision.status() == ResourceAssignmentEligibilityDecision.Status.UNAVAILABLE)
                return failed("RESOURCE_ELIGIBILITY_UNAVAILABLE", "Resource eligibility could not be verified");
            TaskAssignment assignment = TaskAssignment.assign(TaskAssignmentId.newId(), command.projectId(),
                    command.taskId(), command.resourceType(), command.resourceId(), command.role(),
                    command.plannedHours());
            return assignments.saveIdempotently(tenantId, command.idempotencyKey(), assignment);
        });
    }

    private static <T> CompletionStage<T> failed(String code, String message) {
        return CompletableFuture.failedFuture(ApplicationError.of(code, message).toException());
    }
}

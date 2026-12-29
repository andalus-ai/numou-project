package tech.kayys.numou.project.application.assignment;

import tech.kayys.numou.foundation.application.context.ExecutionContext;
import tech.kayys.numou.foundation.application.context.ExecutionContextProvider;
import tech.kayys.numou.foundation.application.result.ApplicationError;
import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.task.TaskAssignment;
import tech.kayys.numou.project.domain.task.TaskAssignmentId;
import tech.kayys.numou.project.spi.assignment.ResourceAssignmentEligibilityDecision;
import tech.kayys.numou.project.spi.assignment.ResourceAssignmentEligibilityRequest;
import tech.kayys.numou.project.spi.port.ResourceAssignmentEligibilityPort;
import tech.kayys.numou.project.spi.port.TenantScopedProjectTaskRepository;
import tech.kayys.numou.project.spi.port.TenantScopedTaskAssignmentRepository;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/**
 * Coordinates generic task ownership, owner-side resource eligibility, and
 * tenant-scoped assignment persistence. Tenant and actor identity only come
 * from the trusted Foundation execution context.
 */
public final class AssignTaskResourceService {

    private final ExecutionContextProvider executionContext;
    private final TenantScopedProjectTaskRepository tasks;
    private final ResourceAssignmentEligibilityPort eligibility;
    private final TenantScopedTaskAssignmentRepository assignments;

    public AssignTaskResourceService(
            ExecutionContextProvider executionContext,
            TenantScopedProjectTaskRepository tasks,
            ResourceAssignmentEligibilityPort eligibility,
            TenantScopedTaskAssignmentRepository assignments) {
        this.executionContext = Objects.requireNonNull(executionContext, "executionContext cannot be null");
        this.tasks = Objects.requireNonNull(tasks, "tasks cannot be null");
        this.eligibility = Objects.requireNonNull(eligibility, "eligibility cannot be null");
        this.assignments = Objects.requireNonNull(assignments, "assignments cannot be null");
    }

    public CompletionStage<TaskAssignment> assign(AssignTaskResourceCommand command) {
        Objects.requireNonNull(command, "command cannot be null");

        ExecutionContext context = Objects.requireNonNull(
                executionContext.current(), "active execution context cannot be null");
        TenantId tenantId = context.requireTenant();
        String actorId = context.actorId().value();
        if ("anonymous".equals(actorId)) {
            return failed("ACTOR_CONTEXT_REQUIRED", "A trusted actor is required to assign a resource");
        }

        return tasks.findById(tenantId, command.taskId()).thenCompose(found -> {
            var task = found.orElseThrow(() -> ApplicationError.of(
                    "PROJECT_TASK_NOT_FOUND", "Task is not available in the active tenant").toException());

            if (!task.projectId().equals(command.projectId())) {
                throw ApplicationError.of(
                        "PROJECT_TASK_OWNERSHIP_MISMATCH",
                        "Task does not belong to the requested project").toException();
            }

            var request = new ResourceAssignmentEligibilityRequest(
                    tenantId,
                    actorId,
                    command.projectId(),
                    command.taskId(),
                    command.resourceType(),
                    command.resourceId(),
                    command.role());

            CompletionStage<ResourceAssignmentEligibilityDecision> decisionStage;
            try {
                decisionStage = Objects.requireNonNull(
                        eligibility.evaluate(request), "eligibility provider returned no stage");
            } catch (RuntimeException failure) {
                return failed("RESOURCE_ELIGIBILITY_UNAVAILABLE",
                        "Resource eligibility could not be verified");
            }

            return decisionStage.handle((decision, failure) -> {
                if (failure != null || decision == null) {
                    throw ApplicationError.of(
                            "RESOURCE_ELIGIBILITY_UNAVAILABLE",
                            "Resource eligibility could not be verified").toException();
                }
                return decision;
            }).thenCompose(decision -> {
                if (decision.status() == ResourceAssignmentEligibilityDecision.Status.INELIGIBLE) {
                    return failed("RESOURCE_NOT_ELIGIBLE", "Resource is not eligible for this task");
                }
                if (decision.status() == ResourceAssignmentEligibilityDecision.Status.UNAVAILABLE) {
                    return failed("RESOURCE_ELIGIBILITY_UNAVAILABLE",
                            "Resource eligibility could not be verified");
                }

                TaskAssignment assignment = TaskAssignment.assign(
                        TaskAssignmentId.newId(),
                        command.projectId(),
                        command.taskId(),
                        command.resourceType(),
                        command.resourceId(),
                        command.role(),
                        command.plannedHours());
                return assignments.save(tenantId, assignment);
            });
        });
    }

    private static <T> CompletionStage<T> failed(String code, String message) {
        return CompletableFuture.failedFuture(ApplicationError.of(code, message).toException());
    }
}

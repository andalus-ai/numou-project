package tech.kayys.numou.project.adapter.memory;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.project.Project;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.project.ProjectNumber;
import tech.kayys.numou.project.domain.project.ProjectType;
import tech.kayys.numou.project.domain.task.ProjectTask;
import tech.kayys.numou.project.domain.task.ProjectTaskId;
import tech.kayys.numou.project.domain.task.ResourceType;
import tech.kayys.numou.project.domain.task.TaskAssignment;
import tech.kayys.numou.project.domain.task.TaskAssignmentId;
import tech.kayys.numou.project.domain.task.TaskNumber;
import tech.kayys.numou.project.domain.task.TaskPriority;
import tech.kayys.numou.project.domain.task.TaskType;
import tech.kayys.numou.project.spi.assignment.TaskAssignmentIdempotencyLookup;
import tech.kayys.numou.project.spi.assignment.TaskAssignmentIntent;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TenantScopedInMemoryTaskAssignmentRepositoryTest {
    private static final TenantId TENANT_A =
            TenantId.of(UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));
    private static final TenantId TENANT_B =
            TenantId.of(UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"));

    private record Fixture(
            ProjectId projectId,
            TenantScopedInMemoryProjectTaskRepository tasks,
            TenantScopedInMemoryTaskAssignmentRepository assignments) {}

    private Fixture fixture() {
        var projects = new TenantScopedInMemoryProjectRepository();
        var tasks = new TenantScopedInMemoryProjectTaskRepository(
                projects,
                new TenantScopedInMemoryProjectPhaseRepository(),
                new TenantScopedInMemoryProjectMilestoneRepository());
        var projectId = ProjectId.generate();
        projects.save(TENANT_A, Project.create(
                projectId, ProjectNumber.of("PRJ-ASG"), "Assignment project",
                ProjectType.CAPITAL_CIP, null)).toCompletableFuture().join();
        return new Fixture(projectId, tasks, new TenantScopedInMemoryTaskAssignmentRepository(tasks));
    }

    private static ProjectTask task(ProjectTaskId id, ProjectId projectId) {
        return ProjectTask.create(id, projectId, null, null, null,
                TaskNumber.of("TSK-" + id.value().toString().substring(0, 8)),
                "Assignment task", null, TaskType.WORK, TaskPriority.NORMAL, null);
    }

    private static TaskAssignment assignment(
            ProjectId projectId, ProjectTaskId taskId, UUID resourceId, String role) {
        return TaskAssignment.assign(TaskAssignmentId.newId(), projectId, taskId,
                ResourceType.EMPLOYEE, resourceId, role, 8.0);
    }

    @Test
    void savesOnlyWhenTaskExistsInSameTenantAndProject() {
        var f = fixture();
        var taskId = ProjectTaskId.newId();
        f.tasks().save(TENANT_A, task(taskId, f.projectId())).toCompletableFuture().join();

        var valid = assignment(f.projectId(), taskId, UUID.randomUUID(), "Reviewer");
        f.assignments().save(TENANT_A, valid).toCompletableFuture().join();
        assertTrue(f.assignments().findById(TENANT_A, valid.id()).toCompletableFuture().join().isPresent());

        assertThrows(IllegalArgumentException.class, () -> f.assignments()
                .save(TENANT_B, assignment(f.projectId(), taskId, UUID.randomUUID(), "Reviewer"))
                .toCompletableFuture().join());

        var otherProject = ProjectId.generate();
        var wrongProjectAssignment = assignment(otherProject, taskId, UUID.randomUUID(), "Reviewer");
        assertThrows(IllegalArgumentException.class, () -> f.assignments()
                .save(TENANT_A, wrongProjectAssignment).toCompletableFuture().join());
    }

    @Test
    void isolatesQueriesAndDeletionByTenant() {
        var f = fixture();
        var taskId = ProjectTaskId.newId();
        f.tasks().save(TENANT_A, task(taskId, f.projectId())).toCompletableFuture().join();
        var saved = assignment(f.projectId(), taskId, UUID.randomUUID(), "Inspector");
        f.assignments().save(TENANT_A, saved).toCompletableFuture().join();

        assertEquals(1, f.assignments().findByTaskId(TENANT_A, taskId).toCompletableFuture().join().size());
        assertTrue(f.assignments().findByTaskId(TENANT_B, taskId).toCompletableFuture().join().isEmpty());
        f.assignments().deleteById(TENANT_B, saved.id()).toCompletableFuture().join();
        assertTrue(f.assignments().findById(TENANT_A, saved.id()).toCompletableFuture().join().isPresent());
        f.assignments().deleteById(TENANT_A, saved.id()).toCompletableFuture().join();
        assertTrue(f.assignments().findById(TENANT_A, saved.id()).toCompletableFuture().join().isEmpty());
    }

    @Test
    void preventsDuplicateActiveResourceAssignmentButAllowsDifferentRoles() {
        var f = fixture();
        var taskId = ProjectTaskId.newId();
        f.tasks().save(TENANT_A, task(taskId, f.projectId())).toCompletableFuture().join();
        var resourceId = UUID.randomUUID();

        f.assignments().save(TENANT_A,
                assignment(f.projectId(), taskId, resourceId, "Reviewer")).toCompletableFuture().join();
        assertThrows(IllegalArgumentException.class, () -> f.assignments().save(TENANT_A,
                assignment(f.projectId(), taskId, resourceId, "Reviewer")).toCompletableFuture().join());

        f.assignments().save(TENANT_A,
                assignment(f.projectId(), taskId, resourceId, "Approver")).toCompletableFuture().join();
        assertEquals(2, f.assignments().findByTaskId(TENANT_A, taskId).toCompletableFuture().join().size());
    }

    @Test
    void allowsMultipleResourcesAndRejectsMissingTask() {
        var f = fixture();
        var taskId = ProjectTaskId.newId();
        f.tasks().save(TENANT_A, task(taskId, f.projectId())).toCompletableFuture().join();
        f.assignments().save(TENANT_A,
                assignment(f.projectId(), taskId, UUID.randomUUID(), "Contributor")).toCompletableFuture().join();
        f.assignments().save(TENANT_A,
                assignment(f.projectId(), taskId, UUID.randomUUID(), "Contributor")).toCompletableFuture().join();
        assertEquals(2, f.assignments().findByTaskId(TENANT_A, taskId).toCompletableFuture().join().size());

        assertThrows(IllegalArgumentException.class, () -> f.assignments().save(TENANT_A,
                assignment(f.projectId(), ProjectTaskId.newId(), UUID.randomUUID(), "Contributor"))
                .toCompletableFuture().join());
    }

    @Test
    void idempotentRetryReturnsOriginalAssignmentAndDoesNotDuplicate() {
        var f = fixture();
        var taskId = ProjectTaskId.newId();
        f.tasks().save(TENANT_A, task(taskId, f.projectId())).toCompletableFuture().join();
        var key = UUID.randomUUID();
        var resourceId = UUID.randomUUID();
        var first = assignment(f.projectId(), taskId, resourceId, "Reviewer");
        var retry = assignment(f.projectId(), taskId, resourceId, "Reviewer");

        var saved = f.assignments().saveIdempotently(TENANT_A, key, first).toCompletableFuture().join();
        var replayed = f.assignments().saveIdempotently(TENANT_A, key, retry).toCompletableFuture().join();

        var intent = new TaskAssignmentIntent(f.projectId(), taskId, ResourceType.EMPLOYEE,
                resourceId, "Reviewer", 8.0);
        var lookup = f.assignments().findIdempotency(TENANT_A, key, intent).toCompletableFuture().join();
        var conflict = f.assignments().findIdempotency(TENANT_A, key,
                new TaskAssignmentIntent(f.projectId(), taskId, ResourceType.EMPLOYEE,
                        UUID.randomUUID(), "Reviewer", 8.0)).toCompletableFuture().join();

        assertEquals(TaskAssignmentIdempotencyLookup.Status.REPLAY, lookup.status());
        assertSame(saved, lookup.assignment().orElseThrow());
        assertEquals(TaskAssignmentIdempotencyLookup.Status.CONFLICT, conflict.status());
        assertSame(saved, replayed);
        assertEquals(1, f.assignments().findByTaskId(TENANT_A, taskId).toCompletableFuture().join().size());
    }

    @Test
    void idempotencyKeyCannotBeReusedForDifferentIntent() {
        var f = fixture();
        var taskId = ProjectTaskId.newId();
        f.tasks().save(TENANT_A, task(taskId, f.projectId())).toCompletableFuture().join();
        var key = UUID.randomUUID();
        f.assignments().saveIdempotently(TENANT_A, key,
                assignment(f.projectId(), taskId, UUID.randomUUID(), "Reviewer")).toCompletableFuture().join();

        assertThrows(IllegalArgumentException.class, () -> f.assignments().saveIdempotently(TENANT_A, key,
                assignment(f.projectId(), taskId, UUID.randomUUID(), "Approver")).toCompletableFuture().join());
    }

    @Test
    void idempotencyKeysAreTenantScoped() {
        var f = fixture();
        var taskId = ProjectTaskId.newId();
        f.tasks().save(TENANT_A, task(taskId, f.projectId())).toCompletableFuture().join();
        var key = UUID.randomUUID();
        var assignmentA = assignment(f.projectId(), taskId, UUID.randomUUID(), "Reviewer");
        f.assignments().saveIdempotently(TENANT_A, key, assignmentA).toCompletableFuture().join();

        assertThrows(IllegalArgumentException.class, () -> f.assignments().saveIdempotently(TENANT_B, key,
                assignment(f.projectId(), taskId, UUID.randomUUID(), "Reviewer")).toCompletableFuture().join());
    }

}

package tech.kayys.numou.project.adapter.memory;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.project.Project;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.project.ProjectNumber;
import tech.kayys.numou.project.domain.project.ProjectType;
import tech.kayys.numou.project.domain.task.ProjectTask;
import tech.kayys.numou.project.domain.task.ProjectTaskId;
import tech.kayys.numou.project.domain.task.TaskDependency;
import tech.kayys.numou.project.domain.task.TaskDependencyId;
import tech.kayys.numou.project.domain.task.TaskDependencyType;
import tech.kayys.numou.project.domain.task.TaskNumber;
import tech.kayys.numou.project.domain.task.TaskPriority;
import tech.kayys.numou.project.domain.task.TaskType;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TenantScopedInMemoryTaskDependencyRepositoryTest {
    private static final TenantId TENANT_A =
            TenantId.of(UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));
    private static final TenantId TENANT_B =
            TenantId.of(UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"));

    private record Fixture(
            ProjectId projectId,
            TenantScopedInMemoryProjectRepository projects,
            TenantScopedInMemoryProjectTaskRepository tasks,
            TenantScopedInMemoryTaskDependencyRepository dependencies) {}

    private Fixture fixture() {
        var projects = new TenantScopedInMemoryProjectRepository();
        var tasks = new TenantScopedInMemoryProjectTaskRepository(
                projects,
                new TenantScopedInMemoryProjectPhaseRepository(),
                new TenantScopedInMemoryProjectMilestoneRepository());
        var projectId = ProjectId.generate();
        projects.save(TENANT_A, Project.create(
                projectId, ProjectNumber.of("PRJ-DEP"), "Dependency project",
                ProjectType.CAPITAL_CIP, null)).toCompletableFuture().join();
        return new Fixture(projectId, projects, tasks,
                new TenantScopedInMemoryTaskDependencyRepository(tasks));
    }

    private static ProjectTask task(ProjectTaskId id, ProjectId projectId, String number) {
        return ProjectTask.create(id, projectId, null, null, null,
                TaskNumber.of(number), number, null, TaskType.WORK,
                TaskPriority.NORMAL, null);
    }

    private static TaskDependency edge(
            ProjectId projectId, ProjectTaskId predecessor, ProjectTaskId successor) {
        return TaskDependency.link(TaskDependencyId.newId(), projectId,
                predecessor, successor, TaskDependencyType.FINISH_TO_START, 0);
    }

    @Test
    void savesTenantScopedDependencyBetweenTasksInSameProject() {
        var f = fixture();
        var a = ProjectTaskId.newId();
        var b = ProjectTaskId.newId();
        f.tasks().save(TENANT_A, task(a, f.projectId(), "TSK-A")).toCompletableFuture().join();
        f.tasks().save(TENANT_A, task(b, f.projectId(), "TSK-B")).toCompletableFuture().join();

        var dependency = edge(f.projectId(), a, b);
        f.dependencies().save(TENANT_A, dependency).toCompletableFuture().join();

        assertEquals(1, f.dependencies().findByProjectId(TENANT_A, f.projectId())
                .toCompletableFuture().join().size());
        assertTrue(f.dependencies().findById(TENANT_B, dependency.id())
                .toCompletableFuture().join().isEmpty());
    }

    @Test
    void rejectsDependencyCycleAndDuplicateEdge() {
        var f = fixture();
        var a = ProjectTaskId.newId();
        var b = ProjectTaskId.newId();
        var c = ProjectTaskId.newId();
        f.tasks().save(TENANT_A, task(a, f.projectId(), "TSK-A")).toCompletableFuture().join();
        f.tasks().save(TENANT_A, task(b, f.projectId(), "TSK-B")).toCompletableFuture().join();
        f.tasks().save(TENANT_A, task(c, f.projectId(), "TSK-C")).toCompletableFuture().join();

        var ab = edge(f.projectId(), a, b);
        f.dependencies().save(TENANT_A, ab).toCompletableFuture().join();
        assertThrows(IllegalArgumentException.class, () ->
                f.dependencies().save(TENANT_A, edge(f.projectId(), a, b))
                        .toCompletableFuture().join());

        f.dependencies().save(TENANT_A, edge(f.projectId(), b, c)).toCompletableFuture().join();
        assertThrows(IllegalArgumentException.class, () ->
                f.dependencies().save(TENANT_A, edge(f.projectId(), c, a))
                        .toCompletableFuture().join());
        assertEquals(2, f.dependencies().findByProjectId(TENANT_A, f.projectId())
                .toCompletableFuture().join().size());
    }

    @Test
    void rejectsMissingCrossTenantAndCrossProjectTaskReferences() {
        var f = fixture();
        var a = ProjectTaskId.newId();
        f.tasks().save(TENANT_A, task(a, f.projectId(), "TSK-A")).toCompletableFuture().join();

        assertThrows(IllegalArgumentException.class, () ->
                f.dependencies().save(TENANT_B, edge(f.projectId(), a, ProjectTaskId.newId()))
                        .toCompletableFuture().join());

        var otherProjectId = ProjectId.generate();
        f.projects().save(TENANT_A, Project.create(
                otherProjectId, ProjectNumber.of("PRJ-OTHER"), "Other project",
                ProjectType.CAPITAL_CIP, null)).toCompletableFuture().join();
        var otherTaskId = ProjectTaskId.newId();
        f.tasks().save(TENANT_A, task(otherTaskId, otherProjectId, "TSK-OTHER"))
                .toCompletableFuture().join();
        assertThrows(IllegalArgumentException.class, () ->
                f.dependencies().save(TENANT_A, edge(f.projectId(), a, otherTaskId))
                        .toCompletableFuture().join());
    }
}

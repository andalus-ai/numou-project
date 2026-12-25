package tech.kayys.numou.project.adapter.memory;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.project.Project;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.project.ProjectNumber;
import tech.kayys.numou.project.domain.project.ProjectType;
import tech.kayys.numou.project.domain.phase.ProjectPhase;
import tech.kayys.numou.project.domain.phase.ProjectPhaseId;
import tech.kayys.numou.project.domain.phase.PhaseType;
import tech.kayys.numou.project.domain.milestone.ProjectMilestone;
import tech.kayys.numou.project.domain.milestone.ProjectMilestoneId;
import tech.kayys.numou.project.domain.milestone.MilestoneType;
import java.time.LocalDate;
import tech.kayys.numou.project.domain.task.ProjectTask;
import tech.kayys.numou.project.domain.task.ProjectTaskId;
import tech.kayys.numou.project.domain.task.TaskNumber;
import tech.kayys.numou.project.domain.task.TaskPriority;
import tech.kayys.numou.project.domain.task.TaskType;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TenantScopedInMemoryRepositoriesTest {

    private static final TenantId TENANT_A = TenantId.of(UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));
    private static final TenantId TENANT_B = TenantId.of(UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"));

    private static Project project(ProjectId id, String number) {
        return Project.create(id, ProjectNumber.of(number), "Shared project", ProjectType.CAPITAL_CIP, null);
    }

    private static ProjectTask task(ProjectTaskId id, ProjectId projectId, String number) {
        return ProjectTask.create(
                id, projectId, null, null, null, TaskNumber.of(number),
                "Shared task", null, TaskType.WORK, TaskPriority.NORMAL, null
        );
    }

    private static ProjectTask taskWithParent(
            ProjectTaskId id, ProjectId projectId, String number, ProjectTaskId parentId) {
        return ProjectTask.create(
                id, projectId, null, null, parentId, TaskNumber.of(number),
                "Shared task", null, TaskType.WORK, TaskPriority.NORMAL, null
        );
    }

    @Test
    void projectIdAndBusinessKeyAreScopedByTenant() {
        var repository = new TenantScopedInMemoryProjectRepository();
        var id = ProjectId.generate();
        var a = project(id, "PRJ-001");
        var b = project(id, "PRJ-001");

        repository.save(TENANT_A, a).toCompletableFuture().join();
        repository.save(TENANT_B, b).toCompletableFuture().join();

        assertEquals(a, repository.findById(TENANT_A, id).toCompletableFuture().join().orElseThrow());
        assertEquals(b, repository.findById(TENANT_B, id).toCompletableFuture().join().orElseThrow());
        assertTrue(repository.findById(TenantId.generate(), id).toCompletableFuture().join().isEmpty());
        assertTrue(repository.findByNumber(TENANT_B, ProjectNumber.of("PRJ-001")).toCompletableFuture().join().isPresent());
    }

    @Test
    void projectNumberIsUniqueWithinTenantButReusableAcrossTenants() {
        var repository = new TenantScopedInMemoryProjectRepository();
        repository.save(TENANT_A, project(ProjectId.generate(), "PRJ-002")).toCompletableFuture().join();
        repository.save(TENANT_B, project(ProjectId.generate(), "PRJ-002")).toCompletableFuture().join();

        assertThrows(IllegalStateException.class, () ->
                repository.save(TENANT_A, project(ProjectId.generate(), "PRJ-002"))
                        .toCompletableFuture().join());
    }

    @Test
    void deleteOnlyAffectsTheSelectedTenant() {
        var repository = new TenantScopedInMemoryProjectRepository();
        var id = ProjectId.generate();
        repository.save(TENANT_A, project(id, "PRJ-003")).toCompletableFuture().join();
        repository.save(TENANT_B, project(id, "PRJ-003")).toCompletableFuture().join();

        repository.deleteById(TENANT_A, id).toCompletableFuture().join();

        assertTrue(repository.findById(TENANT_A, id).toCompletableFuture().join().isEmpty());
        assertTrue(repository.findById(TENANT_B, id).toCompletableFuture().join().isPresent());
    }

    @Test
    void taskLookupListingAndDeleteAreTenantScopedAndRequireSameTenantProject() {
        var projectRepository = new TenantScopedInMemoryProjectRepository();
        var taskRepository = new TenantScopedInMemoryProjectTaskRepository(projectRepository, new TenantScopedInMemoryProjectPhaseRepository(), new TenantScopedInMemoryProjectMilestoneRepository());
        var projectId = ProjectId.generate();
        var taskId = ProjectTaskId.newId();
        projectRepository.save(TENANT_A, project(projectId, "PRJ-TASK")).toCompletableFuture().join();
        var a = task(taskId, projectId, "TSK-1");

        taskRepository.save(TENANT_A, a).toCompletableFuture().join();

        assertTrue(taskRepository.findById(TENANT_A, taskId).toCompletableFuture().join().isPresent());
        assertTrue(taskRepository.findById(TENANT_B, taskId).toCompletableFuture().join().isEmpty());
        assertEquals(1, taskRepository.findByProjectId(TENANT_A, projectId).toCompletableFuture().join().size());
        assertEquals(0, taskRepository.findByProjectId(TENANT_B, projectId).toCompletableFuture().join().size());

        taskRepository.deleteById(TENANT_B, taskId).toCompletableFuture().join();
        assertTrue(taskRepository.findById(TENANT_A, taskId).toCompletableFuture().join().isPresent());
        taskRepository.deleteById(TENANT_A, taskId).toCompletableFuture().join();
        assertTrue(taskRepository.findById(TENANT_A, taskId).toCompletableFuture().join().isEmpty());
    }

    @Test
    void taskParentChainRejectsIndirectCyclesAndAllowsAcyclicUpdates() {
        var projectRepository = new TenantScopedInMemoryProjectRepository();
        var taskRepository = new TenantScopedInMemoryProjectTaskRepository(
                projectRepository,
                new TenantScopedInMemoryProjectPhaseRepository(),
                new TenantScopedInMemoryProjectMilestoneRepository());
        var projectId = ProjectId.generate();
        projectRepository.save(TENANT_A, project(projectId, "PRJ-HIERARCHY")).toCompletableFuture().join();

        var rootId = ProjectTaskId.newId();
        var childId = ProjectTaskId.newId();
        var root = task(rootId, projectId, "TSK-ROOT");
        taskRepository.save(TENANT_A, root).toCompletableFuture().join();

        var child = taskWithParent(childId, projectId, "TSK-CHILD", rootId);
        taskRepository.save(TENANT_A, child).toCompletableFuture().join();

        var cycleClosingRoot = taskWithParent(rootId, projectId, "TSK-ROOT", childId);
        assertThrows(IllegalArgumentException.class, () ->
                taskRepository.save(TENANT_A, cycleClosingRoot).toCompletableFuture().join());

        assertEquals(rootId, taskRepository.findById(TENANT_A, childId)
                .toCompletableFuture().join().orElseThrow().parentTaskId());
    }

    @Test
    void taskCannotReferenceProjectFromAnotherTenantOrMissingProject() {
        var projectRepository = new TenantScopedInMemoryProjectRepository();
        var taskRepository = new TenantScopedInMemoryProjectTaskRepository(projectRepository, new TenantScopedInMemoryProjectPhaseRepository(), new TenantScopedInMemoryProjectMilestoneRepository());
        var projectId = ProjectId.generate();
        projectRepository.save(TENANT_A, project(projectId, "PRJ-ONLY-A")).toCompletableFuture().join();

        assertThrows(IllegalArgumentException.class, () ->
                taskRepository.save(TENANT_B, task(ProjectTaskId.newId(), projectId, "TSK-X"))
                        .toCompletableFuture().join());
        assertThrows(IllegalArgumentException.class, () ->
                taskRepository.save(TENANT_A, task(ProjectTaskId.newId(), ProjectId.generate(), "TSK-Y"))
                        .toCompletableFuture().join());
    }
}

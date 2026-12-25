package tech.kayys.numou.project.application.tenant;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.foundation.application.context.ExecutionContext;
import tech.kayys.numou.foundation.application.context.ExecutionContextProvider;
import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.project.Project;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.project.ProjectNumber;
import tech.kayys.numou.project.domain.task.ProjectTask;
import tech.kayys.numou.project.domain.task.ProjectTaskId;
import tech.kayys.numou.project.spi.port.TenantScopedProjectRepository;
import tech.kayys.numou.project.spi.port.TenantScopedProjectTaskRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;

class ContextualRepositoryTenantContextTest {

    private static final TenantId TENANT =
            TenantId.of(UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"));

    @Test
    void projectRepositoryForwardsTrustedTenant() {
        var port = new RecordingProjectPort();
        var repository = new ContextualProjectRepository(
                port,
                providerWithTenant(TENANT)
        );

        repository.findById(ProjectId.generate()).toCompletableFuture().join();

        assertEquals(TENANT, port.lastTenant);
    }

    @Test
    void taskRepositoryForwardsTrustedTenant() {
        var port = new RecordingTaskPort();
        var repository = new ContextualProjectTaskRepository(
                port,
                providerWithTenant(TENANT)
        );

        repository.findByProjectId(ProjectId.generate()).toCompletableFuture().join();

        assertEquals(TENANT, port.lastTenant);
    }

    @Test
    void projectRepositoryFailsClosedWhenTenantIsMissing() {
        var port = new RecordingProjectPort();
        var repository = new ContextualProjectRepository(port, providerWithTenant(null));

        assertThrows(
                IllegalStateException.class,
                () -> repository.findById(ProjectId.generate())
        );
        assertNull(port.lastTenant);
    }

    @Test
    void taskRepositoryFailsClosedWhenTenantIsMissing() {
        var port = new RecordingTaskPort();
        var repository = new ContextualProjectTaskRepository(port, providerWithTenant(null));

        assertThrows(
                IllegalStateException.class,
                () -> repository.findByProjectId(ProjectId.generate())
        );
        assertNull(port.lastTenant);
    }

    private static ExecutionContextProvider providerWithTenant(TenantId tenantId) {
        var context = ExecutionContext.builder().tenantId(tenantId).build();
        return () -> context;
    }

    private static final class RecordingProjectPort implements TenantScopedProjectRepository {
        private TenantId lastTenant;

        @Override
        public CompletionStage<Project> save(TenantId tenantId, Project project) {
            lastTenant = tenantId;
            return CompletableFuture.completedFuture(project);
        }

        @Override
        public CompletionStage<Optional<Project>> findById(TenantId tenantId, ProjectId id) {
            lastTenant = tenantId;
            return CompletableFuture.completedFuture(Optional.empty());
        }

        @Override
        public CompletionStage<Optional<Project>> findByNumber(TenantId tenantId, ProjectNumber number) {
            lastTenant = tenantId;
            return CompletableFuture.completedFuture(Optional.empty());
        }

        @Override
        public CompletionStage<Boolean> existsById(TenantId tenantId, ProjectId id) {
            lastTenant = tenantId;
            return CompletableFuture.completedFuture(false);
        }

        @Override
        public CompletionStage<Void> deleteById(TenantId tenantId, ProjectId id) {
            lastTenant = tenantId;
            return CompletableFuture.completedFuture(null);
        }
    }

    private static final class RecordingTaskPort implements TenantScopedProjectTaskRepository {
        private TenantId lastTenant;

        @Override
        public CompletionStage<ProjectTask> save(TenantId tenantId, ProjectTask task) {
            lastTenant = tenantId;
            return CompletableFuture.completedFuture(task);
        }

        @Override
        public CompletionStage<Optional<ProjectTask>> findById(TenantId tenantId, ProjectTaskId id) {
            lastTenant = tenantId;
            return CompletableFuture.completedFuture(Optional.empty());
        }

        @Override
        public CompletionStage<Boolean> existsById(TenantId tenantId, ProjectTaskId id) {
            lastTenant = tenantId;
            return CompletableFuture.completedFuture(false);
        }

        @Override
        public CompletionStage<List<ProjectTask>> findByProjectId(TenantId tenantId, ProjectId projectId) {
            lastTenant = tenantId;
            return CompletableFuture.completedFuture(List.of());
        }

        @Override
        public CompletionStage<Void> deleteById(TenantId tenantId, ProjectTaskId id) {
            lastTenant = tenantId;
            return CompletableFuture.completedFuture(null);
        }
    }
}

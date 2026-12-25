package tech.kayys.numou.project.application.tenant;

import tech.kayys.numou.foundation.application.context.ExecutionContextProvider;
import tech.kayys.numou.project.domain.project.Project;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.project.ProjectNumber;
import tech.kayys.numou.project.spi.port.ProjectRepository;
import tech.kayys.numou.project.spi.port.TenantScopedProjectRepository;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletionStage;

/**
 * Bridges the legacy handler-facing ProjectRepository API to the tenant-explicit
 * persistence port using the authenticated runtime execution context.
 *
 * <p>The tenant is resolved synchronously at the application boundary, before
 * starting asynchronous persistence work. There is intentionally no fallback
 * to an unscoped repository when the execution context or tenant is missing.</p>
 *
 * <p>Production composition must bind this adapter as the ProjectRepository
 * implementation for tenant-facing handlers.</p>
 */
public final class ContextualProjectRepository implements ProjectRepository {

    private final TenantScopedProjectRepository delegate;
    private final ExecutionContextProvider executionContext;

    public ContextualProjectRepository(
            TenantScopedProjectRepository delegate,
            ExecutionContextProvider executionContext
    ) {
        this.delegate = Objects.requireNonNull(delegate, "delegate cannot be null");
        this.executionContext = Objects.requireNonNull(executionContext, "executionContext cannot be null");
    }

    @Override
    public CompletionStage<Project> save(Project project) {
        return delegate.save(executionContext.requireTenant(), Objects.requireNonNull(project));
    }

    @Override
    public CompletionStage<Optional<Project>> findById(ProjectId id) {
        return delegate.findById(executionContext.requireTenant(), Objects.requireNonNull(id));
    }

    @Override
    public CompletionStage<Boolean> existsById(ProjectId id) {
        return delegate.existsById(executionContext.requireTenant(), Objects.requireNonNull(id));
    }

    @Override
    public CompletionStage<Void> delete(Project project) {
        Objects.requireNonNull(project, "project cannot be null");
        return delegate.deleteById(executionContext.requireTenant(), project.id());
    }

    @Override
    public CompletionStage<Void> deleteById(ProjectId id) {
        return delegate.deleteById(executionContext.requireTenant(), Objects.requireNonNull(id));
    }

    @Override
    public CompletionStage<Optional<Project>> findByNumber(ProjectNumber number) {
        return delegate.findByNumber(executionContext.requireTenant(), Objects.requireNonNull(number));
    }
}

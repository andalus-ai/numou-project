package tech.kayys.numou.project.spi.port;

import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.project.Project;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.project.ProjectNumber;

import java.util.Optional;
import java.util.concurrent.CompletionStage;

/**
 * Tenant-explicit persistence contract for project aggregates.
 *
 * <p>The tenant is supplied by a trusted application/runtime boundary, never
 * copied from an untrusted command payload. Implementations must include the
 * tenant predicate in the same persistence operation as the project key.
 * An absent project and a project owned by another tenant must have the same
 * observable result.</p>
 *
 * <p>This port deliberately does not extend the legacy unscoped
 * {@link ProjectRepository}. Callers must opt into the tenant-explicit API;
 * adapters must not implement it by performing an unscoped lookup followed
 * by an in-memory tenant check.</p>
 */
public interface TenantScopedProjectRepository {

    CompletionStage<Project> save(TenantId tenantId, Project project);

    CompletionStage<Optional<Project>> findById(TenantId tenantId, ProjectId projectId);

    CompletionStage<Optional<Project>> findByNumber(TenantId tenantId, ProjectNumber number);

    CompletionStage<Boolean> existsById(TenantId tenantId, ProjectId projectId);

    CompletionStage<Void> deleteById(TenantId tenantId, ProjectId projectId);
}

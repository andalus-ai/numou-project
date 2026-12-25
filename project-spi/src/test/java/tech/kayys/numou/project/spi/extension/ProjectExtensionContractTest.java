package tech.kayys.numou.project.spi.extension;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.project.domain.project.ProjectId;

import tech.kayys.numou.project.spi.contract.ProjectReference;
import tech.kayys.numou.project.spi.contract.WorkItemReference;
import tech.kayys.numou.project.spi.event.ProjectEventMetadata;
import tech.kayys.numou.project.spi.event.ProjectLifecycleChangedV1;
import tech.kayys.numou.project.spi.event.WorkItemLifecycleChangedV1;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ProjectExtensionContractTest {

    @Test
    void acceptsStableExtensionDescriptor() {
        var descriptor = new ProjectExtensionDescriptor(
                "construction.site",
                1,
                "Construction Site"
        );

        assertEquals("construction.site", descriptor.key());
        assertEquals(1, descriptor.contractVersion());
    }

    @Test
    void rejectsInvalidExtensionKeysAndVersions() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProjectExtensionDescriptor(
                        "Construction Site", 1, "Construction Site"));
        assertThrows(IllegalArgumentException.class,
                () -> new ProjectExtensionDescriptor(
                        "construction.site", 0, "Construction Site"));
    }

    @Test
    void referencesExtensionOwnedResourceWithoutImportingItsModel() {
        var projectId = ProjectId.of(UUID.randomUUID());
        var reference = new ProjectExtensionReference(
                projectId,
                "it.delivery",
                "release",
                "release-2026-0042",
                1
        );

        assertEquals(projectId, reference.projectId());
        assertEquals("release", reference.resourceType());
        assertEquals("release-2026-0042", reference.resourceId());
    }

    @Test
    void rejectsBlankExtensionResourceIdentity() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProjectExtensionReference(
                        ProjectId.of(UUID.randomUUID()),
                        "it.delivery",
                        "release",
                        " ",
                        1
                ));
    void descriptorNormalizesAndCopiesCapabilities() {
        var source = new java.util.HashSet<>(Set.of(WorkItemCapability.HIERARCHY));
        var descriptor = new WorkItemTypeDescriptor(
                " construction.work-package ",
                " Work package ",
                null,
                source);

        source.clear();

        assertEquals("construction.work-package", descriptor.typeKey());
        assertEquals("Work package", descriptor.displayName());
        assertEquals(Set.of(WorkItemCapability.HIERARCHY), descriptor.capabilities());
    }

    @Test
    void referencesRequireTenantAndStableIdentity() {
        UUID tenantId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID workItemId = UUID.randomUUID();

        assertDoesNotThrow(() -> new ProjectReference(tenantId, projectId, " PRJ-01 "));
        assertDoesNotThrow(() -> new WorkItemReference(
                tenantId, projectId, workItemId, "it.story", null));
        assertThrows(IllegalArgumentException.class, () -> new WorkItemReference(
                tenantId, projectId, workItemId, "it.story", workItemId));
    }

    @Test
    void integrationEventsRequireTenantCorrelationAndVersion() {
        var metadata = new ProjectEventMetadata(
                UUID.randomUUID(),
                Instant.now(),
                UUID.randomUUID(),
                "corr-123",
                null,
                1);

        assertDoesNotThrow(() -> new ProjectLifecycleChangedV1(
                metadata, UUID.randomUUID(), "PRJ-01", "ACTIVE"));
        assertThrows(IllegalArgumentException.class, () -> new WorkItemLifecycleChangedV1(
                metadata, UUID.randomUUID(), UUID.randomUUID(),
                "it.story", "IN_PROGRESS", 101));
    }
}

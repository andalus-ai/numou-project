package tech.kayys.numou.project.spi.extension;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.project.domain.project.ProjectId;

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
    }
}

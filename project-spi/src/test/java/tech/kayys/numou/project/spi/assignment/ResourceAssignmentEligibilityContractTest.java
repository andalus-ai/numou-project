package tech.kayys.numou.project.spi.assignment;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.task.ProjectTaskId;
import tech.kayys.numou.project.domain.task.ResourceType;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ResourceAssignmentEligibilityContractTest {

    @Test
    void requestRequiresTrustedContextAndOpaqueResourceReference() {
        var request = new ResourceAssignmentEligibilityRequest(
                TenantId.of(UUID.randomUUID()),
                UUID.randomUUID(),
                ProjectId.generate(),
                ProjectTaskId.newId(),
                ResourceType.EMPLOYEE,
                UUID.randomUUID(),
                "Reviewer");

        assertEquals(ResourceType.EMPLOYEE, request.resourceType());
        assertEquals("Reviewer", request.role());
        assertNotNull(request.actorId());
        assertNotNull(request.tenantId());
    }

    @Test
    void blankRoleIsNormalizedToAbsent() {
        var request = new ResourceAssignmentEligibilityRequest(
                TenantId.of(UUID.randomUUID()),
                UUID.randomUUID(),
                ProjectId.generate(),
                ProjectTaskId.newId(),
                ResourceType.TEAM,
                UUID.randomUUID(),
                "   ");

        assertNull(request.role());
    }

    @Test
    void providerOutcomesAreExplicitAndOnlyEligibleApproves() {
        var eligible = ResourceAssignmentEligibilityDecision.eligible();
        var rejected = ResourceAssignmentEligibilityDecision.ineligible("RESOURCE_NOT_ASSIGNABLE");
        var unavailable = ResourceAssignmentEligibilityDecision.unavailable("OWNER_TIMEOUT");

        assertTrue(eligible.isEligible());
        assertFalse(rejected.isEligible());
        assertFalse(unavailable.isEligible());
        assertEquals(ResourceAssignmentEligibilityDecision.Status.INELIGIBLE, rejected.status());
        assertEquals(ResourceAssignmentEligibilityDecision.Status.UNAVAILABLE, unavailable.status());
    }

    @Test
    void eligibleOutcomeCannotCarryARejectionReason() {
        assertThrows(IllegalArgumentException.class, () ->
                new ResourceAssignmentEligibilityDecision(
                        ResourceAssignmentEligibilityDecision.Status.ELIGIBLE,
                        "RESOURCE_NOT_ASSIGNABLE"));
    }
}

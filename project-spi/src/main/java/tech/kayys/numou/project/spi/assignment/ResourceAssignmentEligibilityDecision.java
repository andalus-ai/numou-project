package tech.kayys.numou.project.spi.assignment;

import java.util.Objects;

/**
 * Stable, non-sensitive outcome from a resource-owning module.
 * A provider failure must never be translated into an eligible result.
 */
public record ResourceAssignmentEligibilityDecision(
        Status status,
        String reasonCode) {

    public enum Status {
        ELIGIBLE,
        INELIGIBLE,
        UNAVAILABLE
    }

    public ResourceAssignmentEligibilityDecision {
        Objects.requireNonNull(status, "status cannot be null");
        if (reasonCode != null && reasonCode.isBlank()) {
            reasonCode = null;
        }
        if (status == Status.ELIGIBLE && reasonCode != null) {
            throw new IllegalArgumentException(
                    "Eligible decision cannot carry a denial/unavailability reason");
        }
    }

    public static ResourceAssignmentEligibilityDecision eligible() {
        return new ResourceAssignmentEligibilityDecision(Status.ELIGIBLE, null);
    }

    public static ResourceAssignmentEligibilityDecision ineligible(String reasonCode) {
        return new ResourceAssignmentEligibilityDecision(Status.INELIGIBLE, reasonCode);
    }

    public static ResourceAssignmentEligibilityDecision unavailable(String reasonCode) {
        return new ResourceAssignmentEligibilityDecision(Status.UNAVAILABLE, reasonCode);
    }

    public boolean isEligible() {
        return status == Status.ELIGIBLE;
    }
}

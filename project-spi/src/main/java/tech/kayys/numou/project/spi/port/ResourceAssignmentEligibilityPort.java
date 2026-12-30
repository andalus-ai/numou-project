package tech.kayys.numou.project.spi.port;

import tech.kayys.numou.project.spi.assignment.ResourceAssignmentEligibilityDecision;
import tech.kayys.numou.project.spi.assignment.ResourceAssignmentEligibilityRequest;

import java.util.concurrent.CompletionStage;

/**
 * Anti-corruption port to the bounded context that owns a resource type.
 *
 * Implementations must verify resource existence, tenant membership/scope,
 * assignability, and actor authorization using authoritative owner-side data.
 * Project must not interpret a provider error or timeout as approval.
 */
public interface ResourceAssignmentEligibilityPort {

    CompletionStage<ResourceAssignmentEligibilityDecision> evaluate(
            ResourceAssignmentEligibilityRequest request);
}

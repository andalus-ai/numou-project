package tech.kayys.numou.project.spi.assignment;

import tech.kayys.numou.project.domain.task.TaskAssignment;
import java.util.Objects;
import java.util.Optional;

/** Result of looking up a tenant-scoped idempotency receipt before external eligibility work. */
public record TaskAssignmentIdempotencyLookup(Status status, Optional<TaskAssignment> assignment) {
    public enum Status { ABSENT, REPLAY, CONFLICT }

    public TaskAssignmentIdempotencyLookup {
        Objects.requireNonNull(status, "status cannot be null");
        assignment = Objects.requireNonNull(assignment, "assignment cannot be null");
        if ((status == Status.REPLAY) != assignment.isPresent())
            throw new IllegalArgumentException("Only REPLAY results must contain an assignment");
    }

    public static TaskAssignmentIdempotencyLookup absent() {
        return new TaskAssignmentIdempotencyLookup(Status.ABSENT, Optional.empty());
    }

    public static TaskAssignmentIdempotencyLookup replay(TaskAssignment assignment) {
        return new TaskAssignmentIdempotencyLookup(Status.REPLAY, Optional.of(Objects.requireNonNull(assignment)));
    }

    public static TaskAssignmentIdempotencyLookup conflict() {
        return new TaskAssignmentIdempotencyLookup(Status.CONFLICT, Optional.empty());
    }
}

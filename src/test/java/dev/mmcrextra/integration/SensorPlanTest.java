package dev.mmcrextra.integration;

import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.internal.recipe.InputValidationOperation;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class SensorPlanTest {
    @Test void smallAndFullBatchesKeepOneCommitTimeValidation() {
        for (long count : new long[]{1, 2, 3, 5, 6}) {
            var checks = new AtomicInteger();
            var validation = new InputValidationOperation(() -> {
                checks.incrementAndGet();
                return CapabilityResult.successful();
            });
            var ctx = new PlanningContext(6, 3, false, new PlanningReservations(), Map.of());
            var planned = SensorPlan.deferred(ctx, validation).preparedAt(6);
            assertEquals(6, planned.maxParallelism());
            assertNull(planned.reserve(count, new PlanningReservations()));
            var actual = planned.materialize(count, new PlanningReservations(), null);
            assertNull(actual.failure());
            assertEquals(3, actual.requirementIndex());
            assertEquals(count, actual.maxParallelism());
            assertEquals(List.of(validation), actual.operations());
            assertEquals(0, checks.get());
            assertTrue(actual.operations().getFirst().commit().success());
            assertEquals(1, checks.get());
        }
    }
}

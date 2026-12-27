package dev.mmcrextra.batch;

import cn.howxu.mmcr.api.machine.definition.RecipeStartContext.ExecutionSnapshot;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertEquals;

class BatchBoundsTest {
    @Test void transparentWhenThereIsNoBatchOrReadingBase() {
        assertEquals(4L, BatchSupport.window(4, false, 64, true, 0, false));
        assertEquals(4L, BatchSupport.window(4, false, 64, true, 600, true));
    }

    @Test void sharedBudgetCannotGrowAndNormalBatchStillAccountsForTime() {
        assertEquals(64L, BatchSupport.window(1, true, 64, true, 600, false));
        assertEquals(64L, BatchSupport.window(1, true, 64, true, 600, true));
        assertEquals(4 * BatchMath.MAX_FACTOR, BatchSupport.window(4, false, 64, true, 600, false));
        assertEquals(Long.MAX_VALUE, BatchSupport.window(Long.MAX_VALUE, false, 64, true, 1, false));
        assertEquals(1L, BatchSupport.window(1, true, 64, false, 600, false));
    }

    @Test void nativeLimitsAndVetoAreAuthoritativeEvenWithABatchHatch() {
        assertEquals(6, BatchSupport.pricedMaximum(6, 4, 8));
        assertEquals(32, BatchSupport.pricedMaximum(4096, 4, 8));
        assertEquals(1, BatchSupport.pricedMaximum(1, 64, 1024));
        assertEquals(64, BatchSupport.pricedMaximum(64, Long.MAX_VALUE, 1024));
    }

    @Test void rejectedBulkPrefetchDoesNotLengthenTheSingleCopyRetry() {
        var start = new ExecutionSnapshot(20, List.of(), List.of());
        int four = BatchMath.duration(20, 4, 1, 8);
        assertEquals(80, four);
        var rejected = BatchSupport.pricedExecution(start, four, false);
        assertSame(start, rejected);
        var retry = BatchSupport.pricedExecution(rejected, rejected.duration(), true);
        assertEquals(20, retry.duration());
        var accepted = BatchSupport.pricedExecution(start, four, true);
        assertEquals(80, accepted.duration());
        assertEquals(start.requirements(), accepted.requirements());
        assertEquals(start.outputs(), accepted.outputs());
    }
}

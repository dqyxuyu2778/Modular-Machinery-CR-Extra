package dev.mmcrextra.factory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FactoryRotationTest {
    @Test void everyContiguousPriorityGroupMatchesPreviousOrder() {
        var catalog = IntStream.range(0, 32).boxed().toList();
        for (int first = 0; first + 1 < catalog.size(); ++first) {
            for (int end = first + 2; end <= catalog.size(); ++end) {
                for (int split = first + 1; split < end; ++split) {
                    var expected = new ArrayList<>(catalog);
                    Collections.rotate(expected.subList(first, end), first - split);
                    var actual = new FactoryRotation<>(catalog, first, split, end);
                    assertEquals(expected, actual);
                    assertEquals(expected.stream().filter(i -> i % 3 != 0).toList(),
                            actual.stream().filter(i -> i % 3 != 0).toList());
                }
            }
        }
        assertEquals(IntStream.range(0, 32).boxed().toList(), catalog);
    }

    @Test void readOnlyAndRetainsBoundsChecks() {
        var catalog = IntStream.range(0, 16).boxed().toList();
        var ordered = new FactoryRotation<>(catalog, 0, 4, 16);
        assertThrows(UnsupportedOperationException.class, () -> ordered.set(2, 5));
        assertThrows(IndexOutOfBoundsException.class, () -> ordered.get(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> ordered.get(16));
    }
}

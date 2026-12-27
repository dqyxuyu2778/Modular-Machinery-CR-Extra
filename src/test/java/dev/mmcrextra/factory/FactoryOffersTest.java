package dev.mmcrextra.factory;

import cn.howxu.mmcr.api.capability.status.FailureReport;
import cn.howxu.mmcr.api.recipe.RecipeSearchResult;
import java.util.AbstractList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FactoryOffersTest {
    private static RecipeSearchResult offer() {
        return RecipeSearchResult.failure(ResourceLocation.parse("test:shared"), 1, 2, 3, FailureReport.empty(), 0);
    }

    @Test void skippedOccupiedSlotsAndRevisitedMatchesRetainIdentity() {
        var a = offer();
        var b = offer();
        var c = offer();
        var batch = List.of(a, b, c);
        assertEquals(a, b);
        assertNotSame(a, b);
        assertEquals(0, FactoryOffers.find(batch, 0, a));
        assertEquals(2, FactoryOffers.find(batch, 1, c));
        assertEquals(1, FactoryOffers.find(batch, 3, b));
        assertEquals(-1, FactoryOffers.find(batch, 1, offer()));
    }

    @Test void nativeOrderedSubmissionsReadEachHandleOnce() {
        var matches = new RecipeSearchResult[64];
        Arrays.setAll(matches, ignored -> offer());
        var counted = new AbstractList<RecipeSearchResult>() {
            int reads;
            public int size() { return matches.length; }
            public RecipeSearchResult get(int index) { reads++; return matches[index]; }
        };
        int cursor = 0;
        for (int i = 1; i < matches.length; i += 2) {
            int index = FactoryOffers.find(counted, cursor, matches[i]);
            assertEquals(i, index);
            cursor = index + 1;
        }
        assertEquals(64, counted.reads);
    }
}

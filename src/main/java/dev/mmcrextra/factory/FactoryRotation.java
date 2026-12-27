package dev.mmcrextra.factory;

import cn.howxu.mmcr.api.recipe.MachineRecipe;
import java.util.AbstractList;
import java.util.List;
import java.util.RandomAccess;
import net.minecraft.resources.ResourceLocation;

/** Read-only rotation consumed immediately by MMCR's pool/occupancy filter. */
public final class FactoryRotation<T> extends AbstractList<T> implements RandomAccess {
    private final List<T> catalog;
    private final int first, split, end;

    FactoryRotation(List<T> catalog, int first, int split, int end) {
        this.catalog = catalog;
        this.first = first;
        this.split = split;
        this.end = end;
    }

    /** Advance one contiguous equal-priority group without touching the cached catalog. */
    public static List<MachineRecipe> after(List<MachineRecipe> recipes, ResourceLocation previousId) {
        for (int i = 0; i < recipes.size() - 1; i++) {
            MachineRecipe previous = recipes.get(i);
            if (!previous.id().equals(previousId)) continue;
            int first = i, split = i + 1, end = split;
            while (end < recipes.size() && recipes.get(end).priority() == previous.priority()) end++;
            if (end == split) return recipes;
            while (first > 0 && recipes.get(first - 1).priority() == previous.priority()) first--;
            var catalog = recipes instanceof RandomAccess ? recipes : List.copyOf(recipes);
            return new FactoryRotation<>(catalog, first, split, end);
        }
        return recipes;
    }

    @Override public T get(int index) {
        if (index >= first && index < end) {
            int offset = index - first;
            int tail = end - split;
            index = offset < tail ? split + offset : index - tail;
        }
        return catalog.get(index);
    }

    @Override public int size() { return catalog.size(); }
}

package dev.mmcrextra.integration.cei;

import dev.mmcrextra.api.enchant.EnchantText;
import dev.mmcrextra.api.enchant.IndustrialEnchanting;
import dev.mmcrextra.api.enchant.StatRequirements;
import dev.mmcrextra.api.enchant.StatSnapshot;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** Render only the transferred reading. The operator looking at the machine never causes a world scan. */
final class InfusionGoggles {
    private final List<Component> lines = new ArrayList<>();
    private StatSnapshot reading = StatSnapshot.EMPTY;
    private @Nullable ResourceLocation recipe;
    private long revision = Long.MIN_VALUE;

    void append(List<Component> tooltip, StatSnapshot snapshot, @Nullable ResourceLocation id, boolean nativeLine) {
        if (nativeLine) return;
        var data = IndustrialEnchanting.client();
        if (snapshot != reading || revision != data.version() || !Objects.equals(recipe, id)) {
            recipe = id;
            reading = snapshot;
            revision = data.version();
            lines.clear();
            var ranges = (id == null ? StatRequirements.EMPTY : data.infusion(id)).ranges();
            for (var key : List.of(IndustrialEnchanting.ETERNA, IndustrialEnchanting.QUANTA, IndustrialEnchanting.ARCANA)) {
                var range = ranges.get(key);
                if (range == null && !snapshot.supports(key)) continue;
                lines.add(Component.literal("    ").append(range == null
                        ? EnchantText.current(key, snapshot.value(key)) : EnchantText.status(key, range, snapshot)));
            }
        }
        if (lines.isEmpty()) return;
        tooltip.add(Component.literal("  ").append(Component.translatable("mmcr_extra.enchant.industrial_conditions")));
        tooltip.addAll(lines);
    }
}

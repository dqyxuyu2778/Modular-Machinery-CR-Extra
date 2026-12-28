package dev.mmcrextra.integration.cei;

import dev.mmcrextra.api.enchant.StatRequirements;
import dev.mmcrextra.api.enchant.StatSnapshot;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Per-infuser bookkeeping only. CEI still chooses the first eligible recipe, owns processing
 * time, simulates the basin and commits its own inputs. Never retain a Recipe or world here.
 */
final class InfusionSelection {
    private @Nullable ResourceLocation denied;
    private @Nullable ResourceLocation indicated;
    private @Nullable ResourceLocation selected;
    private long selectedRevision = Long.MIN_VALUE;
    private boolean selectedRestricted;

    boolean candidate(ResourceLocation id, StatRequirements requirements, StatSnapshot reading) {
        if (requirements.matches(reading)) return true;
        if (denied == null) denied = id;
        return false;
    }

    boolean selected(@Nullable ResourceLocation first, boolean showRequirements, boolean restricted, long revision) {
        selected = first;
        selectedRestricted = restricted;
        selectedRevision = revision;
        ResourceLocation next = first == null ? denied : showRequirements ? first : null;
        denied = null;
        if (Objects.equals(next, indicated)) return false;
        indicated = next;
        return true;
    }

    @Nullable ResourceLocation indicated() {
        return indicated;
    }

    boolean stillCurrent(@Nullable ResourceLocation id, boolean restricted, long revision) {
        // Reject a stale protected job before CEI gets to extract from its basin. The standard
        // return stroke schedules a fresh search, using the newly reloaded recipe manager.
        return selected == null || !(restricted || selectedRestricted)
                || (revision == selectedRevision && selected.equals(id));
    }

    boolean restricted() {
        return selectedRestricted;
    }
}

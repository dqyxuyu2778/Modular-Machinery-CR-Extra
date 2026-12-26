package dev.mmcrextra.integration.me;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.KeyCounter;
import appeng.helpers.externalstorage.GenericStackInv;
import cn.howxu.mmcr.api.capability.MachineCapability;
import cn.howxu.mmcr.api.recipe.MachineOutput;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.api.recipe.requirement.MachineRequirement;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.adapter.InterfaceFamilyContributor;
import dev.mmcrextra.Integrations;
import dev.mmcrextra.MMCRExtra;
import dev.mmcrextra.integration.CoreOutput;
import dev.mmcrextra.integration.CoreRequirement;
import dev.mmcrextra.integration.PatternResourceCapability;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Optional key implementations are loaded only behind their dependency checks. */
public final class ExtraPatternFamily implements InterfaceFamilyContributor {
    private static boolean essentia() { return Integrations.has("thaumaturge","thaumicenergistics_ce"); }
    private static boolean lumen() { return Integrations.has("astralsorcery","appliedas"); }

    @Override public boolean owns(AEKeyType type) {
        return (essentia() && EssentiaKeys.owns(type)) || (lumen() && LumenKeys.owns(type));
    }
    @Override public boolean acceptsPatternKey(AEKey key) {
        return (essentia() && EssentiaKeys.matches(key)) || (lumen() && LumenKeys.matches(key));
    }
    @Override public MachineOutput patternOutput(AEKey key, long n) {
        // Lumen is input-only. The aspect itself identifies essentia, not the requested batch size.
        if (n < 1 || n > Integer.MAX_VALUE || !essentia() || !EssentiaKeys.matches(key)) return null;
        return new CoreOutput(new CoreRequirement(MMCRExtra.id("essentia"), RecipeModifier.IOType.OUTPUT,
                key.getId(), n, 0, Double.MAX_VALUE, 1, false, List.of()), 1F);
    }
    @Override public long patternLimit() { return Integer.MAX_VALUE; }
    @Override public Predicate<AEKey> inputMatcher(MachineRequirement value) {
        if (!(value instanceof CoreRequirement r) || !r.io().isInput() || !r.isPatternMaterial()) return null;
        var key = ResourceKeys.key(r.kind().getPath(), r.key());
        return candidate -> key != null && key.equals(candidate);
    }
    @Override public List<MachineCapability> requestCapabilities(GenericStackInv inventory, KeyCounter[] inputs) {
        var caps = new ArrayList<MachineCapability>(2);
        if (essentia()) caps.add(new PatternResourceCapability(inventory,"essentia"));
        if (lumen()) caps.add(new PatternResourceCapability(inventory,"lumen"));
        return List.copyOf(caps);
    }
}

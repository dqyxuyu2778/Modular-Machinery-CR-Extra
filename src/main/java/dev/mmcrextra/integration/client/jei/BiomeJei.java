package dev.mmcrextra.integration.client.jei;
import cn.howxu.mmcr.compat.jei.MachineRecipeDisplay;
import dev.mmcrextra.integration.CoreRequirement;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
/** Existing biome requirements now share the environmental condition metadata grid. */
public final class BiomeJei {
 public static List<ResourceLocation> requirements(MachineRecipeDisplay r){return r.recipe().requirements().stream().filter(CoreRequirement.class::isInstance).map(CoreRequirement.class::cast).filter(v->v.kind().getPath().equals("biome")).map(CoreRequirement::key).distinct().toList();}
 public static boolean applies(MachineRecipeDisplay r){return !requirements(r).isEmpty();}
}

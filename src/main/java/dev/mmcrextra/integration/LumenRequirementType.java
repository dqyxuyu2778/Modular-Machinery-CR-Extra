package dev.mmcrextra.integration;
import cn.howxu.mmcr.api.recipe.requirement.*;
import com.mojang.serialization.MapCodec;
import dev.mmcrextra.MMCRExtra;
import net.minecraft.resources.ResourceLocation;
import java.util.Set;
/** Same recipe ID; native AS energy is ambient, while existing ME lumen stays isolated pattern material. */
final class LumenRequirementType implements RequirementType<CoreRequirement> {
 private final CoreRequirement.Handler handler=new CoreRequirement.Handler();
 public ResourceLocation id(){return MMCRExtra.id("lumen");}
 public Set<ResourceLocation> capabilityIds(){return Set.of(id(),MMCRExtra.extraId("lumen"));}
 public MapCodec<CoreRequirement> codec(){return CoreRequirement.CODEC;}
 public RequirementHandler<CoreRequirement> handler(){return handler;}
 @Override public boolean equals(Object other){return other instanceof RequirementType<?> type&&id().equals(type.id());}
 @Override public int hashCode(){return id().hashCode();}
}

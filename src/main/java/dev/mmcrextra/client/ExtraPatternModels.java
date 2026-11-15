package dev.mmcrextra.client;
import dev.mmcrextra.pattern.ExtraPatternBlock;
import cn.howxu.mmcr.client.model.*;
import cn.howxu.mmcr.api.machine.MachineAppearanceSpec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import com.google.common.collect.ImmutableList;
import java.util.*;
public final class ExtraPatternModels {
 private static final Map<Block,RuntimeBlockModelDefinition> CACHE=new IdentityHashMap<>();
 public static RuntimeBlockModelDefinition definition(ExtraPatternBlock block){return CACHE.computeIfAbsent(block,b->{
  var k=block.kind();var id=dev.mmcrextra.MMCRExtra.extraId(k.id());
  var desc=new DynamicOverlayItemModel.Description(DynamicOverlayBakedModel.Kind.PORT,null,k,ResourceLocation.parse("mmcr:block/dynamic_io_port"),MachineAppearanceSpec.defaults().formedPortTextureSource(),ImmutableList.of(ResourceLocation.parse("mmcr:block/appliedenergistics2/ae2_pattern_interface")),null,EnumSet.allOf(Direction.class));
  return new RuntimeBlockModelDefinition(block,k.id(),DynamicOverlayBakedModel.Kind.PORT,new RuntimeMachineModelRegistry.RuntimeBlockStateDefinition(id,List.of(new RuntimeMachineModelRegistry.RuntimeVariant("",DynamicOverlayModelLoader.PORT_ID))),desc);
 });}
}

package dev.mmcrextra.client;
import dev.mmcrextra.*;
import dev.mmcrextra.integration.*;
import cn.howxu.mmcr.client.model.*;
import cn.howxu.mmcr.api.machine.MachineAppearanceSpec;
import com.google.common.collect.ImmutableList;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import java.util.*;
public final class CorePortModels {
 private static final Map<Block,RuntimeBlockModelDefinition> CACHE=new IdentityHashMap<>();
 public static RuntimeBlockModelDefinition definition(CorePortBlock block){return CACHE.computeIfAbsent(block,b->{
  var k=(CorePortKind)block.kind();String base=k.family().equals("essentia")?"fluid":(k.family().equals("lumen")||k.family().equals("spiritus")||k.family().equals("element")||k.family().equals("ember")||k.family().equals("soul_energy"))?"energy":"item";
  var overlays=k.me?ImmutableList.of(ResourceLocation.parse("mmcr:block/appliedenergistics2/"+(k.output?"ae2_output":"ae2_input"))):ImmutableList.of(ResourceLocation.parse("mmcr:block/overlay/base/"+base),ResourceLocation.parse("mmcr:block/overlay/direction/"+(k.output?"output":"input")));
  var desc=new DynamicOverlayItemModel.Description(DynamicOverlayBakedModel.Kind.PORT,null,k,ResourceLocation.parse("mmcr:block/dynamic_io_port"),MachineAppearanceSpec.defaults().formedPortTextureSource(),overlays,null,EnumSet.allOf(Direction.class));
  return new RuntimeBlockModelDefinition(b,k.id(),DynamicOverlayBakedModel.Kind.PORT,new RuntimeMachineModelRegistry.RuntimeBlockStateDefinition(k.resourceId(),List.of(new RuntimeMachineModelRegistry.RuntimeVariant("",DynamicOverlayModelLoader.PORT_ID))),desc);
 });}
}

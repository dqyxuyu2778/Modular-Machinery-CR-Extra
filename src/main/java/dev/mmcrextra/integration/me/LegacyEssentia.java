package dev.mmcrextra.integration.me;
public final class LegacyEssentia {
 public static java.util.List<appeng.api.stacks.GenericStack> read(dev.mmcrextra.integration.MECorePortEntity port,net.minecraft.nbt.CompoundTag tag,net.minecraft.core.HolderLookup.Provider r){
  var reservoir=new com.leclowndu93150.thaumaturge.content.essentia.reservoir.BlockEntityEssentiaReservoir(port.getBlockPos(),net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("thaumaturge:essentia_reservoir")).defaultBlockState());reservoir.loadWithComponents(tag.getCompound("Reservoir"),r);
  return reservoir.contents().entries().stream().map(e->new appeng.api.stacks.GenericStack(thaumicenergistics_ce.integration.ae2.AEssentiaKey.of(e.aspect()),e.amount())).toList();
 }
}

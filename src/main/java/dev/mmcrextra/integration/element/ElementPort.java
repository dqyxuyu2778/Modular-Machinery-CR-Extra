package dev.mmcrextra.integration.element;
import dev.mmcrextra.integration.*;
import dev.mmcrextra.MissionContent;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import sirttas.elementalcraft.api.element.ElementType;
import sirttas.elementalcraft.api.element.storage.single.DynamicSingleElementStorage;
import sirttas.elementalcraft.api.capability.ElementalCraftCapabilities;
/** Same dynamic single-element store as ElementalCraft's standard container. */
public final class ElementPort extends NativeStoragePort {
 public static final int CAPACITY=100000;
 private final DynamicSingleElementStorage storage=new DynamicSingleElementStorage(CAPACITY,this::changed){
  @Override public boolean canPipeExtract(ElementType type,Direction side){return false;}
 };
 public ElementPort(BlockPos p,BlockState s,CorePortKind k){super(p,s,k);}
 private static ElementType element(ResourceLocation id){return id.getNamespace().equals("elementalcraft")?ElementType.byName(id.getPath()):ElementType.NONE;}
 @Override public boolean acceptsResource(ResourceLocation id){var e=element(id);return e!=null&&e!=ElementType.NONE&&(storage.getElementType()==ElementType.NONE||storage.getElementType()==e);}
 @Override public long capacity(){return CAPACITY;}
 @Override public long storedAmount(){return storage.getElementAmount();}
 @Override public long amount(ResourceLocation id){var e=element(id);return e==null?0:storage.getElementAmount(e);}
 @Override public String details(){return storage.getElementType().getDisplayName().getString()+": "+storedAmount()+" / "+CAPACITY;}
 @Override public long move(ResourceLocation id,long amount,boolean insert,boolean simulate){if(amount<=0||!acceptsResource(id))return 0;int n=(int)Math.min(Integer.MAX_VALUE,amount);return insert?n-storage.insertElement(n,element(id),simulate):storage.extractElement(n,element(id),simulate);}
 @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider r){super.saveAdditional(tag,r);tag.put("Elements",storage.serializeNBT(r));}
 @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider r){super.loadAdditional(tag,r);storage.deserializeNBT(r,tag.getCompound("Elements"));}
 public static void register(net.neoforged.bus.api.IEventBus bus){bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->{
  var type=MissionContent.PORT_ENTITIES.get(CorePortKind.ELEMENT_INPUT).get();
  e.registerBlockEntity(ElementalCraftCapabilities.ElementStorages.BLOCK,type,(be,side)->((ElementPort)be).storage);
  e.registerBlockEntity(ElementalCraftCapabilities.ElementStorages.BLOCK_FOR_ELEMENT,type,(be,ctx)->ctx==null?null:((ElementPort)be).storage.forElement(ctx.elementType()));
 });}
}

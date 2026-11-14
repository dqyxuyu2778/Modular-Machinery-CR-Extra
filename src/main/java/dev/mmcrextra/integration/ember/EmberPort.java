package dev.mmcrextra.integration.ember;
import dev.mmcrextra.integration.*;
import dev.mmcrextra.MissionContent;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import com.rekindled.embers.power.DefaultEmberCapability;
import com.rekindled.embers.api.capabilities.EmbersCapabilities;
/** Native Ember capability: the original attached receiver pushes into this store. */
public final class EmberPort extends NativeStoragePort {
 public static final int CAPACITY=32000;
 public static final ResourceLocation KEY=ResourceLocation.parse("embers:ember");
 private final DefaultEmberCapability storage=new DefaultEmberCapability(){@Override public void onContentsChanged(){changed();}};
 public EmberPort(BlockPos p,BlockState s,CorePortKind k){super(p,s,k);storage.setEmberCapacity(CAPACITY);}
 @Override public boolean acceptsResource(ResourceLocation id){return KEY.equals(id);}
 @Override public long capacity(){return CAPACITY;}
 @Override public long storedAmount(){return (long)storage.getEmber();}
 @Override public long amount(ResourceLocation id){return acceptsResource(id)?storedAmount():0;}
 @Override public String details(){return String.format(java.util.Locale.ROOT,"%.1f / %d",storage.getEmber(),CAPACITY);}
 @Override public long move(ResourceLocation id,long n,boolean insert,boolean simulate){if(n<=0||!acceptsResource(id))return 0;return (long)(insert?storage.addAmount(n,!simulate):storage.removeAmount(n,!simulate));}
 @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider r){super.saveAdditional(tag,r);tag.put("Ember",storage.serializeNBT());}
 @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider r){super.loadAdditional(tag,r);storage.deserializeNBT(tag.getCompound("Ember"));storage.setEmberCapacity(CAPACITY);}
 public static void register(net.neoforged.bus.api.IEventBus bus){bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->e.registerBlockEntity(EmbersCapabilities.EMBER_BLOCK_CAPABILITY,MissionContent.PORT_ENTITIES.get(CorePortKind.EMBER_INPUT).get(),(be,side)->((EmberPort)be).storage));}
}

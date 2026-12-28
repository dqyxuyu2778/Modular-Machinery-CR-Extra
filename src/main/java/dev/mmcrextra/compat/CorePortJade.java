package dev.mmcrextra.compat;
import dev.mmcrextra.*;
import dev.mmcrextra.integration.*;
import snownee.jade.api.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
@WailaPlugin
public final class CorePortJade implements IWailaPlugin {
 public void register(IWailaCommonRegistration r){r.registerBlockDataProvider(new Provider(),CorePortEntity.class);}
 public void registerClient(IWailaClientRegistration r){r.registerBlockComponent(new Provider(),CorePortBlock.class);r.addTooltipCollectedCallback(new NativeJadeDedup());MissionContent.PORT_BLOCKS.values().forEach(b->r.usePickedResult(b.get()));r.addItemModNameCallback(stack->stack.getItem() instanceof net.minecraft.world.item.BlockItem item&&item.getBlock() instanceof CorePortBlock?"Modular Machinery CR Extra":null);}
 public static final class Provider implements IServerDataProvider<BlockAccessor>,IBlockComponentProvider {
  public ResourceLocation getUid(){return MMCRExtra.id("mmcr_port");}
  public void appendServerData(CompoundTag data,BlockAccessor a){if(a.getBlockEntity() instanceof CorePortEntity p){if(p.portKind==CorePortKind.LUMEN_INPUT)return;data.putString("eotpFamily",p.portKind.family());if(p instanceof dev.mmcrextra.integration.optional.ApotheosisPort sensor){
   data.put("enchanting",sensor.enchanting.published().save());
   var failure=sensor.rejection();
   if(failure!=null)data.putString("enchantingFailure",Component.Serializer.toJson(failure,a.getLevel().registryAccess()));
   return;
  }data.putLong("eotpAmount",p.storedAmount());data.putString("eotpDetails",p.details());data.putDouble("eotpRadiation",p.radiation());}}
  public void appendTooltip(ITooltip tip,BlockAccessor a,snownee.jade.api.config.IPluginConfig config){var d=a.getServerData();if(!d.contains("eotpFamily"))return;
   if(d.getString("eotpFamily").equals("apotheosis")&&Integrations.has("apothic_enchanting")){if(d.contains("enchanting")){
    ApotheosisJade.append(tip,dev.mmcrextra.api.enchant.StatSnapshot.load(d.getCompound("enchanting")));
    if(d.contains("enchantingFailure")){
     var failure=Component.Serializer.fromJson(d.getString("enchantingFailure"),a.getLevel().registryAccess());
     if(failure!=null)tip.add(failure);
    }
   }else ApotheosisJade.append(tip,d.getString("eotpDetails"));
   return;}
   for(var line:PortReadings.lines(d.getString("eotpFamily"),d.getString("eotpDetails"),d.getLong("eotpAmount"),d.getDouble("eotpRadiation")))tip.add(line);
  }
 }
}

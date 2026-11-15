package dev.mmcrextra;
import org.spongepowered.asm.mixin.extensibility.*;
import org.objectweb.asm.tree.ClassNode;
import java.util.*;
/** Gate before Mixin reads target/member descriptors from absent integrations. */
public final class OptionalMixins implements IMixinConfigPlugin {
 private static boolean has(String id){return net.neoforged.fml.loading.FMLLoader.getLoadingModList().getModFileById(id)!=null;}
 public boolean shouldApplyMixin(String target,String mixin){String name=mixin.substring(mixin.lastIndexOf('.')+1);return switch(name){
  case "ExtraPatternBatchMixin","ExtraPatternModelMixin","ExtraPatternTypeMixin","ExtraPatternMenuMixin","BufferedCraftingMixin","BufferedPatternEntityMixin","CoreInventoryFilterAccessor","CoreInterfaceMenuPolicyMixin","CorePatternInputMixin"->has("ae2");
  case "CorePatternEssentiaSupportMixin","CoreNativeUpgradePanelMixin"->has("ae2")&&has("thaumicenergistics_ce");
  case "ExtraMetadataRecipePresentationMixin","ExtraMetadataRecipeLayoutMixin","ExtraMetadataRecipeDisplayMixin"->has("jei");
  default->true;};}
 public void onLoad(String pkg){} public String getRefMapperConfig(){return null;}
 public void acceptTargets(Set<String> mine,Set<String> others){} public List<String> getMixins(){return null;}
 public void preApply(String target,ClassNode node,String mixin,IMixinInfo info){}
 public void postApply(String target,ClassNode node,String mixin,IMixinInfo info){}
}

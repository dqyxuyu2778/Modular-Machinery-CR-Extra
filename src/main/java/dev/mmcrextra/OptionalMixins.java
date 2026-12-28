package dev.mmcrextra;
import org.spongepowered.asm.mixin.extensibility.*;
import org.objectweb.asm.tree.ClassNode;
import java.util.*;
/** Gate before Mixin reads target/member descriptors from absent integrations. */
public final class OptionalMixins implements IMixinConfigPlugin {
 private static boolean has(String id){return net.neoforged.fml.loading.FMLLoader.getLoadingModList().getModFileById(id)!=null;}
 private static boolean revived(){
  var file=net.neoforged.fml.loading.FMLLoader.getLoadingModList().getModFileById("botania");
  if(file==null)return false;
  var jar=file.getFile();
  return java.nio.file.Files.isRegularFile(jar.findResource("velrondevs/botania/api/BotaniaCapabilities.class"))
   &&java.nio.file.Files.isRegularFile(jar.findResource("velrondevs/botania/common/block/block_entity/AlfheimPortalBlockEntity.class"))
   &&!java.nio.file.Files.isRegularFile(jar.findResource("vazkii/botania/neoforge/NeoForgeCommonInitializer.class"));
 }
 public boolean shouldApplyMixin(String target,String mixin){String name=mixin.substring(mixin.lastIndexOf('.')+1);return switch(name){
  case "RevivedBridgeMixin","RevivedClientMixin","RevivedPortalPoolsMixin","PortalRuntimeMixin"->revived();
  case "RevivedPortalLineMixin","RevivedManaIconMixin"->revived()&&has("jei");
  case "RevivedPortalScriptMixin"->revived()&&has("kubejs");
  case "InfuserBlockEntityMixin","InfusingRecipeMixin","InfusingCategoryMixin" ->
      (!name.equals("InfusingCategoryMixin") || has("jei")) && has("apothic_enchanting")
      && has("create") && has("create_dragons_plus") && has("create_enchantment_industry");
  case "LdControllerMixin"->has("ldlib2");
  case "PatternPagesMixin","PatternPageScreenMixin","PatternRefundTooltipMixin","ExtraSlotPositionAccessor","ExtraPatternTypeMixin","ExtraPatternMenuMixin","BufferedCraftingMixin","BufferedPatternEntityMixin","BufferedReturnMixin","CoreInventoryFilterAccessor","CoreInterfaceMenuPolicyMixin"->has("ae2");
  case "CorePatternEssentiaSupportMixin","CoreNativeUpgradePanelMixin"->has("ae2")&&has("thaumaturge")&&has("thaumicenergistics_ce");
  case "SpellStartGateMixin"->has("irons_spellbooks");
  case "AuraFixedTooltipMixin"->has("jei")&&has("thaumaturge");
  case "ExtraMetadataRecipePresentationMixin","ExtraMetadataRecipeLayoutMixin",
       "RecipePageMixin","RecipeDisplayProjectionMixin"->has("jei");
  default->true;};}
 public void onLoad(String pkg){} public String getRefMapperConfig(){return null;}
 public void acceptTargets(Set<String> mine,Set<String> others){} public List<String> getMixins(){return null;}
 public void preApply(String target,ClassNode node,String mixin,IMixinInfo info){}
 public void postApply(String target,ClassNode node,String mixin,IMixinInfo info){}
}

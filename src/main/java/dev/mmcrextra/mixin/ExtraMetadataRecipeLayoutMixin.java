package dev.mmcrextra.mixin;
import cn.howxu.mmcr.compat.jei.*;
import dev.mmcrextra.integration.client.jei.ExtraRecipeMetadata;
import java.util.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Reserve metadata rows only for declared Spiritus or Apotheosis requirements. */
@Mixin(value=MachineRecipeLayout.class,remap=false)
public abstract class ExtraMetadataRecipeLayoutMixin {
 @Shadow private static List<Integer> metadataRowHeights(MachineRecipeDisplay display,List<JeiDisplayEntry> entries,int detailCount){throw new AssertionError();}
 @Shadow private static List<MachineRecipeLayout.MetadataPage> metadataPages(List<Integer> rows,int y,int capacity){throw new AssertionError();}
 @Inject(method="metadataRowHeights",at=@At("RETURN"),cancellable=true)
 private static void extra$rows(MachineRecipeDisplay recipe,List<JeiDisplayEntry> entries,int detailCount,CallbackInfoReturnable<List<Integer>> cir){if(ExtraRecipeMetadata.applies(recipe)){var rows=new ArrayList<>(cir.getReturnValue());ExtraRecipeMetadata.rows(recipe,rows);cir.setReturnValue(rows);}}
 @Inject(method="informationTextY",at=@At("RETURN"),cancellable=true)
 private void extra$information(MachineRecipeDisplay recipe,CallbackInfoReturnable<Integer> cir){if(ExtraRecipeMetadata.applies(recipe))cir.setReturnValue(cir.getReturnValue()+ExtraRecipeMetadata.height(recipe));}
 @Inject(method="forDisplay(Lcn/howxu/mmcr/compat/jei/MachineRecipeDisplay;I)Lcn/howxu/mmcr/compat/jei/MachineRecipeLayout;",at=@At("RETURN"),cancellable=true)
 private static void extra$pages(MachineRecipeDisplay recipe,int scale,CallbackInfoReturnable<MachineRecipeLayout> cir){
  if(!ExtraRecipeMetadata.applies(recipe))return;
  var l=cir.getReturnValue();
  int detailCount=1+recipe.energyInputs().size()+recipe.energyOutputs().size()+l.detailRows().size();
  var rows=metadataRowHeights(recipe,recipe.entries(),detailCount);
  if(l.metadataViewportHeight()<32 || rows.stream().mapToInt(Integer::intValue).sum()<=l.metadataViewportHeight()-2)return;
  var pages=metadataPages(rows,l.metadataViewportY(),l.metadataViewportHeight()-14);
  cir.setReturnValue(new MachineRecipeLayout(l.width(),l.height(),l.inputs(),l.outputs(),l.arrow(),l.sourceTextLines(),l.manaRows(),pages,l.metadataViewportY(),l.metadataViewportHeight(),l.durationTextX(),l.hostRequirementTextY(),l.durationTextY(),l.transferButtonX(),l.transferButtonY(),l.detailRows()));
 }
}

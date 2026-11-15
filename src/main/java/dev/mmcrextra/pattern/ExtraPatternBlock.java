package dev.mmcrextra.pattern;
import cn.howxu.mmcr.internal.block.IOPortBlock;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import appeng.menu.locator.MenuLocators;
import java.util.function.Supplier;
public final class ExtraPatternBlock extends IOPortBlock {
 public ExtraPatternBlock(ExtraPatternKind k,Supplier<? extends BlockEntityType<?>> t,Properties p){super(k,t,p);}
 @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit){
  if(!l.isClientSide&&l.getBlockEntity(p) instanceof PatternInterfaceBlockEntity h)h.openMenu(player,MenuLocators.forBlockEntity(h));
  return InteractionResult.sidedSuccess(l.isClientSide);
 }
}

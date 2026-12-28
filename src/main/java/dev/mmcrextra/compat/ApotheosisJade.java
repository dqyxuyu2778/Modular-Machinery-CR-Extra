package dev.mmcrextra.compat;
import dev.shadowsoffire.apothic_enchanting.util.TooltipUtil;
import net.minecraft.ChatFormatting;
import dev.mmcrextra.api.enchant.*;
import dev.mmcrextra.integration.apotheosis.ApotheosisStat;
import static dev.mmcrextra.api.enchant.IndustrialEnchanting.*;
import net.minecraft.network.chat.Component;
import snownee.jade.api.ITooltip;
/** Native shelf wording/colors, with absolute machine totals instead of contributions. */
public final class ApotheosisJade {
 private static final int ROWS = 6;
 public static void append(ITooltip tooltip, StatSnapshot frame) {
  if (!frame.valid() || frame.values().isEmpty()) return;
  var keys = EnchantText.ordered(frame.values().keySet());
  int pages = (keys.size()+ROWS-1)/ROWS;
  int page = (int)(net.minecraft.Util.getMillis()/3500L%pages);
  var title = Component.translatable("jade.mmcr_extra.current_machine_attributes").withStyle(ChatFormatting.GOLD);
  if (pages>1) title.append(" ").append(Component.translatable("gui.mmcr_extra.enchant.page",page+1,pages)
          .withStyle(ChatFormatting.GRAY));
  tooltip.add(title);
  for (int i=page*ROWS; i<Math.min(keys.size(),(page+1)*ROWS); i++) {
   var key = keys.get(i);
   double value = frame.value(key);
   if (key.equals(ETERNA)) tooltip.add(TooltipUtil.lang("info","eterna",ApotheosisStat.format(value)).withStyle(ChatFormatting.GREEN));
   else if (key.equals(QUANTA)) tooltip.add(TooltipUtil.lang("info","quanta",ApotheosisStat.format(value)).withStyle(ChatFormatting.RED));
   else if (key.equals(ARCANA)) tooltip.add(TooltipUtil.lang("info","arcana",ApotheosisStat.format(value)).withStyle(ChatFormatting.DARK_PURPLE));
   else tooltip.add(EnchantText.current(key, value));
  }
 }
 public static void append(ITooltip tooltip,String details){
  var values=details.split(";");if(values.length!=3)return;
  tooltip.add(Component.translatable("jade.mmcr_extra.current_machine_attributes").withStyle(ChatFormatting.GOLD));
  tooltip.add(TooltipUtil.lang("info","eterna",values[0]).withStyle(ChatFormatting.GREEN));
  tooltip.add(TooltipUtil.lang("info","quanta",values[2]).withStyle(ChatFormatting.RED));
  tooltip.add(TooltipUtil.lang("info","arcana",values[1]).withStyle(ChatFormatting.DARK_PURPLE));
 }
}

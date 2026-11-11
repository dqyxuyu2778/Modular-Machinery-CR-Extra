package dev.mmcrextra.compat;
import dev.shadowsoffire.apothic_enchanting.util.TooltipUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import snownee.jade.api.ITooltip;
/** Native shelf wording/colors, with absolute machine totals instead of contributions. */
public final class ApotheosisJade {
 public static void append(ITooltip tooltip,String details){
  var values=details.split(";");if(values.length!=3)return;
  tooltip.add(Component.translatable("jade.mmcr_extra.current_machine_attributes").withStyle(ChatFormatting.GOLD));
  tooltip.add(TooltipUtil.lang("info","eterna",values[0]).withStyle(ChatFormatting.GREEN));
  tooltip.add(TooltipUtil.lang("info","quanta",values[2]).withStyle(ChatFormatting.RED));
  tooltip.add(TooltipUtil.lang("info","arcana",values[1]).withStyle(ChatFormatting.DARK_PURPLE));
 }
}

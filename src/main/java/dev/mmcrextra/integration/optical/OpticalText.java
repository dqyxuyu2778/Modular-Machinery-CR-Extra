package dev.mmcrextra.integration.optical;

import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

public final class OpticalText {
    private OpticalText() {}
    private static Component property(String value) {
        return Component.translatable("gui.mmcr_extra.beam." + value);
    }
    private static Component attribute(String key) {
        return Component.translatableWithFallback("beam_attribute." + key.replace(':','.'),key);
    }
    private static String amount(float n) {
        return n == (long)n ? Long.toString((long)n) : Float.toString(n);
    }
    private static Component rgb(int value) {
        return Component.literal(String.format(Locale.ROOT,"#%06X",value)).withColor(value);
    }

    public static void preview(List<Component> tooltip, OpticalRequirement r) {
        var title = property(r.beamType()).copy();
        if (r.minIntensity()>0) title.append("  ≥ " + amount(r.minIntensity()));
        tooltip.add(title.withStyle(ChatFormatting.AQUA));
        if (!"any".equals(r.polarization())) tooltip.add(property(r.polarization()));
        if (!"any".equals(r.from())) tooltip.add(Component.translatable("gui.mmcr_extra.beam.incidence",property(r.from())));
        if (r.color() >= 0) tooltip.add(rgb(r.color()));
        for (String k : r.attributes()) tooltip.add(attribute(k));
    }
    public static List<Component> lines(String encoded) {
        if (encoded.isEmpty()) return List.of(property("awaiting"));
        var lines = new ArrayList<Component>();
        for (String part : encoded.split(";")) {
            var f = part.split("\\|",-1);
            if (f.length != 6) continue;
            try {
                var line = property(f[4]).copy().append(" · ").append(property(f[0])).append("  " + amount(Float.parseFloat(f[1])));
                lines.add(line);
                lines.add(property(f[2]).copy().append("  ").append(rgb(Integer.parseInt(f[3],16))));
                if (!f[5].isEmpty()) for (String k : f[5].split(",")) lines.add(attribute(k));
            } catch (NumberFormatException ignored) { /* Skip incomplete client snapshot. */ }
        }
        return List.copyOf(lines);
    }
}

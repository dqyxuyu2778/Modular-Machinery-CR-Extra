package dev.mmcrextra.integration.optical;

import java.util.List;
import java.util.Locale;

/** All constraints must hold on one physical ray. No attribute or intensity pooling. */
public record BeamReading(String band, float intensity, String polarization, int rgb, String from, List<String> attributes) {
    public BeamReading {
        band = band.toLowerCase(Locale.ROOT);
        polarization = polarization.toLowerCase(Locale.ROOT);
        attributes = List.copyOf(attributes);
    }
    public boolean matches(String type, float minimum, String polar, int color, String side, List<String> required) {
        return intensity > 0 && Float.isFinite(intensity) && intensity >= minimum
                && ("any".equals(type) || band.equals(type))
                && ("any".equals(polar) || polarization.equals(polar))
                && (color == -1 || color == rgb)
                && ("any".equals(side) || from.equals(side))
                && attributes.containsAll(required);
    }
    public String encode() {
        return band + "|" + intensity + "|" + polarization + "|" + Integer.toHexString(rgb)
                + "|" + from + "|" + String.join(",", attributes);
    }
}

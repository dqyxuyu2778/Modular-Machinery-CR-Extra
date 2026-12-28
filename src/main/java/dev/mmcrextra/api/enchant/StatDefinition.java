package dev.mmcrextra.api.enchant;

/** A block-independent attribute descriptor. Display precision is not processing precision. */
public record StatDefinition(double min, double max, double defaultValue, int color,
                             String translationKey, String unit, int precision, int order) {
    public StatDefinition {
        if (!Double.isFinite(min) || !Double.isFinite(max) || !Double.isFinite(defaultValue)
                || min > max || defaultValue < min || defaultValue > max)
            throw new IllegalArgumentException("Expected finite min <= default <= max");
        if (color < 0 || color > 0xffffff) throw new IllegalArgumentException("Expected #RRGGBB");
        if (translationKey == null || translationKey.isBlank() || translationKey.length() > 256)
            throw new IllegalArgumentException("Missing or oversized translation_key");
        if (unit == null || unit.length() > 32 || precision < 0 || precision > 15)
            throw new IllegalArgumentException("Expected a short unit and precision 0..15");
    }
}

package dev.mmcrextra.compat;
/** Extend the existing integration's host allow-list; retain its config and access-card gate. */
public final class CorePatternEssentiaSupport {
 private CorePatternEssentiaSupport(){}
 public static boolean supported(boolean original,Object host){return host instanceof cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceHost?thaumicenergistics_ce.ThEConfig.PATTERN_PROVIDER_AE2.get():original;}
}

package dev.mmcrextra.integration;
import net.minecraft.resources.ResourceLocation;
public interface SpellControl {
 SpellControl NONE=new SpellControl(){};
 default String spellId(){return "";} default int remaining(){return 0;}
 default void restoreLock(int ticks){} default void tick(){} default void cancel(){}
 default boolean canCast(ResourceLocation id,int level,boolean continuous){return false;}
 default boolean start(ResourceLocation id,int level,boolean continuous){return false;}
}

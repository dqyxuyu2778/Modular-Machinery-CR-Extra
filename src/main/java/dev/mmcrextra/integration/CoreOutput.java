package dev.mmcrextra.integration;
import cn.howxu.mmcr.api.recipe.*;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
/** Native output identity, persistence, scaling and requirement projection. */
public record CoreOutput(CoreRequirement requirement,float chance) implements MachineOutput {
 public static final net.minecraft.resources.ResourceLocation ID=dev.mmcrextra.MMCRExtra.id("integration_output");
 public static final MapCodec<CoreOutput> CODEC=RecordCodecBuilder.mapCodec(i->i.group(Codec.STRING.fieldOf("type").forGetter(o->ID.toString()),CoreRequirement.CODEC.codec().fieldOf("requirement").forGetter(CoreOutput::requirement),Codec.floatRange(0,1).optionalFieldOf("chance",1F).forGetter(CoreOutput::chance)).apply(i,(type,r,c)->new CoreOutput(r,c)));
 public static final OutputType<CoreOutput> TYPE=new OutputType.Definition<>(ID,CODEC,(o,c)->new CoreOutput(o.requirement,c),(o,m)->o,o->o,OutputType.Presentation.defaults(ID),ID.toString(),(o,t)->o.withTags(t),r->r instanceof CoreRequirement c&&c.io()==RecipeModifier.IOType.OUTPUT,r->r instanceof CoreRequirement c&&c.io()==RecipeModifier.IOType.OUTPUT?new CoreOutput(c,1):null);
 public CoreOutput{if(requirement.io()!=RecipeModifier.IOType.OUTPUT||!Float.isFinite(chance)||chance<0||chance>1)throw new IllegalArgumentException("Invalid core output");}
 public long amount(){return requirement.amount();}
 public OutputType<CoreOutput> outputType(){return TYPE;}
 public CoreRequirement withTags(List<String> tags){var r=requirement;return new CoreRequirement(r.kind(),r.io(),r.key(),r.amount(),r.minimum(),r.maximum(),r.spellLevel(),r.continuous(),tags);}
 public CoreOutput scaled(long n,float c){var r=requirement;return new CoreOutput(new CoreRequirement(r.kind(),r.io(),r.key(),n,r.minimum(),r.maximum(),r.spellLevel(),r.continuous(),r.tags()),c);}
 public net.minecraft.world.item.ItemStack identity(){var stack=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER);var tag=new net.minecraft.nbt.CompoundTag();tag.putString("Kind",requirement.kind().toString());tag.putString("Key",requirement.key().toString());tag.putInt("Level",requirement.spellLevel());tag.putBoolean("Continuous",requirement.continuous());stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tag));return stack;}

    private record Resource(net.minecraft.resources.ResourceLocation kind,
                            net.minecraft.resources.ResourceLocation key,
                            int spellLevel, boolean continuous) {}
    @Override public Object aggregationIdentity() {
        return new Resource(requirement.kind(), requirement.key(), requirement.spellLevel(), requirement.continuous());
    }

    @Override public MachineOutput withAmount(long amount, float probability) { return scaled(amount, probability); }
    @Override public boolean sameResource(MachineOutput other, java.util.function.BooleanSupplier opaque) {
        return other instanceof CoreOutput o && aggregationIdentity().equals(o.aggregationIdentity());
    }
}

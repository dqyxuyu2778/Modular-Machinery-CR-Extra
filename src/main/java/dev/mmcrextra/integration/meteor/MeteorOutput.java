package dev.mmcrextra.integration.meteor;
import cn.howxu.mmcr.api.recipe.*;import com.mojang.serialization.*;import com.mojang.serialization.codecs.RecordCodecBuilder;import dev.mmcrextra.MMCRExtra;import net.minecraft.resources.ResourceLocation;import java.util.*;
public record MeteorOutput(ResourceLocation catalyst,float chance,List<String> tags) implements MachineOutput {
 public static final ResourceLocation ID=MMCRExtra.extraId("meteor");
 public static final MapCodec<MeteorOutput> CODEC=RecordCodecBuilder.mapCodec(i->i.group(Codec.STRING.fieldOf("type").forGetter(o->ID.toString()),ResourceLocation.CODEC.fieldOf("catalyst").forGetter(MeteorOutput::catalyst),Codec.floatRange(0,1).optionalFieldOf("chance",1F).forGetter(MeteorOutput::chance),Codec.STRING.listOf().optionalFieldOf("tags",List.of()).forGetter(MeteorOutput::tags)).apply(i,(t,c,p,tags)->new MeteorOutput(c,p,tags)));
 public static final OutputType<MeteorOutput> TYPE=new OutputType.Definition<>(ID,CODEC,(o,c)->new MeteorOutput(o.catalyst,c,o.tags),(o,m)->o,o->o,OutputType.Presentation.defaults(ID),ID.toString(),(o,t)->new MeteorRequirement(o.catalyst,t),r->r instanceof MeteorRequirement,r->r instanceof MeteorRequirement m?new MeteorOutput(m.catalyst(),1,m.tags()):null);
 public MeteorOutput{Objects.requireNonNull(catalyst);if(!Float.isFinite(chance)||chance<0||chance>1)throw new IllegalArgumentException("Invalid chance");tags=List.copyOf(tags);}
 public long amount(){return 1;}public OutputType<MeteorOutput> outputType(){return TYPE;}
 public net.minecraft.world.item.ItemStack identity(){var stack=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER);var tag=new net.minecraft.nbt.CompoundTag();tag.putString("MeteorCatalyst",catalyst.toString());stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tag));return stack;}
 public MeteorOutput scaled(long amount,float chance){if(amount!=1)throw new IllegalArgumentException("Meteor output requires one native meteor per recipe execution");return new MeteorOutput(catalyst,chance,tags);}

    @Override public Object aggregationIdentity() { return catalyst; }

    @Override public cn.howxu.mmcr.api.recipe.MachineOutput withAmount(long n, float probability) {
        return scaled(n, probability);
    }
}

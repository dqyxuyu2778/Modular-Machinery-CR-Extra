package dev.mmcrextra.integration;
import dev.mmcrextra.*;
import cn.howxu.mmcr.api.capability.*;
import cn.howxu.mmcr.api.capability.type.CapabilityBinding;
import cn.howxu.mmcr.api.port.PortDefinition;
import cn.howxu.mmcr.internal.port.*;
import cn.howxu.mmcr.util.IOType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import java.util.List;
public enum CorePortKind implements IOPortKind {
 BIOME_SENSOR("biome_sensor","biome",false,false),
 ESSENTIA_INPUT("essentia_input","essentia",false,false),ESSENTIA_OUTPUT("essentia_output","essentia",true,false),
 ME_ESSENTIA_INPUT("me_essentia_input","essentia",false,true),ME_ESSENTIA_OUTPUT("me_essentia_output","essentia",true,true),
 ME_LUMEN_INPUT("me_lumen_input","lumen",false,true),RADIATION_SENSOR("radiation_sensor","radiation",false,false),
 SPELL_OUTPUT("spell_output","spell",true,false),CONTINUOUS_SPELL_OUTPUT("continuous_spell_output","spell",true,false),
 SPIRITUS_INPUT("spiritus_input","spiritus",false,false),
 APOTHEOSIS_SENSOR("apotheosis_sensor","apotheosis",false,false);
 private final String name,family;public final boolean me,output;
 CorePortKind(String name,String family,boolean output,boolean me){this.name=name;this.family=family;this.output=output;this.me=me;}
 @Override public String id(){return "mmcr_"+name;}
 public String family(){return family;}
 public CapabilityType capabilityType(){return new CapabilityType(MMCRExtra.id(family));}
 @Override public IOType ioType(){return output?IOType.OUTPUT:IOType.INPUT;}
 @Override public BlockEntityType.BlockEntitySupplier<CorePortEntity> entityFactory(){return (p,s)->Integrations.create(p,s,this);}
 @Override public PortDefinition definition(){return PortDefinition.of(MMCRExtra.id(id()),new CapabilityBinding(capabilityType(),CapabilityDirections.of(ioType()),ctx->new CorePortCapability((CorePortEntity)ctx.host()),(binding,tier)->true));}
 @Override public List<PortFamilyDescriptor> families(){return List.of(new PortFamilyDescriptor(MMCRExtra.id(family),ioType(),0,List.of(id())));}
}

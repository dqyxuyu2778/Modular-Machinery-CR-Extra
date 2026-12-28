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
 DRAGON_BREATH_INPUT("dragon_breath_input","dragon_breath",false,false),
 BATCH_PROCESSING("batch_processing","batch",false,false),
 SOUL_ENERGY_INPUT("soul_energy_input","soul_energy",false,false),METEOR_OUTPUT("meteor_output","meteor",true,false),
 LUMEN_INPUT("lumen_input","lumen",false,false),ELEMENT_INPUT("element_input","element",false,false),EMBER_INPUT("ember_input","ember",false,false),
 BIOME_SENSOR("biome_sensor","biome",false,false),
 WEATHER_SENSOR("weather_sensor","weather",false,false),DIMENSION_SENSOR("dimension_sensor","dimension",false,false),
 MOON_PHASE_SENSOR("moon_phase_sensor","moon_phase",false,false),TIME_SENSOR("time_sensor","time",false,false),
 ESSENTIA_INPUT("essentia_input","essentia",false,false),ESSENTIA_OUTPUT("essentia_output","essentia",true,false),
 ME_ESSENTIA_INPUT("me_essentia_input","essentia",false,true),ME_ESSENTIA_OUTPUT("me_essentia_output","essentia",true,true),
 ME_LUMEN_INPUT("me_lumen_input","lumen",false,true),RADIATION_SENSOR("radiation_sensor","radiation",false,false),
 SPELL_OUTPUT("spell_output","spell",true,false),CONTINUOUS_SPELL_OUTPUT("continuous_spell_output","spell",true,false),
 SPIRITUS_INPUT("spiritus_input","spiritus",false,false),
 APOTHEOSIS_SENSOR("apotheosis_sensor","apotheosis",false,false),
 OPTICAL_BEAM_INPUT("optical_beam_input","optical_beam",false,false),
 ANVIL_GRID_INPUT("anvil_grid_input","anvil_grid",false,false),
 VIS_INPUT("vis_input","vis",false,false), FLUX_INPUT("flux_input","flux",false,false),
 ENTROPY_SENSOR("entropy_sensor","apotheosis",false,false);
 private final String name,family;public final boolean me,output;
 CorePortKind(String name,String family,boolean output,boolean me){this.name=name;this.family=family;this.output=output;this.me=me;}
 @Override public String id(){return "mmcr_"+name;}
 public String family(){return family;}
 public boolean enchantingSensor(){return this==APOTHEOSIS_SENSOR||this==ENTROPY_SENSOR;}
 public boolean worldSensor(){return this==WEATHER_SENSOR||this==DIMENSION_SENSOR||this==MOON_PHASE_SENSOR||this==TIME_SENSOR;}
 public boolean nativeNamespace(){return this==VIS_INPUT||this==FLUX_INPUT||this==ANVIL_GRID_INPUT||this==OPTICAL_BEAM_INPUT||this==DRAGON_BREATH_INPUT||this==BATCH_PROCESSING||this==SOUL_ENERGY_INPUT||this==METEOR_OUTPUT||worldSensor()||this==LUMEN_INPUT||this==ELEMENT_INPUT||this==EMBER_INPUT;}
 public net.minecraft.resources.ResourceLocation resourceId(){return nativeNamespace()?MMCRExtra.extraId(id()):MMCRExtra.id(id());}
 public net.minecraft.resources.ResourceLocation familyId(){
  if (this==LUMEN_INPUT) return MMCRExtra.extraId("ambient_lumen");
  return nativeNamespace()?MMCRExtra.extraId(family):MMCRExtra.id(family);}
 public CapabilityType capabilityType(){return new CapabilityType(familyId());}
 @Override public IOType ioType(){return output?IOType.OUTPUT:IOType.INPUT;}
 @Override public BlockEntityType.BlockEntitySupplier<CorePortEntity> entityFactory(){return (p,s)->Integrations.create(p,s,this);}
 @Override public PortDefinition definition(){return PortDefinition.of(resourceId(),new CapabilityBinding(capabilityType(),CapabilityDirections.of(ioType()),ctx->new CorePortCapability((CorePortEntity)ctx.host()),(binding,tier)->true));}
 @Override public List<PortFamilyDescriptor> families(){return List.of(new PortFamilyDescriptor(familyId(),ioType(),0,List.of(id())));}
}

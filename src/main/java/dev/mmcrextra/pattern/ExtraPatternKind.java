package dev.mmcrextra.pattern;
import appeng.api.networking.IManagedGridNode;
import appeng.helpers.patternprovider.*;
import cn.howxu.mmcr.api.capability.CapabilityDirections;
import cn.howxu.mmcr.api.port.PortDefinition;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.adapter.AE2ResourceFamilies;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.kind.PatternLogicKind;
import cn.howxu.mmcr.compat.appliedenergistics2.loaded.tile.PatternInterfaceBlockEntity;
import cn.howxu.mmcr.internal.port.PortFamilyDescriptor;
import cn.howxu.mmcr.internal.tile.IOPortBlockEntity;
import cn.howxu.mmcr.util.IOType;
import dev.mmcrextra.MMCRExtra;
import net.minecraft.world.level.block.entity.BlockEntityType;
import java.util.List;
public record ExtraPatternKind(String id,int slots,boolean buffered) implements PatternLogicKind {
 public IOType ioType(){return IOType.INPUT;}
 public List<PortFamilyDescriptor> families(){return AE2ResourceFamilies.patternFamilies();}
 public PortDefinition definition(){return AE2ResourceFamilies.definition(MMCRExtra.extraId(id),List.of(
  AE2ResourceFamilies.itemBinding(CapabilityDirections.bidirectional(),h->h.nativeItemHandler(),false),
  AE2ResourceFamilies.fluidBinding(CapabilityDirections.bidirectional(),h->h.nativeFluidHandler(),false)));}
 public BlockEntityType.BlockEntitySupplier<PatternInterfaceBlockEntity> entityFactory(){return (p,s)->new PatternInterfaceBlockEntity(p,s,this);}
 public PatternProviderLogic createPatternLogic(IManagedGridNode n,PatternProviderLogicHost h){return new PatternProviderLogic(n,h,slots);}
 public void tick(IOPortBlockEntity be){if(buffered&&be instanceof PatternInterfaceBlockEntity h)BufferedPatternQueue.schedule(h);}
 public List<String> modDependencies(){return List.of("ae2");}
}

package dev.mmcrextra.integration.apotheosis;
import cn.howxu.mmcr.api.capability.MachineCapability;
import cn.howxu.mmcr.api.capability.plan.PlanningContext;
import cn.howxu.mmcr.api.capability.plan.RequirementPlan;
import org.jetbrains.annotations.Nullable;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.api.recipe.requirement.*;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.mmcrextra.MMCRExtra;
import dev.mmcrextra.integration.*;
import java.util.*;
/** Unconsumed per-tick condition, using the same native MMCR validation stage as the other sensors. */
public record ApotheosisRequirement(ApotheosisStat stat,double minimum,double maximum,List<String> tags) implements MachineRequirement, SensorPlan.Admission {
 private static final Codec<Double> BOUND=Codec.DOUBLE.validate(n->Double.isFinite(n)&&n>=0&&n<=100&&java.math.BigDecimal.valueOf(n).stripTrailingZeros().scale()<=1?DataResult.success(n):DataResult.error(()->"Apotheosis bounds must be 0..100 with at most one decimal place"));
 public static final MapCodec<ApotheosisRequirement> CODEC=RecordCodecBuilder.<ApotheosisRequirement>mapCodec(i->i.group(
  Codec.STRING.fieldOf("type").forGetter(r->"mmcr_extra:apotheosis"),ApotheosisStat.CODEC.fieldOf("stat").forGetter(ApotheosisRequirement::stat),
  BOUND.optionalFieldOf("min",0D).forGetter(ApotheosisRequirement::minimum),BOUND.optionalFieldOf("max",100D).forGetter(ApotheosisRequirement::maximum),
  Codec.STRING.listOf().optionalFieldOf("tags",List.of()).forGetter(ApotheosisRequirement::tags)
 ).apply(i,(ignored,s,min,max,tags)->new ApotheosisRequirement(s,min,max,tags))).validate(r->r.minimum<=r.maximum?DataResult.success(r):DataResult.error(()->"Minimum exceeds maximum"));
 public static final RequirementType<ApotheosisRequirement> TYPE=new RequirementType.Definition<>(MMCRExtra.id("apotheosis"),CODEC,new Handler());
 public ApotheosisRequirement{Objects.requireNonNull(stat);if(!Double.isFinite(minimum)||!Double.isFinite(maximum)||minimum<0||maximum>100||minimum>maximum)throw new IllegalArgumentException("Invalid Apotheosis range");tags=List.copyOf(tags);}
 public RequirementType<ApotheosisRequirement> type(){return TYPE;}
 public RecipeModifier.IOType io(){return RecipeModifier.IOType.INPUT;}
 public static void register(){RequirementHandlerRegistry.register(TYPE);}
 public boolean matches(ApotheosisStats.Reading r){return r.valid()&&r.value(stat)>=minimum&&r.value(stat)<=maximum;}
    public static final class Handler extends SensorPlan.Observation<ApotheosisRequirement, CorePortEntity> {
        // Preserve the existing typed JVM descriptor for compiled integrations.
        @Override public RequirementPlan plan(ApotheosisRequirement condition, List<MachineCapability> capabilities, PlanningContext context) {
            return super.plan(condition, capabilities, context);
        }

        @Override protected CorePortEntity sensor(MachineCapability capability) {
            var port = SensorPlan.port(capability, CorePortEntity.class);
            return port != null && port.portKind == CorePortKind.APOTHEOSIS_SENSOR ? port : null;
        }

        @Override protected boolean matches(ApotheosisRequirement condition, CorePortEntity port) {
            return condition.matches(ApotheosisStats.read(port));
        }

        @Override protected boolean matchesLive(ApotheosisRequirement condition, CorePortEntity port,
                                                @Nullable PlanningContext pass) {
            return condition.matches(ApotheosisStats.recheck(port, pass));
        }

        @Override protected Map<String, String> failureDetails(ApotheosisRequirement condition) {
            return Map.of("stat", condition.stat.getSerializedName(), "min", ApotheosisStat.format(condition.minimum),
                    "max", ApotheosisStat.format(condition.maximum));
        }
    }
}

package dev.mmcrextra.integration.optical;

import cn.howxu.mmcr.api.capability.MachineCapability;
import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.api.capability.status.BuiltinFailureReasons;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.api.recipe.requirement.*;
import cn.howxu.mmcr.internal.recipe.InputValidationOperation;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.mmcrextra.MMCRExtra;
import dev.mmcrextra.integration.*;
import java.util.*;
import net.minecraft.resources.ResourceLocation;

/** A condition on a real optical ray; not an item, fluid or transferable AE input. */
public record OpticalRequirement(String beamType, float minIntensity, String polarization, int color,
        String from, List<String> attributes, List<String> tags) implements MachineRequirement {
    public static final ResourceLocation ID = MMCRExtra.extraId("optical_beam");

    private static Codec<String> choices(String... names) {
        var values = Set.of(names);
        return Codec.STRING.validate(s -> values.contains(s) ? DataResult.success(s)
                : DataResult.error(() -> "Unrecognized optical parameter " + s + ", expected " + values));
    }
    private static final Codec<Integer> COLOR = Codec.STRING.validate(s -> s.matches("#[0-9a-fA-F]{6}")
            ? DataResult.success(s) : DataResult.error(() -> "Expected #RRGGBB, got " + s))
            .xmap(s -> Integer.parseInt(s.substring(1),16), v -> String.format(Locale.ROOT, "#%06X",v));
    private static final Codec<String> ATTRIBUTE = Codec.STRING.validate(s ->
            s.length() <= 96 && s.indexOf(':') > 0 && ResourceLocation.tryParse(s) != null && !s.endsWith(":")
                    ? DataResult.success(s) : DataResult.error(() -> "Invalid beam attribute " + s));

    public static final MapCodec<OpticalRequirement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("type").forGetter(r -> ID.toString()),
            choices("any","radio","microwave","visible","gamma").optionalFieldOf("beam_type","any").forGetter(OpticalRequirement::beamType),
            Codec.floatRange(0,Float.MAX_VALUE).optionalFieldOf("min_intensity",0f).forGetter(OpticalRequirement::minIntensity),
            choices("any","random","horizontal","vertical","diagonal_positive","diagonal_negative")
                    .optionalFieldOf("polarization","any").forGetter(OpticalRequirement::polarization),
            COLOR.optionalFieldOf("color",-1).forGetter(OpticalRequirement::color),
            choices("any","north","south","west","east","up","down").optionalFieldOf("from","any").forGetter(OpticalRequirement::from),
            ATTRIBUTE.listOf(0,8).optionalFieldOf("attributes",List.of()).forGetter(OpticalRequirement::attributes),
            MachineRequirement.TAGS_CODEC.optionalFieldOf("tags",List.of()).forGetter(OpticalRequirement::tags)
    ).apply(i,(id,band,min,polar,color,face,attrs,tags) -> new OpticalRequirement(band,min,polar,color,face,attrs,tags)));
    public static final RequirementType<OpticalRequirement> TYPE = new RequirementType.Definition<>(ID,CODEC,new Handler());

    public OpticalRequirement {
        attributes = List.copyOf(attributes);
        tags = List.copyOf(tags);
    }
    @Override public RequirementType<OpticalRequirement> type() { return TYPE; }
    @Override public RecipeModifier.IOType io() { return RecipeModifier.IOType.INPUT; }
    public static void register() { RequirementHandlerRegistry.register(TYPE); }
    boolean matches(BeamReading reading) {
        return reading.matches(beamType,minIntensity,polarization,color,from,attributes);
    }
    public static final class Handler implements SensorPlan.Handler<OpticalRequirement> {
        @Override public RequirementPlan plan(OpticalRequirement condition, List<MachineCapability> capabilities, PlanningContext ctx) {
            var ports = capabilities.stream().filter(CorePortCapability.class::isInstance)
                    .map(CorePortCapability.class::cast).map(c -> c.port)
                    .filter(OpticalPort.class::isInstance).map(OpticalPort.class::cast).distinct().toList();
            var blocked = RequirementHandlerSupport.blocked(condition, ctx, BuiltinFailureReasons.MISSING_INPUT,
                    Map.of("condition", ID.getPath(), "beam_type", condition.beamType()));
            if (ports.stream().noneMatch(p -> p.accepts(condition)))
                return new RequirementPlan(ctx.requirementIndex(),0,List.of(),blocked);
            return SensorPlan.deferred(ctx,new InputValidationOperation(() -> ports.stream().anyMatch(p -> p.accepts(condition))
                    ? CapabilityResult.successful() : CapabilityResult.failure(blocked)));
        }
    }
}

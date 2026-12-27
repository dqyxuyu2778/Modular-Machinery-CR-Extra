package dev.mmcrextra.integration.dragon;

import cn.howxu.mmcr.api.capability.*;
import cn.howxu.mmcr.api.capability.plan.PlanningContext;
import cn.howxu.mmcr.api.capability.plan.RequirementPlan;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import cn.howxu.mmcr.api.recipe.requirement.*;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.mmcrextra.MMCRExtra;
import dev.mmcrextra.integration.*;
import java.util.*;
import net.minecraft.resources.ResourceLocation;

/** Non-consumed input checked in native planning, preflight and per-tick operation. */
public record DragonBreathRequirement(String dragon, List<String> tags) implements MachineRequirement, SensorPlan.Admission {
    public static final ResourceLocation ID = MMCRExtra.extraId("dragon_breath");
    private static final Codec<String> SPECIES = Codec.STRING.validate(id -> id.matches("[a-z][a-z0-9_]*")
            && SpeciesCheck.exists(id) ? DataResult.success(id) : DataResult.error(() -> "Unknown dragon type: " + id));

    public static final MapCodec<DragonBreathRequirement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.STRING.fieldOf("type").forGetter(r -> ID.toString()),
        SPECIES.fieldOf("dragon").forGetter(DragonBreathRequirement::dragon),
        Codec.STRING.listOf().optionalFieldOf("tags", List.of()).forGetter(DragonBreathRequirement::tags)
    ).apply(i,(type,dragon,tags) -> new DragonBreathRequirement(dragon,tags)));
    public static final RequirementType<DragonBreathRequirement> TYPE =
        new RequirementType.Definition<>(ID, CODEC, new Handler());

    public DragonBreathRequirement { tags = List.copyOf(tags); }
    @Override public RequirementType<DragonBreathRequirement> type() { return TYPE; }
    @Override public RecipeModifier.IOType io() { return RecipeModifier.IOType.INPUT; }
    public static void register() { RequirementHandlerRegistry.register(TYPE); }

    private static final class SpeciesCheck {
        private static boolean exists(String id) {
            return com.iafenvoy.iceandfire.api.DragonCatalog.byEntity(id + "_dragon").isPresent();
        }
    }
    public static final class Handler extends SensorPlan.Observation<DragonBreathRequirement, DragonBreathPort> {
        // Preserve the existing typed JVM descriptor for compiled integrations.
        @Override public RequirementPlan plan(DragonBreathRequirement condition, List<MachineCapability> capabilities, PlanningContext context) {
            return super.plan(condition, capabilities, context);
        }

        @Override protected DragonBreathPort sensor(MachineCapability capability) {
            return SensorPlan.port(capability, DragonBreathPort.class);
        }

        @Override protected boolean matches(DragonBreathRequirement condition, DragonBreathPort port) {
            return port.receives(condition.dragon());
        }

        @Override protected Map<String, String> failureDetails(DragonBreathRequirement condition) {
            return Map.of("condition", ID.getPath(), "dragon", condition.dragon());
        }
    }
}

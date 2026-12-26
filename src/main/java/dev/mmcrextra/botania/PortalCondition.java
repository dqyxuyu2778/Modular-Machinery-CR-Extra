package dev.mmcrextra.botania;

import cn.howxu.mmcr.api.capability.plan.RequirementPlan;
import cn.howxu.mmcr.api.capability.status.FailureReason;
import cn.howxu.mmcr.api.capability.status.FailureReasonRegistry;
import cn.howxu.mmcr.api.recipe.requirement.*;
import cn.howxu.mmcr.api.recipe.modifier.RecipeModifier;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.mmcrextra.MMCRExtra;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** A read-only environmental requirement, never a mana payment or a physical sensor port. */
public record PortalCondition(int radius, boolean continuous) implements EnvironmentCondition {
    public static final ResourceLocation ID = MMCRExtra.extraId("alfheim_portal");
    public static final FailureReason CLOSED = new FailureReason(MMCRExtra.extraId("portal_closed"),
            "failure.mmcr_extra.alfheim_portal.closed", 60);
    private static final MapCodec<PortalCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResourceLocation.CODEC.fieldOf("type").forGetter(r -> ID),
            RecipeModifier.IO_TYPE_CODEC.optionalFieldOf("io",RecipeModifier.IOType.INPUT).forGetter(PortalCondition::io),
            Codec.intRange(1,64).optionalFieldOf("radius",16).forGetter(PortalCondition::radius),
            Codec.BOOL.optionalFieldOf("continuous",true).forGetter(PortalCondition::continuous)
    ).apply(i, (id,io,radius,continuous) -> {
        if (!io.isInput() || !ID.equals(id)) throw new IllegalArgumentException("alfheim_portal is an input condition");
        return new PortalCondition(radius,continuous);
    }));
    public static final RequirementType<PortalCondition> TYPE = new RequirementType.Definition<>(ID,CODEC,
            (value,ports,context) -> new RequirementPlan(context.requirementIndex(),context.requestedParallelism(),List.of(),null),
            value -> value);
    public PortalCondition {
        if (radius < 1 || radius > 64) throw new IllegalArgumentException("Portal radius must be 1-64");
    }
    public static void register() {
        FailureReasonRegistry.register(CLOSED);
        RequirementHandlerRegistry.register(TYPE);
        PortalIndex.register();
    }
    @Override public RequirementType<PortalCondition> type() { return TYPE; }
    @Override public @Nullable FailureReason checkEnvironment(EnvironmentSnapshot context) {
        return PortalIndex.near(context.dimension(),context.position(),radius) ? null : CLOSED;
    }
}


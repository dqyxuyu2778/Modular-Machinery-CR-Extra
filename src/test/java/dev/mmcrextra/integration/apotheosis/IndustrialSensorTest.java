package dev.mmcrextra.integration.apotheosis;

import cn.howxu.mmcr.api.capability.plan.PlanningContext;
import cn.howxu.mmcr.api.recipe.requirement.RequirementExecutionPolicy;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.mmcrextra.api.enchant.*;
import io.netty.buffer.Unpooled;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IndustrialSensorTest {
    private static final ResourceLocation A = ResourceLocation.parse("lab:one");
    private static final ResourceLocation B = ResourceLocation.parse("lab:two");

    @BeforeAll static void bootstrap() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    static ApotheosisRequirement decode(String body) {
        var json = JsonParser.parseString("{\"type\":\"mmcr_extra:apotheosis\"," + body + "}");
        return ApotheosisRequirement.CODEC.codec().parse(JsonOps.INSTANCE, json).getOrThrow();
    }

    static void roundTrip(ApotheosisRequirement r) {
        assertEquals(r, r.type().copy(r));
        var codec = r.type().syncCodec();
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY, ConnectionType.NEOFORGE);
        try {
            codec.encode(buf, r);
            assertEquals(r, codec.decode(buf));
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }

    @Test void preservesLegacyDeclarationOrderAndBounds() {
        var r = decode("\"stat\":\"quanta\",\"min\":0.1,\"tags\":[\"left\"]");
        assertEquals(new ApotheosisRequirement(ApotheosisStat.QUANTA, 0.1D, 100D, List.of("left")),r);
        assertTrue(r.matches(new ApotheosisStats.Reading(true,0,0,1)));
        assertFalse(r.matches(new ApotheosisStats.Reading(true,1000,1000,0)));
        assertFalse(r.requirements().matches(new StatSnapshot(true,Map.of(A,99D))));
        assertTrue(r.requirements().matches(new StatSnapshot(true,Map.of(IndustrialEnchanting.QUANTA,0.1D))));
        roundTrip(r);
    }

    @Test void exactNegativeAndStrictBoundsOnSinglePort() {
        var r = decode("""
                "requirements":{"lab:one":{"min":-12.25,"max":-0.25},"lab:two":{"exact":0}},"tags":["north","left"]
                """);
        roundTrip(r);
        assertFalse(r.requirements().matches(StatSnapshot.EMPTY));
        assertFalse(r.requirements().matches(new StatSnapshot(true, Map.of(A,-1D))));
        assertFalse(r.requirements().matches(new StatSnapshot(true, Map.of(B,0D))));
        for (double v : new double[]{-12.25,-0.25,-4.99}) {
            var s = new StatSnapshot(true, Map.of(A,v,B,0D));
            assertEquals(s,StatSnapshot.load(s.save()));
            assertTrue(r.requirements().matches(s));
        }
        for (double v : new double[]{Math.nextDown(-12.25),Math.nextUp(-0.25),0D})
            assertFalse(r.requirements().matches(new StatSnapshot(true,Map.of(A,v,B,0D))));
        assertFalse(r.requirements().matches(new StatSnapshot(true,Map.of(A,-1D,B,Double.MIN_VALUE))));
    }

    @Test void manyAttributesRemainReadOnlyAcrossParallelAndSync() {
        var input = new LinkedHashMap<ResourceLocation,StatRange>();
        var values = new LinkedHashMap<ResourceLocation,Double>();
        for (int i=0;i<64;i++) {
            var id = ResourceLocation.parse("lab:stat_"+i);
            input.put(id,new StatRange(i%2==0 ? -10.5D : null, i%2==0 ? null : -1.25D));
            values.put(id,-5D);
        }
        var r = new ApotheosisRequirement(new StatRequirements(input),List.of());
        input.clear();
        var s = new StatSnapshot(true,values);
        var before = s.save();
        for (int i=0;i<64;i++) assertTrue(r.requirements().matches(s));
        assertEquals(before,s.save());
        assertEquals(64,r.requirements().ranges().size());
        assertEquals(RequirementExecutionPolicy.PREFLIGHT_INPUT,r.type().handler().execution(r));
        for (int n : new int[]{1,4,64,4096}) {
            var plan = r.type().handler().plan(r,List.of(),new PlanningContext(n,3));
            assertNotNull(plan.failure());
            assertEquals("mmcr_extra:enchant_missing",plan.failure().reason().id().toString());
        }
        roundTrip(r);
    }

    @Test void rejectsMalformedOrAmbiguousPayloads() {
        for (String input : List.of(
                "\"stat\":\"arcana\",\"min\":1.25","\"stat\":\"arcana\",\"min\":10,\"max\":9",
                "\"stat\":\"arcana\",\"min\":-1","\"requirements\":{}",
                "\"min\":0,\"requirements\":{\"lab:one\":{\"max\":5}}",
                "\"stat\":\"eterna\",\"requirements\":{\"lab:one\":{\"min\":2}}",
                "\"requirements\":{\"lab:one\":{\"min\":2,\"exact\":2}}",
                "\"requirements\":{\"lab:one\":{\"min\":4,\"max\":2}}",
                "\"requirements\":{\"BAD KEY\":{\"min\":1}}",
                "\"requirements\":{\"lab:one\":{\"min\":1e999}}"))
            assertThrows(IllegalStateException.class,()->decode(input),input);
    }

    @Test void dynamicPatternQuotesCannotSlipAcrossTicksOrStartFences() {
        assertTrue(ApotheosisStats.reusable(50,50,true,false,false,false));
        assertFalse(ApotheosisStats.reusable(50,51,true,false,false,false));
        assertFalse(ApotheosisStats.reusable(50,50,true,true,false,false));
        for (boolean dynamic : List.of(true,false)) {
            assertFalse(ApotheosisStats.reusable(50,50,dynamic,true,true,false));
            assertTrue(ApotheosisStats.reusable(50,50,dynamic,true,true,true));
            assertFalse(ApotheosisStats.reusable(50,51,dynamic,true,true,true));
        }
        assertTrue(ApotheosisStats.reusable(50,69,false,false,false,false));
        assertFalse(ApotheosisStats.reusable(50,70,false,false,false,false));
    }

    @Test void unsupportedEvenWhenZeroAllowed() {
        var current = new StatSnapshot(true,Map.of(A,0D));
        var legacy = decode("\"stat\":\"eterna\"");
        var explicit = decode("\"requirements\":{\"lab:two\":{\"min\":-2,\"max\":5}}");
        assertFalse(legacy.requirements().matches(current));
        assertFalse(explicit.requirements().matches(current));
        assertTrue(explicit.requirements().matches(new StatSnapshot(true,Map.of(B,0D))));
        assertThrows(IllegalArgumentException.class,()->current.value(B));
    }
}

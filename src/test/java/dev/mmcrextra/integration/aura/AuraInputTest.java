package dev.mmcrextra.integration.aura;

import cn.howxu.mmcr.api.capability.*;
import cn.howxu.mmcr.api.capability.plan.*;
import cn.howxu.mmcr.api.recipe.requirement.MachineRequirement;
import cn.howxu.mmcr.api.recipe.requirement.RequirementExecutionPolicy;
import cn.howxu.mmcr.internal.capability.CapabilityFactories;
import cn.howxu.mmcr.internal.recipe.CompatSearchValues;
import cn.howxu.mmcr.internal.recipe.ConditionCapture;
import cn.howxu.mmcr.internal.recipe.RequirementPlanner;
import cn.howxu.mmcr.util.IOType;
import com.google.gson.JsonParser;
import com.leclowndu93150.thaumaturge.content.aura.AuraData;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static dev.mmcrextra.integration.aura.AuraRequirement.Pool.*;
import static org.junit.jupiter.api.Assertions.*;

/** Real MMCR planner, recipe codecs, reservation state and Thaumaturge AuraData.
 * The loaded-chunk lookup is a fixture: no game world or server process is started. */
class AuraInputTest {
    @BeforeAll static void init() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        AuraRequirement.register();
    }

    static final class Terminal implements AuraTap, MachineCapability {
        final AuraRequirement.Pool pool;
        AuraData chunk;
        int payments;
        boolean reject;
        String tag;
        final Thread owner = Thread.currentThread();
        Terminal(AuraRequirement.Pool pool, AuraData chunk) { this.pool = pool; this.chunk = chunk; }
        @Override public AuraRequirement.Pool pool() { return pool; }
        @Override public AuraData chunk() { assertSame(owner, Thread.currentThread()); return chunk; }
        @Override public float available() {
            if (chunk() == null) return 0;
            return pool == VIS ? chunk.getVis() : chunk.getFlux();
        }
        @Override public boolean take(int n) {
            if (reject || n > points()) return false;
            payments++;
            set(available() - n);
            return true;
        }
        private void set(float n) { if (pool == VIS) chunk.setVis(n); else chunk.setFlux(n); }
        @Override public void refund(int n) { set(available() + n); }
        @Override public CapabilityType type() { return new CapabilityType(pool.id); }
        @Override public CapabilityDirections directions() { return CapabilityDirections.of(IOType.INPUT); }
        @Override public CapabilityView view() {
            if (tag == null) return CapabilityFactories.view(type(), directions());
            return new CapabilityView() {
                public CapabilityType type() { return Terminal.this.type(); }
                public CapabilityDirections directions() { return Terminal.this.directions(); }
                public List<String> tags() { return List.of(tag); }
            };
        }
        @Override public CapabilityOperation prepare(CapabilityRequest r) {
            throw new AssertionError("Aura must not issue inventory transfers");
        }
    }

    private AuraData a, b;
    private Terminal v, v2, f, far;
    private final RequirementPlanner planner = new RequirementPlanner();

    @BeforeEach void setup() {
        a = new AuraData((short) 200, 100.75f, 25.5f);
        b = new AuraData((short) 200, 35.25f, 3.5f);
        v = new Terminal(VIS, a);
        v2 = new Terminal(VIS, a);
        f = new Terminal(FLUX, a);
        far = new Terminal(VIS, b);
    }
    private static AuraRequirement vis(int n) { return new AuraRequirement(VIS, n, List.of()); }
    private static AuraRequirement flux(int n) { return new AuraRequirement(FLUX, n, List.of()); }
    private PlanningResult plan(long parallel, List<MachineCapability> ports, MachineRequirement... reqs) {
        return planner.plan(List.of(reqs), ports, new PlanningContext(parallel, 0));
    }
    private static boolean start(PlanningResult r) {
        return r.successful() && r.plan().commitInputsRuntime(Set.of(), () -> {}, () -> true);
    }

    @Test void inputOnlyCodecRejectsInvalidAmountsAndDirections() {
        var codec = MachineRequirement.CODEC;
        for (var resource : List.of(VIS, FLUX)) {
            var id = resource.id.toString();
            var n = codec.parse(JsonOps.INSTANCE, JsonParser.parseString(
                    "{\"type\":\"" + id + "\",\"io\":\"input\",\"amount\":37,\"tags\":[\"north\"]}")).getOrThrow();
            assertEquals(new AuraRequirement(resource,37,List.of("north")), n);
            assertEquals(RequirementExecutionPolicy.START_MATERIAL, n.execution());
            assertEquals(37,n.batchAmount(200));
            assertFalse(n.displaysIngredientSlot());
            assertEquals(n,codec.parse(JsonOps.INSTANCE,codec.encodeStart(JsonOps.INSTANCE,n).getOrThrow()).getOrThrow());
            for (String bad : List.of("0","-1","1.5","2147483648","4294967297","null","false","\"2\"","3,\"io\":\"output\"")) {
                assertTrue(codec.parse(JsonOps.INSTANCE,JsonParser.parseString(
                        "{\"type\":\"" + id + "\",\"amount\":" + bad + "}")).isError(),bad);
            }
            assertTrue(codec.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"type\":\"" + id + "\"}")).isError());
        }
    }

    @Test void nativeDatapackAndNetworkRoundTrip() {
        var serializer = cn.howxu.mmcr.api.recipe.MachineRecipeSerializer.INSTANCE;
        var json = JsonParser.parseString("""
                {"type":"mmcr:machine_recipe","recipe_pool":"mmcr_extra:port_test","tick_time":200,
                 "requirements":[{"type":"mmcr_extra:vis","amount":100},
                                 {"type":"mmcr_extra:flux","amount":25}]}
                """);
        var recipe = serializer.codec().codec().parse(JsonOps.INSTANCE, json).getOrThrow();
        var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),
                net.minecraft.core.RegistryAccess.EMPTY,net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
        try {
            serializer.streamCodec().encode(buf, recipe);
            var read = serializer.streamCodec().decode(buf);
            assertEquals(200,read.tickTime());
            assertEquals(List.of(vis(100), flux(25)),read.requirements());
            assertEquals(0,buf.readableBytes());
            assertTrue(start(planner.plan(read.requirements(), List.of(v,f), new PlanningContext(1,0))));
            assertEquals(.75f,a.getVis());
            assertEquals(.5f,a.getFlux());
        } finally { buf.release(); }
    }

    @Test void probesDoNotChargeAndStartIsIdempotent() {
        for (int i=0;i<10;i++) assertTrue(plan(1,List.of(v,f),vis(40),flux(10)).successful());
        assertEquals(100.75f,a.getVis());
        assertEquals(25.5f,a.getFlux());
        assertEquals(0,v.payments + f.payments);
        var found = plan(1,List.of(v,f),vis(40),flux(10));
        assertTrue(start(found));
        assertTrue(start(found));
        assertTrue(found.plan().commitOutputs());
        assertEquals(60.75f,a.getVis());
        assertEquals(15.5f,a.getFlux());
        assertEquals(1,v.payments);
        assertEquals(1,f.payments);
    }

    @Test void independentInputsRequireTheCorrectPortAndPool() {
        assertFalse(plan(1,List.of(),vis(1)).successful());
        assertFalse(plan(1,List.of(f),vis(1)).successful());
        assertFalse(plan(1,List.of(v),flux(1)).successful());
        assertFalse(plan(1,List.of(v,f),flux(26),vis(50)).successful());
        assertEquals(100.75f,a.getVis());
        assertTrue(start(plan(1,List.of(f),flux(25))));
        assertEquals(100.75f,a.getVis());
        assertEquals(0.5f,a.getFlux());
        assertTrue(start(plan(1,List.of(f,v),vis(100))));
        assertEquals(.75f,a.getVis());
        assertEquals(.5f,a.getFlux());
    }

    @Test void sameChunkAndRepeatedRequirementsShareReservations() {
        assertFalse(plan(1,List.of(v,v2),vis(101)).successful());
        assertFalse(plan(1,List.of(v,v2),vis(60),vis(41)).successful());
        assertTrue(start(plan(1,List.of(v,v2),vis(60),vis(40))));
        assertEquals(.75f, a.getVis());
        assertEquals(25.5f,a.getFlux());
    }

    @Test void parallelismIsLimitedByScarcerPoolAndPaymentsScale() {
        var result = plan(64, List.of(v,v2,f),vis(20),flux(8));
        assertTrue(result.successful());
        assertEquals(3,result.plan().parallelism());
        assertTrue(start(result));
        assertEquals(40.75f,a.getVis());
        assertEquals(1.5f,a.getFlux());
    }

    @Test void multipleDistinctHatchChunksCanContribute() {
        assertFalse(plan(1,List.of(v,v2,far),vis(136)).successful());
        assertTrue(start(plan(1,List.of(v,v2,far),vis(125))));
        assertEquals(.75f,a.getVis());
        assertEquals(10.25f,b.getVis());
        assertEquals(25.5f,a.getFlux());
        assertEquals(3.5f,b.getFlux());
    }

    @Test void missingFluxAfterQuoteLeavesVisUntouched() {
        var found = plan(1,List.of(v,f),vis(100),flux(25));
        assertTrue(found.successful());
        a.setFlux(24.999f);
        assertFalse(start(found));
        assertEquals(0,v.payments + f.payments);
        assertEquals(100.75f,a.getVis());
        assertEquals(24.999f,a.getFlux());
    }

    @Test void unloadOrReplacementBetweenQuoteAndStartCancels() {
        var found = plan(1,List.of(v),vis(40));
        v.chunk = null;
        assertFalse(start(found));
        assertFalse(plan(1,List.of(v),vis(1)).successful());
        v.chunk = b;
        var found2 = plan(1,List.of(v),vis(25));
        v.chunk = a;
        assertFalse(start(found2));
        assertEquals(100.75f,a.getVis());
        assertEquals(35.25f,b.getVis());
    }

    @Test void failedSecondChunkRestoresFirst() {
        var found = plan(1,List.of(v,far),vis(120));
        assertTrue(found.successful());
        far.reject = true;
        assertFalse(start(found));
        assertEquals(100.75f,a.getVis());
        assertEquals(35.25f,b.getVis());
    }

    @Test void competingMachinesCannotOverdraftEvenAfterBothGetAQuote() {
        var x = plan(1,List.of(v),vis(75));
        var y = plan(1,List.of(v2),vis(75));
        assertTrue(x.successful() && y.successful());
        assertTrue(start(x));
        assertFalse(start(y));
        assertEquals(25.75f,a.getVis());
    }

    @Test void explicitTagsSteerToTheCorrectChunk() {
        v.tag = "near";
        far.tag = "far";
        assertFalse(plan(1,List.of(v,far),new AuraRequirement(VIS,40,List.of("far"))).successful());
        assertTrue(start(plan(1,List.of(v,far),new AuraRequirement(VIS,20,List.of("far")))));
        assertEquals(100.75f,a.getVis());
        assertEquals(15.25f,b.getVis());
    }

    @Test void asyncSearchSeesOnlyIntegerSnapshotsAndDeduplicatesAttachments() throws Exception {
        var ctor = ConditionCapture.Ports.class.getDeclaredConstructor(List.class,Map.class);
        ctor.setAccessible(true);
        var ports = ctor.newInstance(List.of(v, v2, f, far), Map.of());
        var r = vis(50).captureRule(0,false,List.of(0,1),ports);
        var r2 = flux(25).captureRule(1,false,List.of(2),ports);
        var r3 = vis(35).captureRule(2,false,List.of(1,3),ports);
        var r4 = vis(1).captureRule(3,false,List.of(3),ports);
        a.setVis(0);
        CompletableFuture.runAsync(() -> {
            var budget = new CompatSearchValues.Budget();
            assertNull(r.condition().reserve(r,2,0,0,budget));
            assertNull(r2.condition().reserve(r2,1,0,0,budget));
            assertNull(r3.condition().reserve(r3,1,0,0,budget));
            assertNotNull(r4.condition().reserve(r4,1,0,0,budget));
            assertNotNull(r.condition().reserve(r,3,0,0,new CompatSearchValues.Budget()));
            assertNotNull(r.condition().reserve(r,Long.MAX_VALUE,0,0,new CompatSearchValues.Budget()));
        }).join();
        assertEquals(0,v.payments + f.payments + far.payments);
        assertFalse(plan(1,List.of(v,v2),vis(1)).successful());
    }

    @Test void inputWakeupOnlyRecognisesTheSameFamily() {
        var need = vis(1);
        var wake = need.type().handler().resourceWakeups(need).getFirst();
        assertTrue(wake.matcher().test(VIS.id));
        assertTrue(wake.matcher().test(new CapabilityType(VIS.id)));
        assertFalse(wake.matcher().test(FLUX.id));
    }
}

package dev.mmcrextra.api.enchant;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.io.StringReader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IndustrialEnchantingTest {
    private static final ResourceLocation STAT = ResourceLocation.parse("test:flux");
    private static final ResourceLocation SECOND = ResourceLocation.parse("test:phase");
    private static final ResourceLocation RECIPE = ResourceLocation.parse("test:low");

    @BeforeAll static void init() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(),List.of(),List.of(),List.of(),Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static JsonObject read(String doc) {
        try { return EnchantJson.read(new StringReader(doc)); }
        catch (java.io.IOException e) { throw new IllegalArgumentException(e); }
    }
    private static EnchantData compile(JsonObject tree,long v) {
        return new EnchantJson(tag -> List.of(Blocks.COPPER_BLOCK,Blocks.IRON_BLOCK)).compile(v,tree);
    }
    private static JsonObject fixture() {
        return read("""
            {"attributes":{
              "test:flux":{"min":-10,"max":40,"default":2.75,"unit":"%","precision":1,"order":0,"color":"#aabbcc"},
              "test:phase":{"min":-40,"max":50}},
             "providers":{
              "test:tag":{"tag":"test:metal","stats":{"test:flux":10,"test:phase":0}},
              "test:list":{"blocks":["minecraft:iron_block","minecraft:gold_block"],"stats":{"test:flux":-5}},
              "test:state":{"block":"minecraft:oak_log","state":{"axis":"x"},"stats":{"test:flux":1.125}}},
             "consumers":{
              "test:default":{"block":"minecraft:barrel","mode":"NONE"},
              "test:open":{"block_entity_type":"minecraft:barrel","state":{"open":true},"priority":10,
                "mode":"WHITELIST","attributes":["test:flux"],
                "rules":{"test:flux":{"min":-2,"max":30,"multiplier":2,"allow_dynamic":false,
                "sources":{"blocks":["minecraft:gold_block"],"tag":"test:metal"}}}}},
             "infusions":{"test:low":{"requirements":{
               "apothic_enchanting:eterna":{"min":20,"max":40},
               "apothic_enchanting:arcana":{"min":5},
               "apothic_enchanting:quanta":{"exact":5}}}}}
            """);
    }

    private static JsonObject customBounds() {
        return read("""
                {"test:flux":{"min":-5.5,"max":-1},"test:phase":{"exact":0}}
                """);
    }

    private static StatRequirements customRequirements() {
        return StatRequirements.CODEC.parse(JsonOps.INSTANCE, customBounds()).getOrThrow();
    }

    private static void assertRejectedInfusion(JsonObject tree) {
        // The server expands provider and receiver tags before validating the infusion section.
        // A stale catalogue replayed on the client must fail at the same rule.
        var serverError = assertThrows(IllegalArgumentException.class, () -> compile(tree, 1));
        assertTrue(serverError.getMessage().contains("mmcr_extra/infusions"), serverError::getMessage);
        assertTrue(serverError.getMessage().contains(RECIPE.toString()), serverError::getMessage);
        var payload = EnchantReload.Definitions.encode(1, tree);
        var clientError = assertThrows(IllegalArgumentException.class, payload::decode);
        assertEquals(serverError.getMessage(), clientError.getMessage());
    }

    @Test void retiredSpecialFieldIsAlwaysRejectedEvenForNativeRequirements() {
        var tree = fixture();
        var rule = tree.getAsJsonObject("infusions").getAsJsonObject(RECIPE.toString());
        rule.addProperty("special", false);
        assertRejectedInfusion(tree);
        rule.addProperty("special", "true");
        assertRejectedInfusion(tree);
        rule.addProperty("special", true);
        assertRejectedInfusion(tree);
        rule.add("requirements", customBounds());
        assertRejectedInfusion(tree);
    }

    @Test void customAndUnknownRequirementsCannotBeDroppedOrRerouted() {
        var tree = fixture();
        var rule = tree.getAsJsonObject("infusions").getAsJsonObject(RECIPE.toString());
        var nativeBounds = rule.getAsJsonObject("requirements");
        tree.getAsJsonObject("attributes").add("test:eterna", read("{}"));
        tree.getAsJsonObject("attributes").add("apothic_enchanting:flux", read("{}"));
        for (String id : List.of("test:flux", "test:eterna", "apothic_enchanting:flux", "pack:missing")) {
            var bounds = new JsonObject();
            bounds.add(id, read("{\"min\":-1,\"max\":0}"));
            rule.remove("recipe");
            rule.add("requirements", bounds);
            assertRejectedInfusion(tree);
            var mixed = nativeBounds.deepCopy();
            mixed.add(id, bounds.get(id));
            rule.addProperty("recipe", "create_enchantment_industry:alternate");
            rule.add("requirements", mixed);
            assertRejectedInfusion(tree);
        }
    }

    @Test void ordinaryInfusionAcceptsOnlyNativeThresholdsEvenWithManyProviders() {
        var gate = compile(fixture(),1).infusion(RECIPE);
        assertEquals(IndustrialEnchanting.NATIVE.keySet(),gate.ranges().keySet());
        for (double value : new double[]{20d, 40d})
            assertTrue(gate.matches(new StatSnapshot(true, Map.of(IndustrialEnchanting.ETERNA,value,
                    IndustrialEnchanting.QUANTA,5d,IndustrialEnchanting.ARCANA,5d))));
        for (double value : new double[]{Math.nextDown(20d), Math.nextUp(40d)})
            assertFalse(gate.matches(new StatSnapshot(true, Map.of(IndustrialEnchanting.ETERNA,value,
                    IndustrialEnchanting.QUANTA,5d,IndustrialEnchanting.ARCANA,5d,STAT,100d))));
        assertFalse(gate.matches(new StatSnapshot(true,Map.of(IndustrialEnchanting.ETERNA,20d,
                IndustrialEnchanting.QUANTA,Math.nextUp(5d),IndustrialEnchanting.ARCANA,5d))));
        assertFalse(gate.matches(new StatSnapshot(true,Map.of(IndustrialEnchanting.ETERNA,20d,
                IndustrialEnchanting.QUANTA,5d,IndustrialEnchanting.ARCANA,Math.nextDown(5d)))));
        assertFalse(gate.matches(new StatSnapshot(true,Map.of(IndustrialEnchanting.ETERNA,20d,
                IndustrialEnchanting.QUANTA,5d,STAT,5d))));
    }

    @Test void handlesNativeOnlyAndMoreThanTenAttributes() {
        var data = compile(read("{}"),1);
        assertEquals(3,data.definitions().size());
        assertFalse(data.active());
        assertTrue(data.infusion(RECIPE).matches(StatSnapshot.EMPTY));
        var tree = fixture();
        for (int i=0;i<64;i++) tree.getAsJsonObject("attributes").add("pack:a"+i,read("{}"));
        data = compile(tree,2);
        assertEquals(66,data.custom().size());
        assertEquals(2.75,data.definition(STAT).defaultValue());
        assertEquals(0xaabbcc,data.definition(STAT).color());
        assertEquals("2.8%",EnchantText.value(data,STAT,2.75).getString());
        assertEquals("-9.25%",EnchantText.bound(data,STAT,-9.25).getString());
        assertEquals("5.0%",EnchantText.bound(data,STAT,5).getString());
        assertEquals("-10.25~15.5%", EnchantText.compactBounds(data, STAT, new StatRange(-10.25, 15.5)));
        assertEquals("=-5.0%", EnchantText.compactBounds(data, STAT, new StatRange(-5d, -5d)));
        assertEquals("≥0.0%", EnchantText.compactBounds(data, STAT, new StatRange(0d, null)));
        assertEquals("≤-2.5%", EnchantText.compactBounds(data, STAT, new StatRange(null, -2.5)));
        assertFalse(data.infusion(RECIPE).matches(StatSnapshot.EMPTY));
    }

    @Test void tagsStatesAndOverlappingSourcesAreDeterministic() {
        var d = compile(fixture(),1);
        assertEquals(2,d.providers(Blocks.IRON_BLOCK).size());
        assertEquals(1,d.providers(Blocks.COPPER_BLOCK).size());
        assertTrue(d.providers(Blocks.DIRT).isEmpty());
        var selector=d.providers(Blocks.OAK_LOG).getFirst().selector();
        var oak=Blocks.OAK_LOG.defaultBlockState();
        assertFalse(selector.matches(oak,null));
        assertTrue(selector.matches(oak.setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS,
                net.minecraft.core.Direction.Axis.X),null));
        var barrel=Blocks.BARREL.defaultBlockState();
        assertTrue(d.mayHaveReceiver(barrel, null));
        assertFalse(d.mayHaveReceiver(Blocks.CRAFTING_TABLE.defaultBlockState(), null));
        var closed=d.policy(barrel,BlockEntityType.BARREL,false);
        assertFalse(closed.allows(STAT));
        var open=barrel.setValue(net.minecraft.world.level.block.BarrelBlock.OPEN,true);
        var policy=d.policy(open,BlockEntityType.BARREL,false);
        assertTrue(policy.allows(STAT));
        assertFalse(policy.allows(SECOND));
        assertFalse(policy.rule(STAT).allowDynamic());
        assertEquals(30,policy.rule(STAT).clamp(d.definition(STAT),90));
        assertEquals(-2,policy.rule(STAT).clamp(d.definition(STAT),-9));
        assertTrue(policy.rule(STAT).sources().matches(Blocks.GOLD_BLOCK.defaultBlockState(),null));
        assertTrue(policy.rule(STAT).sources().matches(Blocks.IRON_BLOCK.defaultBlockState(),null));
        assertFalse(policy.rule(STAT).sources().matches(Blocks.STONE.defaultBlockState(),null));
    }

    @Test void signedAndExactRangesRejectMissingAndNonFiniteReadings() {
        var condition=customRequirements();
        for (double x:new double[]{-5.5,-3.6,-1}) {
            var snap=new StatSnapshot(true,Map.of(STAT,x,SECOND,0d));
            assertTrue(condition.matches(snap));
            assertNull(condition.failure(snap));
            assertEquals(snap,StatSnapshot.load(snap.save()));
        }
        for (double x:new double[]{Math.nextDown(-5.5),Math.nextUp(-1d),0})
            assertFalse(condition.matches(new StatSnapshot(true,Map.of(STAT,x,SECOND,0d))));
        assertFalse(condition.matches(new StatSnapshot(true,Map.of(STAT,-2d))));
        assertFalse(condition.matches(new StatSnapshot(true,Map.of(STAT,-2d,SECOND,Math.nextUp(0d)))));
        assertFalse(new StatRequirements(Map.of(STAT,new StatRange(-1d,1d)))
                .matches(new StatSnapshot(true,Map.of())));
        assertThrows(IllegalArgumentException.class,()->new StatSnapshot(true,Map.of(STAT,Double.NaN)));
        assertThrows(IllegalArgumentException.class,()->new StatRange(Double.NEGATIVE_INFINITY,null));
        var encoded=StatRequirements.CODEC.encodeStart(JsonOps.INSTANCE,condition).getOrThrow();
        assertEquals(condition,StatRequirements.CODEC.parse(JsonOps.INSTANCE,encoded).getOrThrow());
    }

    @Test void fourModesAreLocalAndNativeIdsAreNotExempt() {
        var ids=Set.of(STAT,IndustrialEnchanting.ETERNA);
        var whitelist=ReceiverPolicy.ALL.withFilter(ReceiverPolicy.Mode.WHITELIST,ids);
        var blacklist=ReceiverPolicy.ALL.withFilter(ReceiverPolicy.Mode.BLACKLIST,ids);
        for (var key : List.of(STAT,SECOND,IndustrialEnchanting.ETERNA,IndustrialEnchanting.ARCANA)) {
            assertTrue(ReceiverPolicy.ALL.allows(key));
            assertFalse(ReceiverPolicy.NONE.allows(key));
            assertEquals(ids.contains(key),whitelist.allows(key));
            assertNotEquals(whitelist.allows(key),blacklist.allows(key));
        }
    }

    @Test void actualPayloadCodecDoesNotDependOnPreviousTagsOrClientWorld() {
        var json=fixture();
        var server=compile(json,72);
        assertFalse(json.getAsJsonObject("providers").getAsJsonObject("test:tag").has("tag"));
        var payload=EnchantReload.Definitions.encode(72,json);
        RegistryFriendlyByteBuf buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),RegistryAccess.EMPTY);
        try {
            EnchantReload.Definitions.CODEC.encode(buf,payload);
            var client=EnchantReload.Definitions.CODEC.decode(buf).decode();
            assertEquals(0,buf.readableBytes());
            assertEquals(72,client.version());
            assertEquals(server.definitions(),client.definitions());
            assertEquals(server.infusions(),client.infusions());
            assertEquals(server.providers(Blocks.IRON_BLOCK),client.providers(Blocks.IRON_BLOCK));
        } finally {buf.release();}
    }

    @Test void reloadReplacesRatherThanMergingAndDoesNotLeakWorldState() {
        var old=compile(fixture(),2);
        var newer=compile(read("{}"),3);
        assertNull(newer.definition(STAT));
        assertTrue(newer.infusion(RECIPE).isEmpty());
        assertFalse(old.infusion(RECIPE).isEmpty());
        assertThrows(UnsupportedOperationException.class,()->old.definitions().clear());
        assertThrows(UnsupportedOperationException.class,()->old.infusions().clear());
        assertThrows(UnsupportedOperationException.class,()->old.infusion(RECIPE).ranges().clear());
        var custom=customRequirements();
        var mutable=new HashMap<>(Map.of(STAT,-4d,SECOND,0d,IndustrialEnchanting.ETERNA,20d,
                IndustrialEnchanting.QUANTA,5d,IndustrialEnchanting.ARCANA,5d));
        var snapshot=new StatSnapshot(true,mutable);
        mutable.clear();
        assertTrue(CompletableFuture.supplyAsync(()->custom.matches(snapshot)).join());
        assertTrue(CompletableFuture.supplyAsync(()->old.infusion(RECIPE).matches(snapshot)).join());
        assertEquals(StatSnapshot.EMPTY, StatSnapshot.load(StatSnapshot.EMPTY.save()));
    }

    @Test void invalidInputsCannotBroadenARecipe() {
        for (var bad:List.of("{\"max\":0,\"min\":1}", "{}", "{\"min\":1,\"exact\":2}", "{\"min\":\"NaN\"}"))
            assertTrue(StatRange.CODEC.parse(JsonOps.INSTANCE,read(bad)).error().isPresent(),bad);
        for (var bad:List.of("{\"test:flux\":{\"min\":1,\"max\":-1}}", "{\"missing\":{\"min\":1}}"))
            assertTrue(StatRequirements.CODEC.parse(JsonOps.INSTANCE,read(bad)).error().isPresent(),bad);
        for (var bad:List.of("{\"Bad:Key\":{}}","{\"a:\":{}}", "{\"test:x\":{\"min\":4,\"max\":-3}}",
                "{\"test:x\":{\"default\":300}}","{\"test:x\":{\"color\":\"white\"}}",
                "{\"test:x\":{\"max\":1e999}}","{\"test:x\":{\"max\":NaN}}","{\"test:x\":{\"min\":1,\"min\":2}}",
                "{\"apothic_enchanting:arcana\":{}}", "{\"test:x\":{\"precision\":1.3}}"))
            assertThrows(IllegalArgumentException.class,()->compile(read("{\"attributes\":"+bad+"}"),5),bad);
        var dupe=fixture();
        dupe.getAsJsonObject("infusions").add("test:also",read("""
                {"recipe":"test:low","requirements":{"apothic_enchanting:eterna":{"exact":0}}}
                """));
        var error=assertThrows(IllegalArgumentException.class,()->compile(dupe,1));
        assertTrue(error.getMessage().contains("Multiple industrial requirements files target test:low"),
                error::getMessage);
    }

    @Test void unknownIdsAreNotDefaultsOrZeros() {
        var unknown=StatRequirements.CODEC.parse(JsonOps.INSTANCE, read("""
                {"pack:missing":{"min":-1,"max":0}}
                """)).getOrThrow();
        assertFalse(unknown.matches(new StatSnapshot(true,Map.of(STAT,0d))));
        assertFalse(unknown.matches(StatSnapshot.EMPTY));
    }
}

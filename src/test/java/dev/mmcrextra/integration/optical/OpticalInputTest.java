package dev.mmcrextra.integration.optical;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OpticalInputTest {
    private final BeamReading visible = new BeamReading("VISIBLE",16,"VERTICAL",0x4455aa,"south",List.of());
    private final BeamReading tagged = new BeamReading("GAMMA",32,"HORIZONTAL",0xaa5544,"north",List.of("test:first","test:second"));
    @Test void filter() {
        assertTrue(visible.matches("visible",16,"vertical",0x4455aa,"south",List.of()));
        assertFalse(visible.matches("any",0,"any",-1,"any",List.of("test:first")));
        assertTrue(tagged.matches("gamma",32,"horizontal",0xaa5544,"north",List.of("test:second","test:first")));
        assertFalse(tagged.matches("visible",0,"any",-1,"any",List.of()));
        assertFalse(tagged.matches("any",33,"any",-1,"any",List.of()));
        assertFalse(tagged.matches("any",0,"vertical",-1,"any",List.of()));
        assertFalse(tagged.matches("any",0,"any",0x4455aa,"any",List.of()));
        assertFalse(tagged.matches("any",0,"any",-1,"south",List.of()));
        for(float n : new float[]{0,-1,Float.NaN,Float.POSITIVE_INFINITY}) {
            assertFalse(new BeamReading("visible",n,"horizontal",0,"east",List.of())
                    .matches("any",0,"any",-1,"any",List.of()));
        }
    }
    @Test void onePhysicalRayAndNoStaleLight() {
        var c = new BeamContacts();
        assertTrue(c.touch(2,tagged,10)); assertTrue(c.touch(3,visible,10));
        assertFalse(c.any(10, r -> r.matches("visible",16,"any",-1,"any",List.of("test:first"))));
        assertFalse(c.any(10, r -> r.matches("any",48,"any",-1,"any",List.of())));
        assertTrue(c.any(11, r -> r.equals(tagged)));
        assertFalse(c.touch(3,visible,11));
        assertTrue(c.lost(2,11)); assertFalse(c.any(11,r -> r.equals(tagged)));
        assertFalse(c.expire(12)); assertTrue(c.expire(13)); assertFalse(c.expire(14));
        assertEquals("",c.encode(14)); c.touch(4,tagged,15); c.clear(); assertEquals("",c.encode(15));
    }
    @Test void constantAndChanged() {
        var c = new BeamContacts();
        c.touch(0,visible,1);
        for(int i=2;i<400;i++){ assertFalse(c.expire(i)); assertFalse(c.touch(0,visible,i)); }
        assertTrue(c.touch(0,tagged,400));
        assertFalse(c.lost(0,400)); assertTrue(c.any(400,r -> r.equals(tagged)));
        assertFalse(c.any(402,r -> true));
    }
    @Test void recipeCodecUsesActualMmcrRequirementWithoutCore() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(),List.of(),List.of(),List.of(),Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var json = com.google.gson.JsonParser.parseString("""
                {"type":"mmcr_extra:optical_beam","min_intensity":16,"beam_type":"gamma",
                 "polarization":"horizontal","color":"#AA5544","from":"north","tags":["a"],
                 "attributes":["test:first","test:second"]}
                """).getAsJsonObject();
        var ops = com.mojang.serialization.JsonOps.INSTANCE;
        var codec = OpticalRequirement.CODEC.codec();
        var loaded=codec.parse(ops,json).getOrThrow();
        assertTrue(loaded.matches(tagged));
        OpticalRequirement.register();
        var dispatched=cn.howxu.mmcr.api.recipe.requirement.MachineRequirement.CODEC;
        assertEquals(loaded,dispatched.parse(ops,json).getOrThrow());
        assertEquals(loaded,dispatched.parse(ops,dispatched.encodeStart(ops,loaded).getOrThrow()).getOrThrow());
        assertFalse(loaded.matches(visible));
        assertEquals(java.util.List.of("a"), loaded.tags());
        assertEquals(loaded,codec.parse(ops,codec.encodeStart(ops,loaded).getOrThrow()).getOrThrow());
        for(String key:List.of("beam_type","polarization","from","color","attributes","min_intensity")) {
            var bad=json.deepCopy();bad.addProperty(key, "INVALID");
            assertTrue(codec.parse(ops,bad).isError(),key);
        }
        var empty=com.google.gson.JsonParser.parseString("{\"type\":\"mmcr_extra:optical_beam\"}");
        var any = codec.parse(ops,empty).getOrThrow();
        assertTrue(any.matches(visible));
        assertTrue(any.matches(tagged));
        assertFalse(any.execution().recordsStartPayment());
    }
}

package dev.mmcrextra.api.enchant;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

/** One strict loader for server data and the client copy. Runs only at reload/login. */
final class EnchantJson {
    private static final Logger LOG = LogUtils.getLogger();
    static final List<String> FOLDERS = List.of("attributes", "providers", "consumers", "infusions");
    private static final Set<String> TARGET = Set.of("block","blocks","tag","tags","block_entity_type","block_entity_types","state");

    private final Map<ResourceLocation,StatDefinition> definitions = new LinkedHashMap<>(IndustrialEnchanting.NATIVE);
    private final List<EnchantData.Provider> providers = new ArrayList<>();
    private final List<EnchantData.Receiver> receivers = new ArrayList<>();
    private final Map<ResourceLocation,StatRequirements> infusions = new LinkedHashMap<>();
    private final Function<ResourceLocation, Collection<Block>> tags;

    EnchantJson(Function<ResourceLocation, Collection<Block>> tags) { this.tags = tags; }

    EnchantData compile(long version, JsonObject root) {
        each(root, "attributes", this::attribute);
        each(root, "providers", this::provider);
        each(root, "consumers", this::consumer);
        each(root, "infusions", this::infusion);
        return new EnchantData(version, definitions, providers, receivers, infusions);
    }

    private static void each(JsonObject root, String folder, BiConsumer<ResourceLocation,JsonObject> action) {
        if (!root.has(folder)) return;
        var files = root.getAsJsonObject(folder);
        for (String file : files.keySet().stream().sorted().toList()) {
            try {
                action.accept(id(file), files.getAsJsonObject(file));
            } catch (RuntimeException err) {
                throw new IllegalArgumentException("Invalid mmcr_extra/" + folder + " file " + file
                        + ": " + err.getMessage(), err);
            }
        }
    }

    private void attribute(ResourceLocation key, JsonObject j) {
        fields(j, Set.of(), "min","max","default","color","translation_key","unit","precision","order");
        String rgb = text(j, "color", "#FFFFFF");
        if (!rgb.matches("#[0-9a-fA-F]{6}")) throw new IllegalArgumentException("Expected #RRGGBB");
        var def = new StatDefinition(number(j,"min",-100),number(j,"max",100),number(j,"default",0),
                Integer.parseInt(rgb.substring(1),16),
                text(j,"translation_key","attribute." + key.toLanguageKey()),
                text(j,"unit",""),integer(j,"precision",1),integer(j,"order",0));
        if (definitions.putIfAbsent(key,def) != null)
            throw new IllegalArgumentException("Duplicate or reserved attribute " + key);
    }

    private void provider(ResourceLocation key, JsonObject j) {
        fields(j,TARGET,"stats");
        var selector = selector(j, true);
        var values = new LinkedHashMap<ResourceLocation,Double>();
        var stats = object(j,"stats");
        for (String name : stats.keySet()) {
            var attribute = known(name);
            if (IndustrialEnchanting.isNative(attribute))
                throw new IllegalArgumentException("Native contributions belong in apothic_enchanting:enchanting_stats");
            values.put(attribute, number(stats,name,0));
        }
        if (values.isEmpty()) throw new IllegalArgumentException("Empty provider stats");
        providers.add(new EnchantData.Provider(selector, Map.copyOf(values)));
    }

    private void consumer(ResourceLocation key, JsonObject j) {
        fields(j,TARGET,"mode","attributes","sources","rules","priority");
        var target = selector(j,true);
        var mode = ReceiverPolicy.Mode.valueOf(text(j, "mode","ALL"));
        var ids = new LinkedHashSet<ResourceLocation>();
        for (String s : list(j,"attributes")) {
            if (!ids.add(known(s))) throw new IllegalArgumentException("Duplicate receiver attribute " + s);
        }
        if (!ids.isEmpty() && (mode == ReceiverPolicy.Mode.NONE || mode == ReceiverPolicy.Mode.ALL))
            throw new IllegalArgumentException("attributes require mode WHITELIST or BLACKLIST");
        var rules = new LinkedHashMap<ResourceLocation, ReceiverPolicy.Rule>();
        if (j.has("rules")) {
            var entries = object(j,"rules");
            for (String name : entries.keySet()) {
                var attribute = known(name);
                var r = object(entries,name);
                fields(r,Set.of(),"multiplier","min","max","allow_negative","allow_dynamic","sources");
                var rule = new ReceiverPolicy.Rule(number(r,"multiplier",1),
                        r.has("min") ? number(r,"min",0) : null, r.has("max") ? number(r,"max",0) : null,
                        bool(r,"allow_negative",true),bool(r,"allow_dynamic",true),sources(r));
                rule.verify(definitions.get(attribute));
                rules.put(attribute,rule);
            }
        }
        receivers.add(new EnchantData.Receiver(target, new ReceiverPolicy(mode,ids,sources(j),rules),
                integer(j,"priority",0),key));
    }

    private BlockSelector sources(JsonObject owner) {
        if (!owner.has("sources")) return BlockSelector.ANY;
        var j = object(owner,"sources");
        fields(j,TARGET);
        return selector(j,true);
    }

    private void infusion(ResourceLocation key, JsonObject j) {
        fields(j,Set.of(),"recipe","requirements");
        var recipe = id(text(j,"recipe",key.toString()));
        var conditions = object(j,"requirements");
        for (var e : conditions.entrySet()) {
            // Both kinds of recipe run on the same CEI infuser. Reject an invalid binding
            // during reload rather than silently removing a condition from a paid recipe.
            if (!IndustrialEnchanting.isNative(id(e.getKey())))
                throw new IllegalArgumentException("Create infusion " + recipe + " cannot require " + e.getKey()
                        + ". Only Eterna, Quanta and Arcana are supported.");
            var bounds = e.getValue().getAsJsonObject();
            fields(bounds,Set.of(),"min","max","exact");
            for (String k : bounds.keySet()) number(bounds,k,0);
        }
        var parsed = StatRequirements.CODEC.parse(JsonOps.INSTANCE,conditions).getOrThrow();
        if (parsed.isEmpty()) throw new IllegalArgumentException("Empty industrial requirements");
        if (infusions.putIfAbsent(recipe,parsed) != null)
            throw new IllegalArgumentException("Multiple industrial requirements files target " + recipe);
    }

    /** Normalize tags to explicit block keys for clients, which can receive this packet before vanilla tags. */
    private BlockSelector selector(JsonObject j, boolean requireTarget) {
        var blocks = new LinkedHashSet<Block>();
        var types = new LinkedHashSet<BlockEntityType<?>>();
        boolean restrict = j.has("block") || j.has("blocks") || j.has("tag") || j.has("tags");
        for (String name : oneOrMany(j,"block","blocks")) {
            var id = id(name);
            blocks.add(BuiltInRegistries.BLOCK.getOptional(id).orElseThrow(
                    () -> new IllegalArgumentException("Unknown provider/receiver block " + name)));
        }
        for (String name : oneOrMany(j,"block_entity_type","block_entity_types")) {
            var id = id(name);
            types.add(BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(id).orElseThrow(
                    () -> new IllegalArgumentException("Unknown block entity type " + name)));
        }
        if (j.has("tag") || j.has("tags")) {
            for (String name : oneOrMany(j,"tag","tags")) {
                var members = tags.apply(id(name.startsWith("#") ? name.substring(1) : name));
                if (members.isEmpty()) LOG.warn("Empty block tag {} in industrial attribute selector", name);
                blocks.addAll(members);
            }
            var names = new JsonArray();
            blocks.stream().map(BuiltInRegistries.BLOCK::getKey).sorted().forEach(k -> names.add(k.toString()));
            j.remove("tag"); j.remove("tags"); j.remove("block"); j.add("blocks", names);
        }
        if (!restrict && !types.isEmpty()) {
            for (var type : types) blocks.addAll(type.getValidBlocks());
            restrict = true;
        }
        if (!restrict && requireTarget)
            throw new IllegalArgumentException("Expected block, blocks, tag or block_entity_type");
        var props = new LinkedHashMap<String,String>();
        if (j.has("state")) {
            for (var e : object(j,"state").entrySet()) {
                if (!e.getValue().isJsonPrimitive()) throw new IllegalArgumentException("Expected state value");
                props.put(e.getKey(), e.getValue().getAsString());
            }
        }
        if (!blocks.isEmpty() && !props.isEmpty() && blocks.stream().noneMatch(b -> props.entrySet().stream().allMatch(e -> {
            var prop = b.getStateDefinition().getProperty(e.getKey());
            return prop != null && prop.getValue(e.getValue()).isPresent();
        }))) throw new IllegalArgumentException("No block in selector has requested properties " + props);
        return new BlockSelector(restrict, blocks, types, props);
    }

    private static List<String> oneOrMany(JsonObject j, String one, String many) {
        if (!j.has(one)) return list(j,many);
        if (j.has(many)) throw new IllegalArgumentException("Specify " + one + " or " + many);
        return List.of(text(j,one,""));
    }

    private static List<String> list(JsonObject j, String key) {
        if (!j.has(key)) return List.of();
        List<String> names = new ArrayList<>();
        for (var v : j.getAsJsonArray(key)) {
            if (!v.isJsonPrimitive() || !v.getAsJsonPrimitive().isString())
                throw new IllegalArgumentException("Expected ID in " + key);
            names.add(v.getAsString());
        }
        return names;
    }

    private static void fields(JsonObject j, Set<String> accepted, String... extra) {
        var keys = Set.of(extra);
        for (String k : j.keySet())
            if (!accepted.contains(k) && !keys.contains(k)) throw new IllegalArgumentException("Unknown field: " + k);
    }

    private static JsonObject object(JsonObject j,String key) {
        if (!j.has(key) || !j.get(key).isJsonObject()) throw new IllegalArgumentException("Expected object " + key);
        return j.getAsJsonObject(key);
    }

    private static String text(JsonObject j,String key,String fallback) {
        if (!j.has(key)) return fallback;
        if (!j.get(key).isJsonPrimitive() || !j.getAsJsonPrimitive(key).isString())
            throw new IllegalArgumentException("Expected text " + key);
        return j.get(key).getAsString();
    }

    private static boolean bool(JsonObject j,String key,boolean fallback) {
        if (!j.has(key)) return fallback;
        if (!j.get(key).isJsonPrimitive() || !j.getAsJsonPrimitive(key).isBoolean())
            throw new IllegalArgumentException("Expected boolean " + key);
        return j.get(key).getAsBoolean();
    }

    private static int integer(JsonObject j,String key,int fallback) {
        if (!j.has(key)) return fallback;
        number(j,key,0);
        return j.get(key).getAsBigDecimal().intValueExact();
    }

    private static double number(JsonObject j,String key,double fallback) {
        if (!j.has(key)) return fallback;
        if (!j.get(key).isJsonPrimitive() || !j.getAsJsonPrimitive(key).isNumber()
                || !Double.isFinite(j.get(key).getAsDouble()))
            throw new IllegalArgumentException("Expected finite number " + key);
        return j.get(key).getAsDouble();
    }

    private static ResourceLocation id(String name) {
        var id = ResourceLocation.tryParse(name);
        if (id == null || id.getPath().isEmpty() || !name.equals(id.toString()))
            throw new IllegalArgumentException("Invalid namespaced ID " + name);
        return id;
    }

    private ResourceLocation known(String name) {
        var key = id(name);
        if (!definitions.containsKey(key)) throw new IllegalArgumentException("Unknown industrial attribute " + key);
        return key;
    }

    // Gson's ordinary object reader would silently discard duplicate property definitions.
    static JsonObject read(Reader input) throws IOException {
        JsonReader in = new JsonReader(input);
        var element = read(in,0);
        if (!element.isJsonObject() || in.peek() != JsonToken.END_DOCUMENT)
            throw new IllegalArgumentException("Expected exactly one JSON object");
        return element.getAsJsonObject();
    }

    private static JsonElement read(JsonReader in, int depth) throws IOException {
        if (depth > 24) throw new IllegalArgumentException("Excessive JSON depth");
        return switch (in.peek()) {
            case BEGIN_OBJECT -> {
                JsonObject result = new JsonObject();
                in.beginObject();
                while (in.hasNext()) {
                    String key = in.nextName();
                    if (result.has(key)) throw new IllegalArgumentException("Duplicate key " + key + " at " + in.getPath());
                    result.add(key,read(in,depth + 1));
                }
                in.endObject();
                yield result;
            }
            case BEGIN_ARRAY -> {
                JsonArray result = new JsonArray();
                in.beginArray();
                while (in.hasNext()) result.add(read(in,depth + 1));
                in.endArray();
                yield result;
            }
            case BOOLEAN -> new JsonPrimitive(in.nextBoolean());
            case NUMBER -> {
                var n = new BigDecimal(in.nextString());
                if (!Double.isFinite(n.doubleValue())) throw new IllegalArgumentException("Number out of range at " + in.getPath());
                yield new JsonPrimitive(n);
            }
            case STRING -> new JsonPrimitive(in.nextString());
            default -> throw new IllegalArgumentException("Invalid value at " + in.getPath());
        };
    }
}

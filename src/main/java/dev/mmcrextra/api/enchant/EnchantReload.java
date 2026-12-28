package dev.mmcrextra.api.enchant;

import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.slf4j.Logger;

/** A failed /reload never publishes a partially decoded catalogue. No live world is stored. */
final class EnchantReload extends SimplePreparableReloadListener<JsonObject> {
    private static final Logger LOG = LogUtils.getLogger();
    private static final AtomicLong VERSIONS = new AtomicLong();
    private static final int PACKET_LIMIT = 900 * 1024, JSON_LIMIT = 32 * 1024 * 1024;
    private final ICondition.IContext context;
    private record Staged(EnchantData data, Definitions payload) {}
    private static volatile Staged pending;
    private static volatile Definitions published;

    private EnchantReload(ICondition.IContext context) { this.context = context; }

    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").playToClient(
                Definitions.TYPE, Definitions.CODEC, (msg, ctx) -> ctx.enqueueWork(() ->
                        IndustrialEnchanting.client = msg.decode())));
        var events = NeoForge.EVENT_BUS;
        events.addListener((AddReloadListenerEvent e) -> e.addListener(new EnchantReload(e.getConditionContext())));
        events.addListener((TagsUpdatedEvent e) -> {
            if (e.getUpdateCause() != TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) return;
            var staged = pending;
            if (staged == null) return;
            pending = null;
            IndustrialEnchanting.server = staged.data;
            published = staged.payload;
            LOG.info("Industrial enchantment generation {}: {} custom attributes, {} infusion filters",
                    staged.data.version(), staged.data.custom().size(), staged.data.infusions().size());
        });
        events.addListener((OnDatapackSyncEvent e) -> {
            var msg = published;
            if (msg != null) e.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, msg));
        });
        events.addListener((ServerStoppedEvent e) -> {
            pending = null;
            published = null;
            IndustrialEnchanting.server = IndustrialEnchanting.EMPTY;
        });
    }

    @Override protected JsonObject prepare(ResourceManager resources, ProfilerFiller profiler) {
        var root = new JsonObject();
        for (var dir : EnchantJson.FOLDERS) {
            var files = new JsonObject();
            var finder = FileToIdConverter.json("mmcr_extra/" + dir);
            for (var entry : finder.listMatchingResourceStacks(resources).entrySet()) {
                var id = finder.fileToId(entry.getKey());
                var stack = entry.getValue();
                var resource = stack.getLast();
                if (stack.size() > 1) LOG.warn("Multiple packs define {}. Using the highest-priority pack {}",
                        entry.getKey(),resource.sourcePackId());
                try (var reader = resource.openAsReader()) {
                    files.add(id.toString(), EnchantJson.read(reader));
                } catch (IOException | RuntimeException error) {
                    throw new IllegalArgumentException("Invalid " + entry.getKey() + " in " + resource.sourcePackId(), error);
                }
            }
            root.add(dir,files);
        }
        return root;
    }

    @Override protected void apply(JsonObject root, ResourceManager resources, ProfilerFiller profiler) {
        pending = null;
        long version = VERSIONS.incrementAndGet();
        var data = new EnchantJson(key -> context.getTag(TagKey.create(Registries.BLOCK, key)).stream()
                .map(Holder::value).toList()).compile(version,root);
        pending = new Staged(data, Definitions.encode(version, root));
    }

    // The same four data sections are sent once at login and after a successful server reload.
    record Definitions(long version, byte[] compressed) implements CustomPacketPayload {
        static final Type<Definitions> TYPE = new Type<>(ResourceLocation.parse("mmcr_extra:industrial_enchanting"));
        static final StreamCodec<RegistryFriendlyByteBuf, Definitions> CODEC = new StreamCodec<>() {
            @Override public Definitions decode(RegistryFriendlyByteBuf b) {
                return new Definitions(b.readVarLong(), b.readByteArray(PACKET_LIMIT));
            }
            @Override public void encode(RegistryFriendlyByteBuf b, Definitions msg) {
                b.writeVarLong(msg.version);
                b.writeByteArray(msg.compressed);
            }
        };
        @Override public Type<Definitions> type() { return TYPE; }

        static Definitions encode(long version, JsonObject normalized) {
            var bytes = normalized.toString().getBytes(StandardCharsets.UTF_8);
            if (bytes.length > JSON_LIMIT) throw new IllegalArgumentException("Industrial enchantment data exceeds 32 MiB");
            var out = new ByteArrayOutputStream();
            try (var gzip = new GZIPOutputStream(out)) {
                gzip.write(bytes);
            } catch (IOException err) { throw new UncheckedIOException(err); }
            if (out.size() > PACKET_LIMIT) throw new IllegalArgumentException("Compressed enchantment data exceeds 900 KiB");
            return new Definitions(version,out.toByteArray());
        }

        EnchantData decode() {
            try (var gzip = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
                var bytes = gzip.readNBytes(JSON_LIMIT + 1);
                if (bytes.length > JSON_LIMIT) throw new IllegalArgumentException("Oversized industrial enchantment data");
                var root = EnchantJson.read(new StringReader(new String(bytes, StandardCharsets.UTF_8)));
                return new EnchantJson(k -> { throw new IllegalArgumentException("Unexpanded block tag " + k); })
                        .compile(version,root);
            } catch (IOException err) { throw new UncheckedIOException(err); }
        }
    }
}

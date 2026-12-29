package net.silvertide.pa_reverie.registry;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.UUIDUtil;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.silvertide.pa_reverie.PAReverie;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public final class ReverieAttachments {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, PAReverie.MOD_ID);

    private static final Codec<LongOpenHashSet> POSITIONS_CODEC =
            Codec.LONG.listOf().xmap(LongOpenHashSet::new, List::copyOf);

    public static final Supplier<AttachmentType<LongOpenHashSet>> PLACED_BLOCK_POSITIONS =
            ATTACHMENT_TYPES.register("placed_block_positions",
                    () -> AttachmentType.builder(() -> new LongOpenHashSet())
                            .serialize(POSITIONS_CODEC)
                            .build());

    public static final Supplier<AttachmentType<Map<UUID, LongOpenHashSet>>> PLACED_BLOCK_POSITIONS_BY_PLACER =
            ATTACHMENT_TYPES.register("placed_block_positions_by_placer",
                    () -> AttachmentType.<Map<UUID, LongOpenHashSet>>builder(() -> new HashMap<>())
                            .serialize(Codec.unboundedMap(UUIDUtil.STRING_CODEC, POSITIONS_CODEC)
                                    .xmap(HashMap::new, Map::copyOf))
                            .build());

    private ReverieAttachments() {
    }

    public static void register(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }
}

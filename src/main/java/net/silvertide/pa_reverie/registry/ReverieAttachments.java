package net.silvertide.pa_reverie.registry;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.silvertide.pa_reverie.PAReverie;

import java.util.List;
import java.util.function.Supplier;

public final class ReverieAttachments {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, PAReverie.MOD_ID);

    public static final Supplier<AttachmentType<LongOpenHashSet>> PLACED_GLINT_ORE_POSITIONS =
            ATTACHMENT_TYPES.register("placed_glint_ore_positions",
                    () -> AttachmentType.builder(() -> new LongOpenHashSet())
                            .serialize(Codec.LONG.listOf().xmap(
                                    positions -> new LongOpenHashSet(positions),
                                    positions -> List.copyOf(positions)))
                            .build());

    private ReverieAttachments() {
    }

    public static void register(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }
}

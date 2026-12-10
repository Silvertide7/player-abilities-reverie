package net.silvertide.pa_reverie.registry;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.aura.RainDanceAura;
import net.silvertide.pa_reverie.aura.ShepherdsAura;
import net.silvertide.player_abilities.api.aura.Aura;
import net.silvertide.player_abilities.api.aura.AuraRegistry;

public final class ReverieAuras {
    private static final DeferredRegister<Aura> AURAS =
            DeferredRegister.create(AuraRegistry.AURA_REGISTRY_KEY, PAReverie.MOD_ID);

    public static final DeferredHolder<Aura, ShepherdsAura> SHEPHERDS_AURA =
            AURAS.register("shepherds_aura", ShepherdsAura::new);

    public static final DeferredHolder<Aura, RainDanceAura> RAIN_DANCE =
            AURAS.register("rain_dance", RainDanceAura::new);

    private ReverieAuras() {
    }

    public static void register(IEventBus modEventBus) {
        AURAS.register(modEventBus);
    }
}

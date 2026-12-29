package net.silvertide.pa_reverie.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.entity.BurrowEntity;

public final class ReverieEntities {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, PAReverie.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<BurrowEntity>> BURROW =
            ENTITY_TYPES.register("burrow", () -> EntityType.Builder
                    .<BurrowEntity>of(BurrowEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .noSummon()
                    .noSave()
                    .updateInterval(1)
                    .build("burrow"));

    private ReverieEntities() {
    }

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
    }
}

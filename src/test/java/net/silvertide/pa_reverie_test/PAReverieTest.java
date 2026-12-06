package net.silvertide.pa_reverie_test;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(PAReverieTest.MOD_ID)
public final class PAReverieTest {
    public static final String MOD_ID = "pa_reverie_test";
    public static final ResourceLocation AXE_SPEED_ID =
            ResourceLocation.fromNamespaceAndPath("realmsofreverie", "axe_speed");

    private static final DeferredRegister<Attribute> STAND_IN_REALMS_OF_REVERIE_ATTRIBUTES =
            DeferredRegister.create(Registries.ATTRIBUTE, AXE_SPEED_ID.getNamespace());
    public static final Holder<Attribute> STAND_IN_AXE_SPEED = STAND_IN_REALMS_OF_REVERIE_ATTRIBUTES.register(
            AXE_SPEED_ID.getPath(),
            () -> new RangedAttribute("attribute.name.realmsofreverie.axe_speed", 1.0, 0.0, 1024.0).setSyncable(true));

    public PAReverieTest(IEventBus modEventBus) {
        STAND_IN_REALMS_OF_REVERIE_ATTRIBUTES.register(modEventBus);
        modEventBus.addListener((EntityAttributeModificationEvent event) ->
                event.add(EntityType.PLAYER, STAND_IN_AXE_SPEED));
    }
}

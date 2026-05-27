package toni.immersivelanterns;

import io.wispforest.accessories.api.client.AccessoriesRendererRegistry;
import io.wispforest.accessories.api.client.AccessoryRenderer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

#if FORGELIKE
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
#endif

public final class BeltLanterns {
    public static final TagKey<Item> BELT_LANTERNS = TagKey.create(
            BuiltInRegistries.ITEM.key(),
            ResourceLocation.fromNamespaceAndPath(ImmersiveLanterns.ID, "belt_lanterns")
    );

    public static final TagKey<Item> SOUL_BELT_LANTERNS = TagKey.create(
            BuiltInRegistries.ITEM.key(),
            ResourceLocation.fromNamespaceAndPath(ImmersiveLanterns.ID, "soul_belt_lanterns")
    );

    private static final Set<Item> REGISTERED_ACCESSORY_ITEMS = new HashSet<>();
    private static final AccessoryRenderer BELT_ACCESSORY_RENDERER = new AccessoriesLanternRenderer();

    #if FORGELIKE
    private static final Set<Item> REGISTERED_CURIO_ITEMS = new HashSet<>();
    #endif

    private BeltLanterns() {}

    public static boolean isBeltLantern(ItemStack stack) {
        return !stack.isEmpty() && stack.is(BELT_LANTERNS);
    }

    public static boolean shouldUseLanternRenderer(ItemStack stack) {
        return isBeltLantern(stack);
    }

    public static int getLuminance(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }

        return stack.is(SOUL_BELT_LANTERNS) ? 10 : 15;
    }

    public static void registerAccessoryRenderers() {
        registerAccessoryRenderersFromTag(BELT_LANTERNS);
    }

    public static void ensureAccessoryRenderer(Item item) {
        if (item == null || REGISTERED_ACCESSORY_ITEMS.contains(item)) {
            return;
        }

        if (shouldUseLanternRenderer(item.getDefaultInstance())) {
            registerAccessoryRenderer(item);
        }
    }

    public static AccessoryRenderer getAccessoryRenderer(Item item) {
        if (item == null) {
            return null;
        }

        ensureAccessoryRenderer(item);
        return shouldUseLanternRenderer(item.getDefaultInstance()) ? BELT_ACCESSORY_RENDERER : null;
    }

    private static void registerAccessoryRenderersFromTag(TagKey<Item> tagKey) {
        BuiltInRegistries.ITEM.getTag(tagKey).ifPresent(tag -> {
            for (Holder<Item> holder : tag) {
                registerAccessoryRenderer(holder.value());
            }
        });
    }

    private static void registerAccessoryRenderer(Item item) {
        if (!REGISTERED_ACCESSORY_ITEMS.add(item)) {
            return;
        }

        AccessoriesRendererRegistry.registerRenderer(item, AccessoriesLanternRenderer::new);
    }

    public static void registerCurioRenderers() {
        #if FORGELIKE
        registerCurioRenderersFromTag(BELT_LANTERNS);
        #endif
    }

    public static void ensureCurioRenderer(Item item) {
        #if FORGELIKE
        if (item == null || REGISTERED_CURIO_ITEMS.contains(item)) {
            return;
        }

        if (shouldUseLanternRenderer(item.getDefaultInstance())) {
            registerCurioRenderer(item);
        }
        #endif
    }

    #if FORGELIKE
    private static void registerCurioRenderersFromTag(TagKey<Item> tagKey) {
        BuiltInRegistries.ITEM.getTag(tagKey).ifPresent(tag -> {
            for (Holder<Item> holder : tag) {
                registerCurioRenderer(holder.value());
            }
        });
    }

    private static void registerCurioRenderer(Item item) {
        if (!REGISTERED_CURIO_ITEMS.add(item)) {
            return;
        }

        CuriosRendererRegistry.register(item, LanternCurioRenderer::new);
    }
    #endif
}

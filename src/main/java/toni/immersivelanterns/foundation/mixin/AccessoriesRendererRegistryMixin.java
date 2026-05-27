package toni.immersivelanterns.foundation.mixin;

import io.wispforest.accessories.api.client.AccessoriesRendererRegistry;
import io.wispforest.accessories.api.client.AccessoryRenderer;
import io.wispforest.accessories.api.client.DefaultAccessoryRenderer;
import io.wispforest.accessories.api.client.EmptyRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import toni.immersivelanterns.BeltLanterns;

@Mixin(value = AccessoriesRendererRegistry.class, remap = false)
public class AccessoriesRendererRegistryMixin {
    @Inject(
        method = "getRenderer(Lnet/minecraft/world/item/ItemStack;)Lio/wispforest/accessories/api/client/AccessoryRenderer;",
        at = @At("HEAD")
    )
    private static void immersivelanterns$ensureBeltLanternRenderer(ItemStack stack, CallbackInfoReturnable<AccessoryRenderer> cir) {
        if (!stack.isEmpty()) {
            BeltLanterns.ensureAccessoryRenderer(stack.getItem());
        }
    }

    @Inject(
        method = "getRenderer(Lnet/minecraft/world/item/ItemStack;)Lio/wispforest/accessories/api/client/AccessoryRenderer;",
        at = @At("RETURN"),
        cancellable = true
    )
    private static void immersivelanterns$replaceDefaultBeltLanternRenderer(ItemStack stack, CallbackInfoReturnable<AccessoryRenderer> cir) {
        if (stack.isEmpty() || !BeltLanterns.shouldUseLanternRenderer(stack)) {
            return;
        }

        var current = cir.getReturnValue();
        if (!(current instanceof EmptyRenderer) && !(current instanceof DefaultAccessoryRenderer)) {
            return;
        }

        var renderer = BeltLanterns.getAccessoryRenderer(stack.getItem());
        if (renderer != null) {
            cir.setReturnValue(renderer);
        }
    }
}

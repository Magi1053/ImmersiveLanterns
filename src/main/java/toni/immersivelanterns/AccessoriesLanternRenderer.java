package toni.immersivelanterns;

import com.mojang.blaze3d.vertex.PoseStack;
import io.wispforest.accessories.api.client.AccessoryRenderer;
import io.wispforest.accessories.api.client.SimpleAccessoryRenderer;
import io.wispforest.accessories.api.slot.SlotReference;
import io.wispforest.accessories.pond.AccessoriesAPIAccess;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

class AccessoriesLanternRenderer extends BaseLanternRenderer implements SimpleAccessoryRenderer {
    public static void register() {
        BeltLanterns.registerAccessoryRenderers();
    }

    public static boolean isEquipped(Player player) {
        var accessories = (AccessoriesAPIAccess) player;
        var capability = accessories.accessoriesCapability();
        if (capability == null)
            return false;

        return capability.isEquipped(BeltLanterns::shouldUseLanternRenderer);
    }

    public static ItemStack getEquipped(Player player) {
        var accessories = (AccessoriesAPIAccess) player;
        var capability = accessories.accessoriesCapability();
        if (capability == null)
            return null;

        var equipped = capability.getEquipped(BeltLanterns::shouldUseLanternRenderer);
        if (equipped.isEmpty()) {
            return null;
        }

        return equipped.get(0).reference().getStack();
    }

    @Override
    public <M extends LivingEntity> void render(ItemStack stack, SlotReference reference, PoseStack matrices, EntityModel<M> model, MultiBufferSource multiBufferSource, int light, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        BeltLanterns.ensureAccessoryRenderer(stack.getItem());

        if (reference.entity() instanceof Player player && model instanceof PlayerModel<M> playerModel) {
            var block = Block.byItem(stack.getItem());
            var blockstate = block == Blocks.AIR ? Blocks.LANTERN.defaultBlockState() : block.defaultBlockState();
            renderBeltLantern(
                blockstate,
                player,
                playerModel,
                matrices,
                multiBufferSource,
                light,
                partialTicks,
                (poseStack, bodyPart, xPercent, yPercent, zPercent) -> AccessoryRenderer.transformToModelPart(poseStack, bodyPart, xPercent, yPercent, zPercent),
                false
            );

        }
    }

    @Override
    public <M extends LivingEntity> void align(ItemStack stack, SlotReference reference, EntityModel<M> model, PoseStack matrices) {

    }
}

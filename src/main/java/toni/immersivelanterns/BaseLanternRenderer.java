package toni.immersivelanterns;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector4f;
import toni.immersivelanterns.foundation.IPlayerLanternDataAccessor;
import toni.immersivelanterns.foundation.ImmersiveLanternsMixinConfigPlugin;
import toni.immersivelanterns.foundation.config.AllConfigs;

#if mc == "201"
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
#endif

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BaseLanternRenderer {
    private static final float DEFAULT_LANTERN_TOP = 11f / 16f;
    private static final Map<BlockState, Float> LANTERN_TOP_CACHE = new HashMap<>();

    @FunctionalInterface
    protected interface ModelPartTransform {
        void apply(PoseStack poseStack, ModelPart part, Number xPercent, Number yPercent, Number zPercent);
    }

    protected void renderBeltLantern(
        BlockState blockstate,
        Player player,
        PlayerModel<?> playerModel,
        PoseStack matrices,
        MultiBufferSource multiBufferSource,
        int light,
        float partialTicks,
        ModelPartTransform bodyTransform,
        boolean pushPopPose
    ) {
        boolean isWearingArmor = isWearingArmor(player);
        float lanternTop = getLanternTopY(blockstate);

        var xOffset = AllConfigs.client().leftHandedLanterns.get() ? 0.1f : 2f;
        var zOffset = AllConfigs.client().backLanterns.get() ? (isWearingArmor ? -3.1f : -3f) : -1f;
        var hipOffset = isWearingArmor ? new Vec3(xOffset + 0.05f, -1.25f, zOffset + 0.05f) : new Vec3(xOffset - 0.1f, -1.25f, zOffset - 0.1f);

        if (pushPopPose) {
            matrices.pushPose();
        }

        bodyTransform.apply(matrices, playerModel.body, hipOffset.x, hipOffset.y, hipOffset.z);

        // Keep the lantern top anchored at the same hip height as vanilla.
        matrices.translate(0.0f, DEFAULT_LANTERN_TOP - lanternTop, 0.0f);
        matrices.translate(0.5f, lanternTop, 0.5f);

        Vector4f localPosition = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
        localPosition.mulTranspose(matrices.last().pose());

        var hipPosition = new Vec3(localPosition.x(), localPosition.y(), localPosition.z());
        hipPosition = hipPosition.add(player.getPosition(partialTicks));

        Vec3 update = Minecraft.getInstance().screen == null && AllConfigs.client().enablePhysics.get()
            ? updatePendulum(player, hipPosition, partialTicks)
            : Vec3.ZERO;

        var xRot = update.z;
        xRot += (Math.min(0, playerModel.rightLeg.xRot / 3)) - (AllConfigs.client().backLanterns.get() ? -0.1f : 0.1f);
        xRot -= playerModel.body.xRot;

        matrices.mulPose((new Quaternionf()).rotationZYX((float) update.x, 0f, (float) xRot));
        matrices.translate(-0.5f, -lanternTop, -0.5f);

        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(blockstate, matrices, multiBufferSource, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);

        if (pushPopPose) {
            matrices.popPose();
        }
    }

    protected float getLanternTopY(BlockState blockstate) {
        if (blockstate == null) {
            return DEFAULT_LANTERN_TOP;
        }

        Float cached = LANTERN_TOP_CACHE.get(blockstate);
        if (cached != null) {
            return cached;
        }

        float resolved = resolveLanternTopY(blockstate);
        LANTERN_TOP_CACHE.put(blockstate, resolved);
        return resolved;
    }

    private float resolveLanternTopY(BlockState blockstate) {
        float modelTop = resolveTopFromModel(blockstate);
        if (modelTop > 0f) {
            return modelTop;
        }

        float shapeTop = resolveTopFromShape(blockstate);
        if (shapeTop > 0f) {
            return shapeTop;
        }

        return DEFAULT_LANTERN_TOP;
    }

    private float resolveTopFromModel(BlockState blockstate) {
        try {
            var minecraft = Minecraft.getInstance();
            if (minecraft == null || minecraft.getBlockRenderer() == null) {
                return -1f;
            }

            var model = minecraft.getBlockRenderer().getBlockModel(blockstate);
            if (model == null) {
                return -1f;
            }

            float maxY = maxYFromQuads(model.getQuads(blockstate, null, RandomSource.create(0L)));
            for (Direction direction : Direction.values()) {
                maxY = Math.max(maxY, maxYFromQuads(model.getQuads(blockstate, direction, RandomSource.create(direction.ordinal() + 1L))));
            }

            if (!Float.isFinite(maxY) || maxY <= 0f) {
                return -1f;
            }

            return Mth.clamp(maxY, 0f, 2f);
        } catch (Throwable ignored) {
            return -1f;
        }
    }

    private float maxYFromQuads(List<BakedQuad> quads) {
        float maxY = -1f;
        for (BakedQuad quad : quads) {
            int[] vertices = quad.getVertices();
            if (vertices.length < 8) {
                continue;
            }

            int vertexStride = vertices.length / 4;
            if (vertexStride <= 1) {
                continue;
            }

            for (int vertexIndex = 0; vertexIndex < 4; vertexIndex++) {
                float y = Float.intBitsToFloat(vertices[(vertexIndex * vertexStride) + 1]);
                if (Float.isFinite(y)) {
                    maxY = Math.max(maxY, y);
                }
            }
        }
        return maxY;
    }

    private float resolveTopFromShape(BlockState blockstate) {
        try {
            var shape = blockstate.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            if (shape.isEmpty()) {
                return -1f;
            }

            double top = shape.bounds().maxY;
            if (!Double.isFinite(top) || top <= 0.0d) {
                return -1f;
            }

            return (float) Mth.clamp(top, 0.0d, 2.0d);
        } catch (Throwable ignored) {
            return -1f;
        }
    }

    private boolean isWearingArmor(Player player) {
        for (var armor : player.getArmorSlots()) {
            #if mc > "201"
            if (armor.is(ItemTags.LEG_ARMOR) || armor.is(ItemTags.CHEST_ARMOR)) {
                return true;
            }
            #else
            if (armor.getItem() instanceof ArmorItem armorItem && (armorItem.getEquipmentSlot() == EquipmentSlot.LEGS || armorItem.getEquipmentSlot() == EquipmentSlot.CHEST)) {
                return true;
            }
            #endif
        }

        return false;
    }

    Vec3 updatePendulum(Player player, Vec3 newPos, double dt) {
        if (ImmersiveLanternsMixinConfigPlugin.isIrisRenderingShadows())
            return Vec3.ZERO;

        var lanternData = (IPlayerLanternDataAccessor) player;

        var forceStrength = AllConfigs.client().bounciness.get();
        var wasCrouching = lanternData.immersiveLanterns$getWasCrouching();
        var isCrouching = player.isCrouching();
        lanternData.immersiveLanterns$setWasCrouching(isCrouching);

        var zAngle = lanternData.immersiveLanterns$getZAngle();
        var zVel = lanternData.immersiveLanterns$getZVel();

        var xAngle = lanternData.immersiveLanterns$getXAngle();
        var xVel = lanternData.immersiveLanterns$getXVel();

        if (!wasCrouching && isCrouching) {
            xAngle = Constants.PI / 8;
            zAngle = Constants.PI / 10;
        }

        var oldPos = lanternData.immersiveLanterns$getLastHipPosition();
        if (oldPos == null)
            oldPos = newPos;

        var delta = newPos.subtract(oldPos);
        var deltaForward = transformToPlayerRelativeMovement(delta, player.getForward());

        var zForce = 9.81f * Math.sin(zAngle);
        zForce += deltaForward.z * forceStrength * -50;
        zForce += deltaForward.y * forceStrength * -20;
        var zAccel = (-1 * zForce);
        zVel += (float) (zAccel * (dt / 20));
        zVel *= 0.98f;
        zAngle += (float) (zVel * (dt / 20));
        zAngle = Math.max(-Constants.PI / 3, Math.min(Constants.PI / 3, zAngle));

        var xForce = 9.81f * Math.sin(xAngle);
        xForce += deltaForward.x * forceStrength * -50;
        xForce += deltaForward.y * forceStrength * -20;
        var xAccel = (-1 * xForce);
        xVel += (float) (xAccel * (dt / 20));
        xVel *= 0.98f;
        xAngle += (float) (xVel * (dt / 20));
        xAngle = Math.max(-Constants.PI / 3, Math.min(Constants.PI / 3, xAngle));

        lanternData.immersiveLanterns$setZVel(Mth.clamp(zVel, -3f, 3f));
        lanternData.immersiveLanterns$setZAngle(zAngle);

        lanternData.immersiveLanterns$setXVel(Mth.clamp(xVel, -3f, 3f));
        lanternData.immersiveLanterns$setXAngle(xAngle);

        lanternData.immersiveLanterns$setLastHipPosition(newPos);

        return new Vec3(
            Math.abs(xAngle) < 0.01f ? 0f : xAngle,
            0f,
            Math.abs(zAngle) < 0.01f ? 0f : zAngle);
    }

    public Vec3 transformToPlayerRelativeMovement(Vec3 deltaMovement, Vec3 forwardVector) {
        // Normalize the forward vector to ensure it has a length of 1
        Vec3 forward = forwardVector.normalize();

        // Compute the right vector by taking the cross product of forward and up vectors
        // Assume the player's up vector is (0, 1, 0) if the player is standing upright
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 right = forward.cross(up).normalize();

        // Recompute the up vector to ensure it is perpendicular to both forward and right
        up = right.cross(forward).normalize();

        // Now project the world space delta movement onto the local coordinate system
        // The local movement is the dot product of deltaMovement with each of the local axes
        double localForward = deltaMovement.dot(forward);
        double localRight = deltaMovement.dot(right);
        double localUp = deltaMovement.dot(up);

        // Return the movement relative to the player's local space as a new Vec3
        return new Vec3(localRight, localUp, localForward);
    }
}

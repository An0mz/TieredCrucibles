package dev.anomz.tieredcrucibles.client;

import dev.anomz.tieredcrucibles.block.CrucibleBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

public class CrucibleRenderer implements BlockEntityRenderer<CrucibleBlockEntity> {
    private static final float MIN_X = 2f / 16f, MAX_X = 14f / 16f;
    private static final float BOTTOM = 4f / 16f, TOP = 15.5f / 16f;
    private static final ResourceLocation FALLBACK = ResourceLocation.withDefaultNamespace("block/cobblestone");

    public CrucibleRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(CrucibleBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        int capacity = be.capacity();
        if (capacity <= 0) return;
        FluidStack fluid = be.fluid();

        float solidLevel = be.renderSolid = approach(be.renderSolid, be.solidAmount());
        float fluidLevel = be.renderFluid = approach(be.renderFluid, fluid.getAmount());
        if (solidLevel < 1f && fluidLevel < 1f) return;

        VertexConsumer vc = buffers.getBuffer(RenderType.translucent());
        PoseStack.Pose last = pose.last();
        var atlas = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);

        if (solidLevel >= 1f) {
            ItemStack item = be.solidItem();
            TextureAtlasSprite sprite = item.isEmpty()
                    ? atlas.apply(FALLBACK)
                    : Minecraft.getInstance().getItemRenderer().getModel(item, be.getLevel(), null, 0).getParticleIcon();
            quad(vc, last, sprite, height(solidLevel, capacity), 0xFFFFFFFF, light);
        }

        if (fluidLevel >= 1f && !fluid.isEmpty()) {
            IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(fluid.getFluid());
            TextureAtlasSprite sprite = atlas.apply(ext.getStillTexture(fluid));
            int color = ext.getTintColor(fluid);
            if (solidLevel >= 1f) color = (color & 0x00FFFFFF) | (0xB0 << 24);
            int fluidLight = fluid.getFluidType().getLightLevel(fluid) > 0 ? LightTexture.FULL_BRIGHT : light;
            quad(vc, last, sprite, height(fluidLevel, capacity) + 0.002f, color, fluidLight);
        }
    }

    private static float approach(float shown, int target) {
        if (shown < 0f) return target;
        float diff = target - shown;
        if (Math.abs(diff) < 1f) return target;
        return shown + diff * 0.15f;
    }

    private static float height(float amount, int capacity) {
        return BOTTOM + (TOP - BOTTOM) * Math.min(1f, amount / capacity);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose, TextureAtlasSprite s, float y, int argb, int light) {
        float u0 = s.getU(2f / 16f), u1 = s.getU(14f / 16f);
        float v0 = s.getV(2f / 16f), v1 = s.getV(14f / 16f);
        vertex(vc, pose, MIN_X, y, MIN_X, u0, v0, argb, light);
        vertex(vc, pose, MIN_X, y, MAX_X, u0, v1, argb, light);
        vertex(vc, pose, MAX_X, y, MAX_X, u1, v1, argb, light);
        vertex(vc, pose, MAX_X, y, MIN_X, u1, v0, argb, light);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float v, int argb, int light) {
        vc.addVertex(pose, x, y, z).setColor(argb).setUv(u, v).setLight(light).setNormal(pose, 0f, 1f, 0f);
    }
}

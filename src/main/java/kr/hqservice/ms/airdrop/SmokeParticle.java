package kr.hqservice.ms.airdrop;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

final class SmokeParticle extends TextureSheetParticle {
    private static final ResourceLocation SPRITE = ResourceLocation.withDefaultNamespace("generic_7");

    SmokeParticle(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
        setSprite(((TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES)).getSprite(SPRITE));
        setColor(1F, 0F, 0F);
        lifetime = 120 + random.nextInt(10);
        quadSize = 0.22F;
        xd = (random.nextDouble() - 0.5) * 0.010;
        yd = 0.10;
        zd = (random.nextDouble() - 0.5) * 0.010;
        hasPhysics = false;
        alpha = 0;
    }

    @Override
    public void tick() {
        super.tick();
        float progress = age / (float) lifetime;
        quadSize = 0.22F + progress * 0.48F;
        alpha = 0.7F * Math.min(1, age / 6F) * Math.min(1, (1 - progress) / 0.25F);
        yd = 0.10;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}

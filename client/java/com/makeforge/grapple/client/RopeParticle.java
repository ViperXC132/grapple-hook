package com.makeforge.grapple.client;

import net.fabricmc.fabric.api.client.particle.v1.FabricSpriteSet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/** A motionless dot that lasts one tick, so the rope never smears. */
public class RopeParticle extends SingleQuadParticle {
	private RopeParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite, float size) {
		super(level, x, y, z, 0, 0, 0, sprite);
		this.xd = 0;
		this.yd = 0;
		this.zd = 0;
		this.gravity = 0;
		this.hasPhysics = false;
		this.lifetime = 0;
		this.quadSize = size;
	}

	@Override
	protected Layer getLayer() {
		return Layer.OPAQUE;
	}

	public record Provider(FabricSpriteSet sprites, float size) implements ParticleProvider<SimpleParticleType> {
		@Override
		public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
				double velocityX, double velocityY, double velocityZ, RandomSource random) {
			return new RopeParticle(level, x, y, z, sprites.get(random), size);
		}
	}
}

package shizuku.textanimation.client.mixin;

import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import shizuku.textanimation.client.animation.GlyphItemInfo;
import shizuku.textanimation.client.animation.GlyphItemRenderState;

@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityRenderStateMixin implements GlyphItemRenderState {
	@Unique
	private GlyphItemInfo textAnimationCrafter$glyph;

	@Unique
	private int textAnimationCrafter$glyphTicks;

	@Unique
	private boolean textAnimationCrafter$glyphOnGround;

	@Override
	public void textAnimationCrafter$setGlyph(GlyphItemInfo info, int ticks, boolean onGround) {
		this.textAnimationCrafter$glyph = info;
		this.textAnimationCrafter$glyphTicks = ticks;
		this.textAnimationCrafter$glyphOnGround = onGround;
	}

	@Override
	public GlyphItemInfo textAnimationCrafter$getGlyph() {
		return this.textAnimationCrafter$glyph;
	}

	@Override
	public int textAnimationCrafter$getGlyphTicks() {
		return this.textAnimationCrafter$glyphTicks;
	}

	@Override
	public boolean textAnimationCrafter$isGlyphOnGround() {
		return this.textAnimationCrafter$glyphOnGround;
	}
}

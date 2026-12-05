package shizuku.textanimation.client.animation;

public interface GlyphItemRenderState {
	void textAnimationCrafter$setGlyph(GlyphItemInfo info, int ticks, boolean onGround);

	GlyphItemInfo textAnimationCrafter$getGlyph();

	int textAnimationCrafter$getGlyphTicks();

	boolean textAnimationCrafter$isGlyphOnGround();
}

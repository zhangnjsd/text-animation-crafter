package shizuku.textanimation.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.jspecify.annotations.NonNull;

import shizuku.textanimation.client.animation.GlyphItemInfo;
import shizuku.textanimation.client.animation.GlyphItemRegistry;
import shizuku.textanimation.client.animation.GlyphItemRenderer;
import shizuku.textanimation.client.animation.GlyphItemRenderState;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void textAnimationCrafter$extractGlyph(
		ItemEntity entity,
		ItemEntityRenderState state,
		float partialTicks,
		CallbackInfo callbackInfo
	) {
		GlyphItemInfo info = GlyphItemRegistry.get(entity.getId());
		if (info != null) {
			((GlyphItemRenderState)state).textAnimationCrafter$setGlyph(info, entity.tickCount, entity.onGround());
		}
	}

	@Inject(method = "submit", at = @At("HEAD"), cancellable = true)
	private void textAnimationCrafter$submitGlyph(
		ItemEntityRenderState state,
		@NonNull PoseStack poseStack,
		@NonNull SubmitNodeCollector submitNodeCollector,
		CameraRenderState camera,
		CallbackInfo callbackInfo
	) {
		GlyphItemRenderState glyphState = (GlyphItemRenderState)state;
		GlyphItemInfo info = glyphState.textAnimationCrafter$getGlyph();
		if (info == null) {
			return;
		}

		// A glyph is a flat slab, so the round item shadow behind it only looks wrong.
		state.shadowPieces.clear();
		state.shadowRadius = 0.0F;

		Minecraft minecraft = Minecraft.getInstance();
		GlyphItemRenderer.submit(
			minecraft.font,
			info,
			glyphState.textAnimationCrafter$getGlyphTicks(),
			minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false),
			glyphState.textAnimationCrafter$isGlyphOnGround(),
			poseStack,
			submitNodeCollector,
			state.lightCoords
		);
		callbackInfo.cancel();
	}
}

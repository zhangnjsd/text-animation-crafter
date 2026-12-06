package shizuku.textanimation.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState;
import net.minecraft.world.entity.Display;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.jspecify.annotations.NonNull;

import shizuku.textanimation.animation.TextAnimationAccessor;
import shizuku.textanimation.client.animation.AnimatedTextRenderer;
import shizuku.textanimation.client.animation.AnimatedTextRenderState;
import shizuku.textanimation.client.animation.GlyphSpawnTracker;

@Mixin(targets = "net.minecraft.client.renderer.entity.DisplayRenderer$TextDisplayRenderer")
public abstract class TextDisplayRendererMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void textAnimationCrafter$extractAnimationData(
		Display.TextDisplay entity,
		TextDisplayEntityRenderState state,
		float partialTick,
		CallbackInfo callbackInfo
	) {
		TextAnimationAccessor accessor = (TextAnimationAccessor)entity;
		Object clientState = accessor.textAnimationCrafter$getClientState();
		if (clientState == null) {
			clientState = new GlyphSpawnTracker();
			accessor.textAnimationCrafter$setClientState(clientState);
		}
		if (clientState instanceof GlyphSpawnTracker tracker) {
			tracker.setOwnerEntityId(entity.getId());
		}
		((AnimatedTextRenderState)state).textAnimationCrafter$setPlayback(accessor.textAnimationCrafter$getPlayback(), partialTick);
		((AnimatedTextRenderState)state).textAnimationCrafter$setClientState(clientState);
	}

	@Inject(method = "submitInner", at = @At("HEAD"), cancellable = true)
	private void textAnimationCrafter$submitAnimatedText(
		@NonNull TextDisplayEntityRenderState state,
		PoseStack poseStack,
		@NonNull SubmitNodeCollector submitNodeCollector,
		int lightCoords,
		float interpolationProgress,
		CallbackInfo callbackInfo
	) {
		if (AnimatedTextRenderer.submit(state, poseStack, submitNodeCollector, lightCoords, interpolationProgress)) {
			callbackInfo.cancel();
		}
	}
}

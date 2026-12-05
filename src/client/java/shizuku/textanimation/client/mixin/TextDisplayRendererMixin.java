package shizuku.textanimation.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState;
import net.minecraft.world.entity.Display;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import shizuku.textanimation.animation.TextAnimationAccessor;
import shizuku.textanimation.client.animation.AnimatedTextRenderer;
import shizuku.textanimation.client.animation.AnimatedTextRenderState;

@Mixin(targets = "net.minecraft.client.renderer.entity.DisplayRenderer$TextDisplayRenderer")
public abstract class TextDisplayRendererMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void textAnimationCrafter$extractAnimationData(
		Display.TextDisplay entity,
		TextDisplayEntityRenderState state,
		float partialTick,
		CallbackInfo callbackInfo
	) {
		((AnimatedTextRenderState)state).textAnimationCrafter$setPlayback(
			((TextAnimationAccessor)entity).textAnimationCrafter$getPlayback(),
			partialTick
		);
	}

	@Inject(method = "submitInner", at = @At("HEAD"), cancellable = true)
	private void textAnimationCrafter$submitAnimatedText(
		TextDisplayEntityRenderState state,
		PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector,
		int lightCoords,
		float interpolationProgress,
		CallbackInfo callbackInfo
	) {
		if (AnimatedTextRenderer.submit(state, poseStack, submitNodeCollector, lightCoords, interpolationProgress)) {
			callbackInfo.cancel();
		}
	}
}

package shizuku.textanimation.client.mixin;

import java.util.Optional;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import shizuku.textanimation.animation.AnimationDefinition;
import shizuku.textanimation.animation.TextAnimationPlayback;
import shizuku.textanimation.client.animation.AnimatedTextRenderState;

@Mixin(TextDisplayEntityRenderState.class)
public abstract class TextDisplayEntityRenderStateMixin implements AnimatedTextRenderState {
	@Unique
	private TextAnimationPlayback textAnimationCrafter$playback;
	@Unique
	private float textAnimationCrafter$partialTick;
	@Unique
	private Object textAnimationCrafter$clientState;

	@Override
	public void textAnimationCrafter$setPlayback(TextAnimationPlayback playback, float partialTick) {
		this.textAnimationCrafter$playback = playback;
		this.textAnimationCrafter$partialTick = partialTick;
	}

	@Override
	public void textAnimationCrafter$setClientState(Object clientState) {
		this.textAnimationCrafter$clientState = clientState;
	}

	@Override
	public Object textAnimationCrafter$getClientState() {
		return this.textAnimationCrafter$clientState;
	}

	@Override
	public Optional<AnimationDefinition> textAnimationCrafter$getDefinition() {
		return this.textAnimationCrafter$playback == null
			? Optional.empty()
			: this.textAnimationCrafter$playback.getDefinition();
	}

	@Override
	public float textAnimationCrafter$elapsedTicks() {
		Minecraft minecraft = Minecraft.getInstance();
		var level = minecraft.level;
		if (this.textAnimationCrafter$playback == null || level == null) {
			return 0.0F;
		}
		return this.textAnimationCrafter$playback.elapsedTicks(level.getGameTime(), this.textAnimationCrafter$partialTick);
	}
}

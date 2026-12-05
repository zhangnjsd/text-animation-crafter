package shizuku.textanimation.client.animation;

import java.util.Map;

import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.resources.Identifier;

import shizuku.textanimation.animation.AnimationDefinition;
import shizuku.textanimation.animation.TextAnimationProfiles;

public final class TextAnimationReloadListener extends SimpleReloadListener<Map<Identifier, AnimationDefinition>> {
	@Override
	protected Map<Identifier, AnimationDefinition> prepare(SharedState state) {
		return TextAnimationProfiles.load(state.resourceManager());
	}

	@Override
	protected void apply(Map<Identifier, AnimationDefinition> prepared, SharedState state) {
		TextAnimationProfiles.replaceProfiles(prepared);
	}
}

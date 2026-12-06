package shizuku.textanimation.mixin;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.jspecify.annotations.NonNull;

import shizuku.textanimation.TextAnimationCrafter;
import shizuku.textanimation.animation.TextAnimationAccessor;
import shizuku.textanimation.animation.TextAnimationPlayback;

@Mixin(Display.TextDisplay.class)
public abstract class TextDisplayMixin extends Entity implements TextAnimationAccessor {
	protected TextDisplayMixin(EntityType<?> entityType, Level level) {
		super(entityType, level);
	}

	@Unique
	// The vanilla STRING serializer's generic type lacks its non-null type argument annotation.
	@SuppressWarnings("null")
	private static final @NonNull EntityDataAccessor<@NonNull String> TEXT_ANIMATION_CRAFTER$ANIMATION_DATA = SynchedEntityData.defineId(
		Display.TextDisplay.class,
		EntityDataSerializers.STRING
	);

	@Unique
	// The vanilla STRING serializer's generic type lacks its non-null type argument annotation.
	@SuppressWarnings("null")
	private static final @NonNull EntityDataAccessor<@NonNull String> TEXT_ANIMATION_CRAFTER$EXIT_ANIMATION_DATA = SynchedEntityData.defineId(
		Display.TextDisplay.class,
		EntityDataSerializers.STRING
	);

	@Unique
	private static final @NonNull String TEXT_ANIMATION_CRAFTER$TAG = "text_animation";

	@Unique
	private static final @NonNull String TEXT_ANIMATION_CRAFTER$EXIT_TAG = "text_animation_exit";

	@Unique
	private final TextAnimationPlayback textAnimationCrafter$playback = new TextAnimationPlayback();

	@Unique
	private Object textAnimationCrafter$clientState;

	@Override
	public @NonNull String textAnimationCrafter$getAnimationData() {
		return this.entityData.get(TEXT_ANIMATION_CRAFTER$ANIMATION_DATA);
	}

	@Override
	public void textAnimationCrafter$setAnimationData(String data) {
		this.entityData.set(TEXT_ANIMATION_CRAFTER$ANIMATION_DATA, data == null ? "" : data);
	}

	@Override
	public @NonNull String textAnimationCrafter$getExitAnimationData() {
		return this.entityData.get(TEXT_ANIMATION_CRAFTER$EXIT_ANIMATION_DATA);
	}

	@Override
	public void textAnimationCrafter$setExitAnimationData(String data) {
		this.entityData.set(TEXT_ANIMATION_CRAFTER$EXIT_ANIMATION_DATA, data == null ? "" : data);
	}

	@Override
	public TextAnimationPlayback textAnimationCrafter$getPlayback() {
		this.textAnimationCrafter$playback.update(
			this.textAnimationCrafter$getAnimationData(),
			this.textAnimationCrafter$getExitAnimationData()
		);
		return this.textAnimationCrafter$playback;
	}

	@Override
	public Object textAnimationCrafter$getClientState() {
		return this.textAnimationCrafter$clientState;
	}

	@Override
	public void textAnimationCrafter$setClientState(Object state) {
		this.textAnimationCrafter$clientState = state;
	}

	@Inject(method = "defineSynchedData", at = @At("TAIL"))
	private void textAnimationCrafter$defineAnimationData(SynchedEntityData.Builder data, CallbackInfo callbackInfo) {
		data.define(TEXT_ANIMATION_CRAFTER$ANIMATION_DATA, "");
		data.define(TEXT_ANIMATION_CRAFTER$EXIT_ANIMATION_DATA, "");
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void textAnimationCrafter$readAnimationData(ValueInput input, CallbackInfo callbackInfo) {
		this.textAnimationCrafter$setAnimationData(input.getStringOr(TEXT_ANIMATION_CRAFTER$TAG, ""));
		this.textAnimationCrafter$setExitAnimationData(input.getStringOr(TEXT_ANIMATION_CRAFTER$EXIT_TAG, ""));
		this.textAnimationCrafter$readLegacyJsonText(input);
	}

	@Unique
	private void textAnimationCrafter$readLegacyJsonText(ValueInput input) {
		String raw = input.getStringOr("text", "").stripLeading();
		if (!raw.startsWith("{") && !raw.startsWith("[")) {
			return;
		}
		try {
			Component parsed = ComponentSerialization.CODEC
				.parse(JsonOps.INSTANCE, JsonParser.parseString(raw))
				.result()
				.orElse(null);
			if (parsed != null) {
				((Display.TextDisplay) (Object) this).setText(parsed);
			}
		} catch (RuntimeException exception) {
			TextAnimationCrafter.LOGGER.warn("Failed to parse legacy JSON display entity text {}", raw, exception);
		}
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void textAnimationCrafter$writeAnimationData(ValueOutput output, CallbackInfo callbackInfo) {
		output.putString(TEXT_ANIMATION_CRAFTER$TAG, this.textAnimationCrafter$getAnimationData());
		output.putString(TEXT_ANIMATION_CRAFTER$EXIT_TAG, this.textAnimationCrafter$getExitAnimationData());
	}
}

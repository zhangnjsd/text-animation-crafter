package shizuku.textanimation.client.animation;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.NonNull;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

import shizuku.textanimation.animation.AnimationDefinition;
import shizuku.textanimation.animation.PhysicsFallTrack;

/** Draws one grapheme as a thin two-sided slab at the origin of a spawned item entity. */
public final class GlyphItemRenderer {
	private static final float FONT_SCALE = 0.025F;
	private static final float UPRIGHT_HEIGHT = 0.125F;
	/**
	 * The item entity origin is the bottom of its 0.25 box, so a resting entity already sits on the
	 * surface. A lying glyph only needs to clear the block by more than its own half thickness, which
	 * is 0.5 font units (0.0125 blocks), to keep both faces out of the surface.
	 */
	private static final float FLAT_HEIGHT = 0.02F;
	private static final float FACE_OFFSET = 0.5F;
	private static final float SETTLE_TICKS = 5.0F;

	private GlyphItemRenderer() {
	}

	public static void submit(
		@NonNull Font font,
		@NonNull GlyphItemInfo info,
		int ticks,
		float partialTick,
		boolean onGround,
		@NonNull PoseStack poseStack,
		@NonNull SubmitNodeCollector collector,
		int lightCoords
	) {
		PhysicsFallTrack track = info.track();
		PhysicsFallTrack.Materialize materialize = track.materialize();
		float age = ticks + partialTick;
		float progress = info.materialized() || materialize.duration() <= 0.0F
			? 1.0F
			: clamp(age / materialize.duration(), 0.0F, 1.0F);
		float eased = track.easing().apply(progress);
		float scale = lerp(materialize.fromScale(), materialize.toScale(), eased);
		float opacity = lerp(materialize.fromOpacity(), materialize.toOpacity(), eased) * fadeOut(info, partialTick);
		if (scale <= 0.0F || opacity <= 0.0F || !isPositive(info.trackScale())) {
			return;
		}

		float settle = settle(info, ticks, partialTick);
		float displayScale = info.displayScale();
		Quaternionf yaw = Axis.YP.rotationDegrees(info.yawDegrees());
		Quaternionf tip = info.tipAngle() > 0.0F ? tipRotation(info, info.tipAngle()) : null;
		// The glyph continues from the pose the display left it in, so the handoff is seamless even
		// when another track still rotates or scales it.
		Quaternionf tumble = new Quaternionf(info.initialRotation());
		Quaternionf flat = new Quaternionf(yaw);
		if (tip != null) {
			tumble.mul(tip);
			flat.mul(tip);
		}
		tumble.mul(new Quaternionf().rotationXYZ(
			radians((track.spin().x() + info.spinJitter().x()) * age),
			radians((track.spin().y() + info.spinJitter().y()) * age),
			radians((track.spin().z() + info.spinJitter().z()) * age)
		));
		flat.mul(Axis.XP.rotationDegrees(-90.0F));
		Quaternionf rotation = new Quaternionf(tumble).slerp(flat, settle);

		poseStack.pushPose();
		poseStack.translate(0.0F, lerp(UPRIGHT_HEIGHT * displayScale, FLAT_HEIGHT, settle), 0.0F);
		poseStack.mulPose(new Matrix4f().rotation(rotation));
		poseStack.scale(scale, scale, scale);
		poseStack.scale(info.trackScale().x(), info.trackScale().y(), info.trackScale().z());
		poseStack.scale(FONT_SCALE * displayScale, -FONT_SCALE * displayScale, FONT_SCALE * displayScale);
		poseStack.translate(-info.advance() / 2.0F, 2.5F, 0.0F);

		int color = ((int)((info.baseAlpha() & 0xFF) * opacity) << 24) | 0xFFFFFF;
		Font.PreparedText preparedText = font.prepareText(info.sequence(), 0.0F, 0.0F, color, info.shadow(), false, 0);
		List<@NonNull TextRenderable> renderables = new ArrayList<>();
		preparedText.visit(new Font.GlyphVisitor() {
			@Override
			public void acceptGlyph(final TextRenderable.@NonNull Styled glyph) {
				renderables.add(glyph);
			}

			@Override
			public void acceptEffect(final @NonNull TextRenderable effect) {
				renderables.add(effect);
			}
		});
		for (TextRenderable renderable : renderables) {
			submitFaces(renderable, info.displayMode(), lightCoords, poseStack, collector);
		}
		poseStack.popPose();
	}

	private static void submitFaces(
		@NonNull TextRenderable renderable,
		Font.@NonNull DisplayMode displayMode,
		int lightCoords,
		@NonNull PoseStack poseStack,
		@NonNull SubmitNodeCollector collector
	) {
		RenderType renderType = renderable.renderType(displayMode);
		collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
			Matrix4f base = new Matrix4f(pose.pose());
			renderable.render(new Matrix4f(base).translate(0.0F, 0.0F, FACE_OFFSET), buffer, lightCoords, false);
			// The glyph centre sits on the entity origin, so flipping around Y mirrors the back face upright.
			renderable.render(
				new Matrix4f(base).translate(0.0F, 0.0F, -FACE_OFFSET).rotateY((float)Math.PI),
				buffer,
				lightCoords,
				false
			);
		});
	}

	/** Fades the glyph out over the last {@code fade} ticks of its time on the ground. */
	private static float fadeOut(GlyphItemInfo info, float partialTick) {
		float fade = info.track().fade();
		if (fade <= 0.0F) {
			return 1.0F;
		}
		float remaining = info.track().restTime() - (info.landedTicks() + partialTick);
		return clamp(remaining / fade, 0.0F, 1.0F);
	}

	private static float settle(GlyphItemInfo info, int ticks, float partialTick) {
		int landTick = info.landTick();
		if (landTick < 0) {
			// Landing is recorded by the entity tick, so a slab never snaps flat before its settle starts.
			return 0.0F;
		}
		float progress = clamp((ticks + partialTick - landTick) / SETTLE_TICKS, 0.0F, 1.0F);
		return progress * progress * (3.0F - 2.0F * progress);
	}

	/**
	 * Rolls the glyph towards the side that has no block under it. A lying glyph spans its own X and
	 * Z axes, where the depth direction is -Z, so the roll turns about the horizontal axis across the
	 * tipping direction.
	 */
	private static Quaternionf tipRotation(GlyphItemInfo info, float tipAngle) {
		Vector3f direction = new Vector3f(info.tipWidth(), 0.0F, -info.tipDepth());
		if (direction.lengthSquared() < 1.0E-6F) {
			direction.set(1.0F, 0.0F, 0.0F);
		}
		direction.normalize();
		Vector3f axis = new Vector3f(-direction.z, 0.0F, direction.x);
		return new Quaternionf().rotationAxis(-radians(tipAngle), axis);
	}

	private static boolean isPositive(AnimationDefinition.Vector vector) {
		return vector.x() > 0.0F && vector.y() > 0.0F && vector.z() > 0.0F;
	}

	private static float radians(float degrees) {
		return (float)Math.toRadians(degrees);
	}

	private static float lerp(float from, float to, float progress) {
		return from + (to - from) * progress;
	}

	private static float clamp(float value, float min, float max) {
		return Math.max(min, Math.min(max, value));
	}
}

package shizuku.textanimation.client.animation;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

import shizuku.textanimation.animation.TextAnimationAccessor;

/** Client-side lookup from item entity id to the glyph it should draw. */
public final class GlyphItemRegistry {
	private static final Map<Integer, GlyphItemInfo> ENTRIES = new ConcurrentHashMap<>();

	private GlyphItemRegistry() {
	}

	public static void register(int entityId, GlyphItemInfo info) {
		ENTRIES.put(entityId, info);
	}

	public static GlyphItemInfo get(int entityId) {
		return ENTRIES.get(entityId);
	}

	public static boolean isGlyph(int entityId) {
		return ENTRIES.containsKey(entityId);
	}

	public static void remove(int entityId) {
		ENTRIES.remove(entityId);
	}

	public static void clear() {
		ENTRIES.clear();
	}

	/** Forgets entities that vanished and retires the ones that reached their lifetime. */
	public static void prune(ClientLevel level) {
		long wallMillis = System.currentTimeMillis();
		Iterator<Map.Entry<Integer, GlyphItemInfo>> iterator = ENTRIES.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<Integer, GlyphItemInfo> entry = iterator.next();
			Entity entity = level.getEntity(entry.getKey());
			if (entity == null || entity.isRemoved()) {
				iterator.remove();
				continue;
			}

			GlyphItemInfo info = entry.getValue();
			if (isOrphaned(level, info)) {
				// The display that released this glyph is gone or was replaced, so its glyphs must go too.
				level.removeEntity(entry.getKey(), Entity.RemovalReason.DISCARDED);
				iterator.remove();
				continue;
			}

			int restTicks = Math.round(info.track().restTime());
			// The lifetime counts the ticks spent on a surface, so a glyph that tips off an edge and
			// falls again keeps the time it already used up. Entities that never tick are retired by
			// wall clock.
			boolean expired = info.landedTicks() >= restTicks
				|| wallMillis - info.spawnMillis() > restTicks * 50L + 5000L;
			if (expired) {
				level.removeEntity(entry.getKey(), Entity.RemovalReason.DISCARDED);
				iterator.remove();
			}
		}
	}

	/** True when the owning display no longer exists or no longer owns this glyph group. */
	private static boolean isOrphaned(ClientLevel level, GlyphItemInfo info) {
		if (info.ownerEntityId() < 0) {
			return false;
		}
		Entity owner = level.getEntity(info.ownerEntityId());
		if (owner == null || owner.isRemoved() || !(owner instanceof TextAnimationAccessor accessor)) {
			return true;
		}
		return !(accessor.textAnimationCrafter$getClientState() instanceof GlyphSpawnTracker tracker)
			|| tracker.groupId() != info.groupId();
	}

	public static void removeGroup(ClientLevel level, int groupId) {
		Iterator<Map.Entry<Integer, GlyphItemInfo>> iterator = ENTRIES.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<Integer, GlyphItemInfo> entry = iterator.next();
			if (entry.getValue().groupId() == groupId) {
				level.removeEntity(entry.getKey(), Entity.RemovalReason.DISCARDED);
				iterator.remove();
			}
		}
	}
}

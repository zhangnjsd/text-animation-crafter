package shizuku.textanimation.animation;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.Display;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Checks the command block test sets in {@code docs/command-block-test-sets.md}: every summon
 * command must be valid NBT, its text must be readable by the game, its animation values must
 * resolve to a playable timeline, and the sets must cover every feature of the mod. The Chinese
 * copy in {@code docs/command-block-test-sets_zh.md} has to carry the same commands.
 */
public class CommandBlockSetsTest {
	private static final Path DOC = Path.of("docs", "command-block-test-sets.md");
	private static final Path DOC_ZH = Path.of("docs", "command-block-test-sets_zh.md");
	private static final Path PRESET_DIR = Path.of("src", "client", "resources", "assets", "text-animation-crafter", "text_animation");
	private static final String SUMMON_PREFIX = "/summon text_display ~ ~2 ~ ";
	private static final Pattern HEADING = Pattern.compile("^## ([A-Z]) ");
	private static final Pattern OVERVIEW = Pattern.compile("^\\| ([A-Z]) \\| `([a-z_]+)` \\| (\\d+) \\|");
	private static final Pattern ROW = Pattern.compile("^\\| \\d+ \\| `(/summon [^`]+)`");
	private static final Pattern KILL = Pattern.compile("^/kill @e\\[type=text_display,tag=([a-z_]+)\\]$");

	private record TestSet(String id, List<String> kills, List<String> commands) {}

	/** The component codec reads game registries, so the game has to be bootstrapped first. */
	@BeforeClass
	public static void bootstrapGame() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static List<String> lines(Path doc) throws IOException {
		assertTrue("missing " + doc, Files.isRegularFile(doc));
		return Files.readAllLines(doc);
	}

	private static List<TestSet> sets() throws IOException {
		return sets(DOC);
	}

	private static List<TestSet> sets(Path doc) throws IOException {
		List<TestSet> sets = new ArrayList<>();
		String id = null;
		List<String> kills = new ArrayList<>();
		List<String> commands = new ArrayList<>();
		for (String line : lines(doc)) {
			Matcher heading = HEADING.matcher(line);
			if (heading.find()) {
				if (id != null) {
					sets.add(new TestSet(id, List.copyOf(kills), List.copyOf(commands)));
				}
				id = heading.group(1);
				kills = new ArrayList<>();
				commands = new ArrayList<>();
				continue;
			}
			if (id == null) {
				continue;
			}
			Matcher kill = KILL.matcher(line);
			if (kill.matches()) {
				kills.add(kill.group(1));
				continue;
			}
			Matcher row = ROW.matcher(line);
			if (row.find()) {
				commands.add(row.group(1));
			}
		}
		if (id != null) {
			sets.add(new TestSet(id, List.copyOf(kills), List.copyOf(commands)));
		}
		return sets;
	}

	private static Map<String, Integer> overviewCounts() throws IOException {
		return overviewCounts(DOC);
	}

	private static Map<String, Integer> overviewCounts(Path doc) throws IOException {
		Map<String, Integer> counts = new LinkedHashMap<>();
		for (String line : lines(doc)) {
			Matcher overview = OVERVIEW.matcher(line);
			if (overview.find()) {
				counts.put(overview.group(1), Integer.parseInt(overview.group(3)));
			}
		}
		return counts;
	}

	private static Set<String> presetNames() throws IOException {
		try (Stream<Path> files = Files.list(PRESET_DIR)) {
			Set<String> names = new LinkedHashSet<>();
			files.filter(path -> path.getFileName().toString().endsWith(".json"))
				.map(path -> path.getFileName().toString().replace(".json", ""))
				.sorted()
				.forEach(names::add);
			return names;
		}
	}

	private static CompoundTag nbt(String command) throws Exception {
		assertTrue("not a summon command: " + command, command.startsWith(SUMMON_PREFIX));
		return TagParser.parseCompoundFully(Objects.requireNonNull(command.substring(SUMMON_PREFIX.length())));
	}

	private static Component text(String command, Tag text) {
		assertNotNull("no text field: " + command, text);
		DataResult<Component> result;
		if (text.getId() == Tag.TAG_STRING) {
			JsonElement json = JsonParser.parseString(((StringTag) text).value().stripLeading());
			result = ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, json);
		} else {
			result = ComponentSerialization.CODEC.parse(NbtOps.INSTANCE, text);
		}
		assertFalse("unreadable text in " + command + ": " + result.error().map(error -> error.toString()).orElse(""),
			result.error().isPresent());
		return result.result().orElseThrow();
	}

	@SuppressWarnings("null")
	private static boolean acceptsTag(Codec<?> codec, String value) {
		return codec.parse(NbtOps.INSTANCE, StringTag.valueOf(Objects.requireNonNull(value))).error().isEmpty();
	}

	private static AnimationDefinition definition(String command, String value) throws IOException {
		if (value.startsWith("{")) {
			return AnimationDefinition.parse(value);
		}
		String name = value.substring(value.lastIndexOf(':') + 1);
		Path file = PRESET_DIR.resolve(name + ".json");
		assertTrue("unknown preset " + value + " in " + command, Files.isRegularFile(file));
		return AnimationDefinition.parse(Files.readString(file));
	}

	private static List<String> commandsOf(String id) throws IOException {
		for (TestSet set : sets()) {
			if (set.id().equals(id)) {
				return set.commands();
			}
		}
		throw new AssertionError("no set " + id);
	}

	@Test
	public void everySetClearsItsOwnTagAndKeepsItOnEveryEntity() throws Exception {
		Set<String> tags = new LinkedHashSet<>();
		for (TestSet set : sets()) {
			assertEquals("set " + set.id() + " must have exactly one kill command", 1, set.kills().size());
			String tag = set.kills().get(0);
			assertTrue("duplicate tag " + tag, tags.add(tag));
			assertFalse("set " + set.id() + " has no command", set.commands().isEmpty());
			for (String command : set.commands()) {
				CompoundTag nbt = nbt(command);
				ListTag entityTags = nbt.getList("Tags").orElseThrow();
				assertEquals("tags of " + command, 1, entityTags.size());
				assertEquals("tag of " + command, tag, entityTags.getString(0).orElseThrow());
			}
		}
	}

	@Test
	public void everySummonCommandIsValidNbtWithAReadableText() throws Exception {
		for (TestSet set : sets()) {
			for (String command : set.commands()) {
				CompoundTag nbt = nbt(command);
				assertNotNull("no text: " + command, text(command, nbt.get("text")));
				assertTrue("no alignment: " + command, nbt.contains("alignment"));
				assertTrue("no billboard: " + command, nbt.contains("billboard"));
			}
		}
	}

	@Test
	public void everyAnimationValueResolvesAndComposes() throws Exception {
		for (TestSet set : sets()) {
			for (String command : set.commands()) {
				CompoundTag nbt = nbt(command);
				String entrance = nbt.getString("text_animation").orElse(null);
				String exit = nbt.getString("text_animation_exit").orElse(null);
				assertTrue("no animation at all: " + command, entrance != null || exit != null);
				AnimationDefinition entranceDefinition = entrance == null ? null : definition(command, entrance);
				AnimationDefinition exitDefinition = exit == null ? null : definition(command, exit);
				AnimationDefinition combined = AnimationDefinition.compose(entranceDefinition, exitDefinition);
				assertNotNull("empty timeline: " + command, combined);
				assertFalse("empty timeline: " + command, combined.tracks().isEmpty());
			}
		}
	}

	@Test
	public void everyDisplayOptionIsAcceptedByTheGame() throws Exception {
		for (TestSet set : sets()) {
			for (String command : set.commands()) {
				CompoundTag nbt = nbt(command);
				String billboard = nbt.getString("billboard").orElseThrow();
				assertTrue("unknown billboard " + billboard + " in " + command,
					acceptsTag(Display.BillboardConstraints.CODEC, billboard));
				String alignment = nbt.getString("alignment").orElseThrow();
				assertTrue("unknown alignment " + alignment + " in " + command,
					acceptsTag(Display.TextDisplay.Align.CODEC, alignment));
				int opacity = nbt.getInt("text_opacity").orElseThrow();
				assertTrue("text_opacity out of range in " + command, opacity >= 0 && opacity <= 255);
			}
		}
	}

	@Test
	public void theOverviewTableMatchesTheCommands() throws Exception {
		Map<String, Integer> counts = overviewCounts();
		List<TestSet> sets = sets();
		assertEquals("number of sets", sets.size(), counts.size());
		for (TestSet set : sets()) {
			assertEquals("overview count of set " + set.id(), Integer.valueOf(set.commands().size()), counts.get(set.id()));
		}
	}

	@Test
	public void theChineseCopyCarriesTheSameCommands() throws IOException {
		assertEquals("the Chinese copy drifted from the English one", sets(), sets(DOC_ZH));
		assertEquals("the Chinese overview drifted from the English one", overviewCounts(), overviewCounts(DOC_ZH));
	}

	@Test
	public void theSetsCoverEveryPreset() throws Exception {
		String entrance = String.join("\n", commandsOf("A"));
		String exit = String.join("\n", commandsOf("B"));
		for (String preset : presetNames()) {
			assertTrue("set A misses preset " + preset, entrance.contains("text_animation:\"" + preset + "\""));
			assertTrue("set B misses preset " + preset, exit.contains("text_animation_exit:\"" + preset + "\""));
		}
	}

	@Test
	public void theSetsCoverEveryTrackType() throws Exception {
		String commands = String.join("\n", commandsOf("E"));
		for (AnimationDefinition.TrackType type : AnimationDefinition.TrackType.values()) {
			assertTrue("set E misses track type " + type.id(), commands.contains("\"type\":\"" + type.id() + "\""));
		}
	}

	@Test
	public void theSetsCoverTheSixtySevenFields() throws Exception {
		String commands = String.join("\n", commandsOf("M"));
		for (String key : List.of("\"type\":\"67\"", "\"mode\":\"transition\"", "\"mode\":\"swing\"", "\"direction\":",
			"\"axis\":", "\"anchor\":", "\"stretch\":", "\"from\":", "\"to\":", "\"spring\":", "\"decay\":", "\"frequency\":", "\"phase\":")) {
			assertTrue("set M misses " + key, commands.contains(key));
		}
	}

	@Test
	public void theSetsCoverEveryWaveProperty() throws Exception {
		String commands = String.join("\n", commandsOf("F"));
		for (AnimationDefinition.WaveProperty property : AnimationDefinition.WaveProperty.values()) {
			String id = property.name().toLowerCase(Locale.ROOT);
			assertTrue("set F misses wave property " + id, commands.contains("\"property\":\"" + id + "\""));
		}
	}

	@Test
	public void theSetsCoverEveryEasing() throws Exception {
		String commands = String.join("\n", commandsOf("G"));
		for (Easing easing : Easing.values()) {
			String id = easing.name().toLowerCase(Locale.ROOT);
			assertTrue("set G misses easing " + id, commands.contains("\"easing\":\"" + id + "\""));
		}
	}

	@Test
	public void theSetsCoverEveryCharacterOrder() throws Exception {
		String commands = String.join("\n", commandsOf("H"));
		for (AnimationOrder order : AnimationOrder.values()) {
			String id = order.name().toLowerCase(Locale.ROOT);
			assertTrue("set H misses order " + id, commands.contains("\"order\":\"" + id + "\""));
		}
	}

	@Test
	public void theSetsCoverEveryTrackRole() throws Exception {
		String commands = String.join("\n", commandsOf("D"));
		for (Phase phase : Phase.values()) {
			String id = phase.name().toLowerCase(Locale.ROOT);
			assertTrue("set D misses role " + id, commands.contains("\"role\":\"" + id + "\""));
		}
	}

	@Test
	public void theSetsCoverTheTimelineAndPhysicsFields() throws Exception {
		String timing = String.join("\n", commandsOf("I"));
		for (String key : List.of("\"loop\":true", "\"ping_pong\":true", "\"delay\":", "\"speed\":0.5", "\"speed\":2")) {
			assertTrue("set I misses " + key, timing.contains(key));
		}
		String physics = String.join("\n", commandsOf("J"));
		for (String key : List.of("\"hold\":", "\"detach\":", "\"drop\":", "\"lifetime\":", "\"fade\":", "\"jitter\":",
			"\"drift\":", "\"spin\":", "\"initial_velocity\":", "\"materialize\":", "\"order\":")) {
			assertTrue("set J misses " + key, physics.contains(key));
		}
	}
}

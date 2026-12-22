package dev.anomz.tieredcrucibles;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.anomz.tieredcrucibles.compat.kubejs.KubeJSCompat;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;

public final class CustomTiers {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Map<String, SoundType> SOUNDS = Map.of(
            "stone", SoundType.STONE, "metal", SoundType.METAL, "copper", SoundType.COPPER,
            "netherite", SoundType.NETHERITE_BLOCK, "wood", SoundType.WOOD, "glass", SoundType.GLASS,
            "deepslate", SoundType.DEEPSLATE, "amethyst", SoundType.AMETHYST);
    private static final List<String> TOOLS = List.of("none", "stone", "iron", "diamond");
    private static final String TINT_TEXTURE = "minecraft:block/iron_block";
    private static final Codec<Integer> COLOR = Codec.STRING.comapFlatMap(
            s -> s.matches("#?[0-9a-fA-F]{6}") ? DataResult.success(Integer.parseInt(s.replace("#", ""), 16))
                    : DataResult.error(() -> "color '" + s + "' must be a hex color like \"#8B1A1A\""),
            c -> String.format("#%06X", c));

    private record Textures(String side, Optional<String> top, Optional<String> bottom, Optional<String> inside) {
        static final Codec<Textures> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("side").forGetter(Textures::side),
                Codec.STRING.optionalFieldOf("top").forGetter(Textures::top),
                Codec.STRING.optionalFieldOf("bottom").forGetter(Textures::bottom),
                Codec.STRING.optionalFieldOf("inside").forGetter(Textures::inside)
        ).apply(i, Textures::new));
    }

    private record Definition(String id, Optional<String> name, Optional<String> after, int capacity, double speed,
                              int energyPerTick, Optional<Textures> textures, Optional<Integer> color, Optional<String> recipe, float strength,
                              float resistance, String sound, String tool, boolean fireResistant,
                              Optional<String> requiredMod) {
        static final Codec<Definition> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.validate(s -> s.matches("[a-z0-9_]+") ? DataResult.success(s)
                        : DataResult.error(() -> "id '" + s + "' may only use a-z, 0-9 and _")).fieldOf("id").forGetter(Definition::id),
                Codec.STRING.optionalFieldOf("name").forGetter(Definition::name),
                Codec.STRING.optionalFieldOf("after").forGetter(Definition::after),
                Codec.intRange(1000, 1_000_000).optionalFieldOf("capacity", 8000).forGetter(Definition::capacity),
                Codec.doubleRange(0, 1000).optionalFieldOf("speed", 2.0).forGetter(Definition::speed),
                Codec.intRange(0, 1_000_000).optionalFieldOf("energy_per_tick", 0).forGetter(Definition::energyPerTick),
                Textures.CODEC.optionalFieldOf("textures").forGetter(Definition::textures),
                COLOR.optionalFieldOf("color").forGetter(Definition::color),
                Codec.STRING.optionalFieldOf("recipe").forGetter(Definition::recipe),
                Codec.floatRange(0, 10_000).optionalFieldOf("strength", 5f).forGetter(Definition::strength),
                Codec.floatRange(0, 10_000).optionalFieldOf("resistance", 6f).forGetter(Definition::resistance),
                Codec.STRING.optionalFieldOf("sound", "metal").forGetter(Definition::sound),
                Codec.STRING.optionalFieldOf("tool", "stone").forGetter(Definition::tool),
                Codec.BOOL.optionalFieldOf("fire_resistant", false).forGetter(Definition::fireResistant),
                Codec.STRING.optionalFieldOf("required_mod").forGetter(Definition::requiredMod)
        ).apply(i, Definition::new));
    }

    private static final List<Definition> LOADED = new ArrayList<>();

    private static Path dir() {
        return FMLPaths.CONFIGDIR.get().resolve(TieredCrucibles.MOD_ID);
    }

    static void load() {
        Path file = dir().resolve("custom_tiers.json");
        String source = "config/tieredcrucibles/custom_tiers.json";
        try {
            Files.createDirectories(dir());
            Files.writeString(dir().resolve("custom_tiers.example.json"), EXAMPLE);
            if (Files.notExists(file)) Files.writeString(file, "{\n  \"tiers\": []\n}\n");
            JsonElement json = JsonParser.parseString(Files.readString(file));
            if (!json.isJsonObject() || !(json.getAsJsonObject().get("tiers") instanceof JsonArray tiers)) {
                throw new IllegalStateException(source + ": expected an object with a \"tiers\" list");
            }
            for (JsonElement tier : tiers) add(source, tier);
            loadFolder();
            if (ModList.get().isLoaded("kubejs")) KubeJSCompat.postTierEvent();
            generatePacks();
        } catch (IOException e) {
            throw new UncheckedIOException("Tiered Crucibles could not read or write config/tieredcrucibles", e);
        }
    }

    private static void loadFolder() throws IOException {
        Path folder = dir().resolve("crucibles");
        Files.createDirectories(folder);
        List<Map.Entry<String, Definition>> pending = new ArrayList<>();
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".json")).sorted().toList()) {
                String name = file.getFileName().toString();
                String source = "config/tieredcrucibles/crucibles/" + name;
                if (!(JsonParser.parseString(Files.readString(file)) instanceof JsonObject json)) {
                    throw new IllegalStateException(source + ": expected a JSON object");
                }
                if (!json.has("id")) json.addProperty("id", name.substring(0, name.length() - 5));
                pending.add(Map.entry(source, parse(source, json)));
            }
        }
        while (!pending.isEmpty()) {
            int before = pending.size();
            pending.removeIf(e -> {
                if (e.getValue().after().map(a -> CrucibleTier.byName(a) == null).orElse(false)) return false;
                register(e.getKey(), e.getValue());
                return true;
            });
            if (pending.size() == before) register(pending.get(0).getKey(), pending.get(0).getValue());
        }
    }

    public static void add(String source, JsonElement json) {
        register(source, parse(source, json));
    }

    private static Definition parse(String source, JsonElement json) {
        return Definition.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow(msg -> new IllegalStateException(source + ": " + msg));
    }

    private static void register(String source, Definition def) {
        CrucibleTier after = null;
        if (def.after().isPresent()) {
            after = CrucibleTier.byName(def.after().get());
            if (after == null) fail(source, def, "'after' names unknown tier '" + def.after().get() + "'");
        }
        SoundType sound = SOUNDS.get(def.sound());
        if (sound == null) fail(source, def, "unknown sound '" + def.sound() + "', use one of " + SOUNDS.keySet());
        if (!TOOLS.contains(def.tool())) fail(source, def, "unknown tool '" + def.tool() + "', use one of " + TOOLS);
        if (def.textures().isEmpty() && def.color().isEmpty()) fail(source, def, "needs 'textures', 'color' or both");
        CrucibleTier.add(new CrucibleTier(def.id(), def.capacity(), def.speed(), def.energyPerTick(), def.requiredMod().orElse(null),
                def.strength(), def.resistance(), sound, MapColor.STONE, def.fireResistant(), true, def.color().orElse(-1)), after);
        LOADED.add(def);
    }

    private static void fail(String source, Definition def, String message) {
        throw new IllegalStateException(source + ", tier '" + def.id() + "': " + message);
    }

    private static void generatePacks() throws IOException {
        Path root = dir().resolve("generated");
        if (Files.exists(root)) {
            try (Stream<Path> walk = Files.walk(root)) {
                for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
            }
        }
        if (LOADED.isEmpty()) return;

        Path assets = root.resolve("resources");
        Path data = root.resolve("data");
        write(assets.resolve("pack.mcmeta"), packMeta(34));
        write(data.resolve("pack.mcmeta"), packMeta(48));

        JsonObject lang = new JsonObject();
        JsonArray pickaxe = new JsonArray();
        for (Definition def : LOADED) {
            String block = def.id() + "_crucible";
            String name = def.name().orElse(Character.toUpperCase(def.id().charAt(0)) + def.id().substring(1).replace('_', ' ') + " Crucible");
            lang.addProperty("block.tieredcrucibles." + block, name);
            lang.addProperty("tier.tieredcrucibles." + def.id(), name.endsWith(" Crucible") ? name.substring(0, name.length() - 9) : name);

            Path a = assets.resolve("assets/tieredcrucibles");
            write(a.resolve("blockstates/" + block + ".json"), obj("variants", obj("", obj("model", "tieredcrucibles:block/" + block))));
            Textures t = def.textures().orElse(new Textures(TINT_TEXTURE, Optional.empty(), Optional.empty(), Optional.empty()));
            JsonObject textures = new JsonObject();
            textures.addProperty("side", t.side());
            textures.addProperty("top", t.top().orElse(t.side()));
            textures.addProperty("bottom", t.bottom().orElse(t.side()));
            textures.addProperty("inside", t.inside().orElse(t.side()));
            JsonObject model = obj("parent", "tieredcrucibles:block/crucible_base");
            model.add("textures", textures);
            write(a.resolve("models/block/" + block + ".json"), model);
            write(a.resolve("models/item/" + block + ".json"), obj("parent", "tieredcrucibles:block/" + block));

            Path d = data.resolve("data/tieredcrucibles");
            write(d.resolve("loot_table/blocks/" + block + ".json"), lootTable(block));
            def.recipe().ifPresent(material -> write(d.resolve("recipe/" + block + ".json"), recipe(def, material)));

            pickaxe.add("tieredcrucibles:" + block);
            if (!def.tool().equals("none")) {
                Path tag = data.resolve("data/minecraft/tags/block/needs_" + def.tool() + "_tool.json");
                JsonObject existing = Files.exists(tag) ? JsonParser.parseString(Files.readString(tag)).getAsJsonObject() : obj("values", new JsonArray());
                existing.getAsJsonArray("values").add("tieredcrucibles:" + block);
                write(tag, existing);
            }
        }
        write(assets.resolve("assets/tieredcrucibles/lang/en_us.json"), lang);
        write(data.resolve("data/minecraft/tags/block/mineable/pickaxe.json"), obj("values", pickaxe));
    }

    private static JsonObject recipe(Definition def, String material) {
        JsonArray conditions = new JsonArray();
        def.requiredMod().ifPresent(mod -> {
            JsonObject c = obj("type", "neoforge:mod_loaded");
            c.addProperty("modid", mod);
            conditions.add(c);
        });
        JsonObject enabled = obj("type", "tieredcrucibles:tier_enabled");
        enabled.addProperty("tier", def.id());
        conditions.add(enabled);

        JsonObject below = obj("type", "tieredcrucibles:crucible_below");
        below.addProperty("tier", def.id());
        JsonObject key = new JsonObject();
        key.add("X", material.startsWith("#") ? obj("tag", material.substring(1)) : obj("item", material));
        key.add("C", below);
        JsonArray pattern = new JsonArray();
        pattern.add("X X");
        pattern.add("XCX");
        pattern.add("XXX");

        JsonObject recipe = new JsonObject();
        recipe.add("neoforge:conditions", conditions);
        recipe.addProperty("type", "minecraft:crafting_shaped");
        recipe.addProperty("category", "misc");
        recipe.add("pattern", pattern);
        recipe.add("key", key);
        recipe.add("result", obj("id", "tieredcrucibles:" + def.id() + "_crucible"));
        return recipe;
    }

    private static JsonObject lootTable(String block) {
        JsonObject entry = obj("type", "minecraft:item");
        entry.addProperty("name", "tieredcrucibles:" + block);
        JsonArray entries = new JsonArray();
        entries.add(entry);
        JsonArray conditions = new JsonArray();
        conditions.add(obj("condition", "minecraft:survives_explosion"));
        JsonObject pool = new JsonObject();
        pool.addProperty("rolls", 1);
        pool.add("entries", entries);
        pool.add("conditions", conditions);
        JsonArray pools = new JsonArray();
        pools.add(pool);
        JsonObject table = obj("type", "minecraft:block");
        table.add("pools", pools);
        return table;
    }

    private static JsonObject packMeta(int format) {
        JsonObject pack = new JsonObject();
        pack.addProperty("pack_format", format);
        pack.addProperty("description", "Tiered Crucibles custom tiers");
        return obj("pack", pack);
    }

    private static JsonObject obj(String key, String value) {
        JsonObject o = new JsonObject();
        o.addProperty(key, value);
        return o;
    }

    private static JsonObject obj(String key, JsonElement value) {
        JsonObject o = new JsonObject();
        o.add(key, value);
        return o;
    }

    private static void write(Path path, JsonElement json) {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(json));
        } catch (IOException e) {
            throw new UncheckedIOException("Tiered Crucibles could not write " + path, e);
        }
    }

    static void addPacks(AddPackFindersEvent event) {
        if (LOADED.isEmpty()) return;
        boolean client = event.getPackType() == PackType.CLIENT_RESOURCES;
        Path path = dir().resolve("generated").resolve(client ? "resources" : "data");
        PackLocationInfo info = new PackLocationInfo("tieredcrucibles_custom_tiers",
                Component.literal("Tiered Crucibles custom tiers"), PackSource.BUILT_IN, Optional.empty());
        Pack pack = Pack.readMetaAndCreate(info, new PathPackResources.PathResourcesSupplier(path), event.getPackType(),
                new PackSelectionConfig(true, Pack.Position.TOP, false));
        if (pack == null) {
            throw new IllegalStateException("Tiered Crucibles could not load its generated pack at " + path);
        }
        event.addRepositorySource(consumer -> consumer.accept(pack));
    }

    private static final String EXAMPLE = """
            {
              "tiers": [
                {
                  "id": "obsidian",
                  "name": "Obsidian Crucible",
                  "after": "diamond",
                  "capacity": 24000,
                  "speed": 5.0,
                  "energy_per_tick": 0,
                  "textures": {
                    "side": "minecraft:block/obsidian",
                    "inside": "minecraft:block/crying_obsidian"
                  },
                  "recipe": "#c:obsidians",
                  "strength": 25,
                  "resistance": 1200,
                  "sound": "stone",
                  "tool": "diamond",
                  "fire_resistant": true
                }
              ]
            }
            """;

    private CustomTiers() {}
}

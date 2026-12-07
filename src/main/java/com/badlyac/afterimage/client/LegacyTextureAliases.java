package com.badlyac.afterimage.client;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps a post-Flattening (1.13+) block/item texture stem to its pre-Flattening
 * (1.8.x) equivalent stem. Every entry here has been checked against an actual
 * listing of both {@code assets/minecraft/textures/blocks|items} in a real
 * 1.8.9 client jar and {@code assets/minecraft/textures/block|item} in the
 * 1.20.1 client jar this mod compiles against - both sides of every mapping
 * are real, existing files.
 * <p>
 * This is deliberately NOT exhaustive: only the highest-visibility renames are
 * covered (wood, wool, glass, terracotta, stone bricks, rails, doors, common
 * food, dyes, tools, minecarts). A texture whose stem didn't change at all
 * between versions (e.g. "stone", "dirt", most ore blocks) needs no entry -
 * {@link LegacyTexturePackResources} already finds those with a direct name
 * match. Anything not covered here, and not a name-for-name match either,
 * simply falls back to whatever pack sits below the legacy one.
 */
final class LegacyTextureAliases {

    static final Map<String, String> BLOCKS = new HashMap<>();
    static final Map<String, String> ITEMS = new HashMap<>();

    private static void block(String newStem, String legacyStem) {
        BLOCKS.put(newStem, legacyStem);
    }

    private static void item(String newStem, String legacyStem) {
        ITEMS.put(newStem, legacyStem);
    }

    static {
        // --- wood: the four original types kept their name; "dark_oak" was
        // called "big_oak" before 1.9. ---
        String[][] woods = {
                {"oak", "oak"}, {"spruce", "spruce"}, {"birch", "birch"},
                {"jungle", "jungle"}, {"acacia", "acacia"}, {"dark_oak", "big_oak"}
        };
        for (String[] w : woods) {
            String newWood = w[0], legacyWood = w[1];
            block(newWood + "_log", "log_" + legacyWood);
            block(newWood + "_log_top", "log_" + legacyWood + "_top");
            block(newWood + "_leaves", "leaves_" + legacyWood);
            block(newWood + "_planks", "planks_" + legacyWood);
        }
        block("oak_sapling", "sapling_oak");
        block("spruce_sapling", "sapling_spruce");
        block("birch_sapling", "sapling_birch");
        block("jungle_sapling", "sapling_jungle");
        block("acacia_sapling", "sapling_acacia");
        block("dark_oak_sapling", "sapling_roofed_oak");

        // --- doors: block halves + item icon. Oak's block textures were still
        // generically named "wood" before 1.9. ---
        String[][] doors = {
                {"oak", "wood"}, {"spruce", "spruce"}, {"birch", "birch"},
                {"jungle", "jungle"}, {"acacia", "acacia"}, {"dark_oak", "dark_oak"},
                {"iron", "iron"}
        };
        for (String[] d : doors) {
            String newDoor = d[0], legacyDoor = d[1];
            block(newDoor + "_door_bottom", "door_" + legacyDoor + "_lower");
            block(newDoor + "_door_top", "door_" + legacyDoor + "_upper");
            item(newDoor + "_door", "door_" + legacyDoor);
        }

        // --- dye colors: wool / stained glass (+ pane) / terracotta / dye item.
        // "light_gray" was still called "silver" before 1.12. ---
        String[][] colors = {
                {"black", "black"}, {"blue", "blue"}, {"brown", "brown"}, {"cyan", "cyan"},
                {"gray", "gray"}, {"green", "green"}, {"light_blue", "light_blue"},
                {"light_gray", "silver"}, {"lime", "lime"}, {"magenta", "magenta"},
                {"orange", "orange"}, {"pink", "pink"}, {"purple", "purple"},
                {"red", "red"}, {"white", "white"}, {"yellow", "yellow"}
        };
        for (String[] c : colors) {
            String newColor = c[0], legacyColor = c[1];
            block(newColor + "_wool", "wool_colored_" + legacyColor);
            block(newColor + "_stained_glass", "glass_" + legacyColor);
            block(newColor + "_stained_glass_pane_top", "glass_pane_top_" + legacyColor);
            block(newColor + "_terracotta", "hardened_clay_stained_" + legacyColor);
            item(newColor + "_dye", "dye_powder_" + legacyColor);
        }
        block("terracotta", "hardened_clay");

        // --- stone / bricks ---
        block("stone_bricks", "stonebrick");
        block("mossy_stone_bricks", "stonebrick_mossy");
        block("cracked_stone_bricks", "stonebrick_cracked");
        block("chiseled_stone_bricks", "stonebrick_carved");
        block("bricks", "brick");
        block("mossy_cobblestone", "cobblestone_mossy");

        // --- quartz / sandstone ---
        block("chiseled_quartz_block", "quartz_block_chiseled");
        block("chiseled_quartz_block_top", "quartz_block_chiseled_top");
        block("quartz_pillar", "quartz_block_lines");
        block("quartz_pillar_top", "quartz_block_lines_top");
        block("chiseled_sandstone", "sandstone_carved");
        block("cut_sandstone", "sandstone_smooth");
        block("sandstone", "sandstone_normal");

        // --- rails ---
        block("rail", "rail_normal");
        block("rail_corner", "rail_normal_turned");
        block("activator_rail", "rail_activator");
        block("activator_rail_on", "rail_activator_powered");
        block("detector_rail", "rail_detector");
        block("detector_rail_on", "rail_detector_powered");
        block("powered_rail", "rail_golden");
        block("powered_rail_on", "rail_golden_powered");

        // --- misc block ---
        block("redstone_lamp", "redstone_lamp_off");

        // --- tools ---
        for (String tool : new String[]{"axe", "hoe", "pickaxe", "shovel", "sword"}) {
            item("wooden_" + tool, "wood_" + tool);
            item("golden_" + tool, "gold_" + tool);
        }

        // --- minecarts ---
        item("minecart", "minecart_normal");
        item("chest_minecart", "minecart_chest");
        item("command_block_minecart", "minecart_command_block");
        item("furnace_minecart", "minecart_furnace");
        item("hopper_minecart", "minecart_hopper");
        item("tnt_minecart", "minecart_tnt");

        // --- buckets / potions ---
        item("bucket", "bucket_empty");
        item("water_bucket", "bucket_water");
        item("lava_bucket", "bucket_lava");
        item("milk_bucket", "bucket_milk");
        item("potion", "potion_bottle_drinkable");
        item("splash_potion", "potion_bottle_splash");

        // --- seeds ---
        item("melon_seeds", "seeds_melon");
        item("pumpkin_seeds", "seeds_pumpkin");
        item("wheat_seeds", "seeds_wheat");

        // --- food ---
        item("cooked_beef", "beef_cooked");
        item("beef", "beef_raw");
        item("cooked_chicken", "chicken_cooked");
        item("chicken", "chicken_raw");
        item("cooked_porkchop", "porkchop_cooked");
        item("porkchop", "porkchop_raw");
        item("cooked_mutton", "mutton_cooked");
        item("mutton", "mutton_raw");
        item("cooked_rabbit", "rabbit_cooked");
        item("rabbit", "rabbit_raw");
        item("baked_potato", "potato_baked");
        item("poisonous_potato", "potato_poisonous");
        item("golden_carrot", "carrot_golden");
        item("golden_apple", "apple_golden");
        item("glistering_melon_slice", "melon_speckled");
        item("melon_slice", "melon");
        item("fermented_spider_eye", "spider_eye_fermented");
        item("cod", "fish_cod_raw");
        item("cooked_cod", "fish_cod_cooked");
        item("salmon", "fish_salmon_raw");
        item("cooked_salmon", "fish_salmon_cooked");
        item("pufferfish", "fish_pufferfish_raw");
        item("tropical_fish", "fish_clownfish_raw");

        // --- other ---
        item("redstone", "redstone_dust");
        item("sugar_cane", "reeds");
        item("armor_stand", "wooden_armorstand");
    }

    private LegacyTextureAliases() {
    }
}

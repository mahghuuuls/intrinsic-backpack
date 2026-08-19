package com.mahghuuuls.intrinsicbackpack.crafting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.item.ModItems;
import net.minecraftforge.common.crafting.IConditionFactory;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The shipped recipes, checked against the names the mod actually registers.
 *
 * <p>A recipe naming an item that does not exist is not an error in Minecraft. It is dropped during
 * loading, and the only symptom is a recipe no player can find, which nobody notices until someone
 * tries to craft it. The same is true of the condition factory: a class named in `_factories.json`
 * that has been renamed or moved takes every recipe referencing it down with it.
 *
 * <p>These are resource files, so nothing else in the project would catch either mistake. The whole
 * point of this test is that it fails at build time instead of in someone's world.
 */
class RecipeResourcesTest {

    private static final String NAMESPACE = "intrinsicbackpack";
    private static final String RECIPES = "/assets/" + NAMESPACE + "/recipes/";

    private static JsonObject load(String name) {
        try (InputStream in = RecipeResourcesTest.class.getResourceAsStream(RECIPES + name)) {
            assertNotNull(in, name + " is missing from the shipped resources");
            return new JsonParser()
                    .parse(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (IOException failure) {
            throw new AssertionError("could not read " + name, failure);
        }
    }

    private static List<String> shippedRecipes() {
        List<String> names = new ArrayList<String>();
        for (Tier tier : Tier.values()) {
            if (tier != Tier.lowest()) {
                names.add(ModItems.registryNameFor(tier) + ".json");
            }
        }
        return names;
    }

    @Test
    void everyItemTheModRegistersHasARecipe() {
        // Derived from the tier chain rather than listed, so adding a tier fails here until its
        // recipe exists, instead of shipping an item nobody can craft.
        for (String recipe : shippedRecipes()) {
            load(recipe);
        }
        assertEquals(4, shippedRecipes().size(), "four items, four recipes");
    }

    @Test
    void everyRecipeProducesTheItemItIsNamedFor() {
        for (String recipe : shippedRecipes()) {
            JsonObject result = load(recipe).getAsJsonObject("result");
            assertNotNull(result, recipe + " has no result");
            String expected = NAMESPACE + ":" + recipe.replace(".json", "");
            assertEquals(expected, result.get("item").getAsString(),
                    recipe + " produces something other than its own item");
        }
    }

    /**
     * Every vanilla item these recipes name. Listed rather than guessed at: a vanilla id that does
     * not exist fails exactly as quietly as one of ours does, and two thirds of the ingredients here
     * are vanilla. Each was checked against 1.12.2 before being written down.
     */
    private static final List<String> KNOWN_VANILLA = Arrays.asList(
            "minecraft:string",
            "minecraft:leather",
            "minecraft:iron_ingot",
            "minecraft:gold_block",
            "minecraft:diamond_block",
            "minecraft:nether_star");

    @Test
    void everyIngredientIsAnItemThatExists() {
        List<String> known = new ArrayList<String>();
        for (Tier tier : Tier.values()) {
            if (tier != Tier.lowest()) {
                known.add(NAMESPACE + ":" + ModItems.registryNameFor(tier));
            }
        }

        for (String recipe : shippedRecipes()) {
            JsonObject key = load(recipe).getAsJsonObject("key");
            if (key == null) {
                continue;
            }
            for (Map.Entry<String, JsonElement> symbol : key.entrySet()) {
                String item = symbol.getValue().getAsJsonObject().get("item").getAsString();
                if (item.startsWith(NAMESPACE + ":")) {
                    assertTrue(known.contains(item),
                            recipe + " needs " + item + ", which this mod does not register");
                } else {
                    assertTrue(KNOWN_VANILLA.contains(item),
                            recipe + " needs " + item + ", which is not a checked vanilla item");
                }
            }
        }
    }

    @Test
    void everyTierUpgradeIsBuiltFromAContainer() {
        // The approved cost scaling: one shared component, then materials that track progression.
        String container = NAMESPACE + ":" + ModItems.COMPARTMENT_ITEM_NAME;
        for (Tier tier : Tier.values()) {
            if (tier == Tier.lowest() || tier == Tier.lowest().next()) {
                continue;
            }
            JsonObject key = load(ModItems.registryNameFor(tier) + ".json").getAsJsonObject("key");
            boolean usesContainer = false;
            for (Map.Entry<String, JsonElement> symbol : key.entrySet()) {
                usesContainer |= container.equals(
                        symbol.getValue().getAsJsonObject().get("item").getAsString());
            }
            assertTrue(usesContainer, tier + "'s upgrade must be built from a Backpack Compartment");
        }
    }

    @Test
    void everyRecipeCanBeTurnedOffByTheOneOption() {
        // A recipe that forgot its condition would keep being craftable after a pack disabled them,
        // which is the requirement's whole subject and is invisible until someone crafts one.
        for (String recipe : shippedRecipes()) {
            JsonArray conditions = load(recipe).getAsJsonArray("conditions");
            assertNotNull(conditions, recipe + " has no conditions and cannot be switched off");
            assertFalse(conditions.size() == 0, recipe + " has an empty condition list");

            boolean gated = false;
            for (JsonElement condition : conditions) {
                gated |= (NAMESPACE + ":recipes_enabled")
                        .equals(condition.getAsJsonObject().get("type").getAsString());
            }
            assertTrue(gated, recipe + " is not gated on the recipe option");
        }
    }

    @Test
    void theConditionFactoryNamedInTheResourcesExists() throws ClassNotFoundException {
        JsonObject conditions = load("_factories.json").getAsJsonObject("conditions");
        assertNotNull(conditions, "_factories.json declares no conditions");

        String declared = conditions.get("recipes_enabled").getAsString();
        assertEquals(RecipesEnabledCondition.class.getName(), declared,
                "the factory name in the resources must match the class");

        // Everything Forge does with that name, in the order it does it: load the class, check it
        // is the right kind of thing, and construct it. A move or a rename fails here rather than
        // silently dropping every recipe that depends on it.
        Class<?> factory = Class.forName(declared);
        assertTrue(IConditionFactory.class.isAssignableFrom(factory),
                declared + " is not a condition factory");
        try {
            assertNotNull(factory.newInstance(), declared + " could not be constructed");
        } catch (InstantiationException | IllegalAccessException failure) {
            throw new AssertionError(declared + " needs a public no-argument constructor", failure);
        }
    }
}

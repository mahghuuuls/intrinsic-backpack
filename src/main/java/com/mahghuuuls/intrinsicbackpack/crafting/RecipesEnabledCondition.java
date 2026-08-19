package com.mahghuuuls.intrinsicbackpack.crafting;

import com.google.gson.JsonObject;
import com.mahghuuuls.intrinsicbackpack.config.BackpackConfig;
import net.minecraftforge.common.crafting.IConditionFactory;
import net.minecraftforge.common.crafting.JsonContext;

import java.util.function.BooleanSupplier;

/**
 * Decides whether this mod's own recipes are loaded at all.
 *
 * <p>Named in every shipped recipe file and resolved through `_factories.json`. Forge asks this
 * before it parses a recipe, so a recipe that answers false is never registered rather than
 * registered and then removed. That is the difference the requirement is really asking for: turning
 * the option off has to leave no recipe behind and no error in the log, and unregistering something
 * afterwards does neither cleanly.
 *
 * <p>The items themselves are registered regardless. A pack that disables these recipes can still
 * hand out upgrades by loot, by command, or with a recipe of its own, which is the point of having
 * the switch rather than removing the feature.
 */
public class RecipesEnabledCondition implements IConditionFactory {

    @Override
    public BooleanSupplier parse(JsonContext context, JsonObject json) {
        // Read when Forge evaluates the condition during recipe loading, not now. The config is
        // already loaded by then, and the option is marked as needing a restart precisely because
        // this is the only moment it is consulted.
        return BackpackConfig::recipesEnabled;
    }
}

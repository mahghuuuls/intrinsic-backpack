package com.mahghuuuls.intrinsicbackpack.item;

import com.mahghuuuls.intrinsicbackpack.Tags;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.ArrayList;
import java.util.Locale;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Every item this mod adds, and the only place they are created.
 *
 * <p>There is one upgrade item per tier above the starting tier, and which tier each grants is the
 * item's own property. The set is walked from {@link Tier} rather than listed here, so adding a tier
 * adds its upgrade item without this class changing.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class ModItems {

    /**
     * Registry name of the item that adds a compartment.
     *
     * <p>It is the upgrade that grants Common, so it comes out of the same walk as the others; only
     * its name is special, because it is named for what it produces. A player crafting one is
     * adding a compartment, not upgrading a compartment they do not have yet.
     */
    public static final String COMPARTMENT_ITEM_NAME = "backpack_compartment";

    public static final CreativeTabs TAB = new CreativeTabs(Tags.MOD_ID) {
        @Override
        public ItemStack createIcon() {
            // Called lazily, after registration, so the top upgrade is always present by then.
            CompartmentUpgradeItem highest = UPGRADES.get(Tier.highest());
            if (highest == null) {
                throw new IllegalStateException("Creative tab icon requested before registration");
            }
            return new ItemStack(highest);
        }
    };

    private static final Map<Tier, CompartmentUpgradeItem> UPGRADES = new EnumMap<Tier, CompartmentUpgradeItem>(Tier.class);
    private static final List<Item> ALL = new ArrayList<Item>();

    private ModItems() {
    }

    /** The upgrade item that grants {@code tier}, or null when no item grants it. */
    public static CompartmentUpgradeItem upgradeFor(Tier tier) {
        return tier == null ? null : UPGRADES.get(tier);
    }

    /**
     * Whether a stack is an upgrade for {@code tier}. The panel and the server both ask this rather
     * than testing item identity themselves.
     */
    public static Tier grantedTierOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        Item item = stack.getItem();
        return item instanceof CompartmentUpgradeItem ? ((CompartmentUpgradeItem) item).grantedTier() : null;
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        UPGRADES.clear();
        ALL.clear();

        // Every tier above the bottom of the chain gets an item that grants it, including Common:
        // opening a locked compartment is an upgrade like any other, and the Backpack Compartment is
        // the item that does it. Walking the chain keeps that fact inside Tier, where it belongs.
        Tier tier = Tier.lowest();
        while (!tier.isMaximum()) {
            tier = tier.next();
            CompartmentUpgradeItem upgrade = new CompartmentUpgradeItem(tier);
            prepare(upgrade, registryNameFor(tier));
            UPGRADES.put(tier, upgrade);
        }

        for (Item item : ALL) {
            event.getRegistry().register(item);
        }
    }

    /**
     * The registry name of the upgrade that grants this tier.
     *
     * <p>Public so the shipped recipes can be checked against it. A recipe naming an item that does
     * not exist is not an error in Minecraft: it is dropped, and the only symptom is a recipe the
     * player cannot find. That is worth a test rather than a careful read.
     */
    public static String registryNameFor(Tier tier) {
        if (tier == null || tier == Tier.lowest()) {
            // Nothing grants the bottom of the chain, so no item carries this name. Returning one
            // anyway would invite a recipe or a lookup for an item that cannot exist.
            throw new IllegalArgumentException("No item grants " + tier + "; it is where a compartment starts");
        }
        if (tier == Tier.lowest().next()) {
            return COMPARTMENT_ITEM_NAME;
        }
        return "compartment_upgrade_" + tier.name().toLowerCase(Locale.ROOT);
    }

    private static void prepare(Item item, String name) {
        item.setRegistryName(new ResourceLocation(Tags.MOD_ID, name));
        item.setTranslationKey(Tags.MOD_ID + "." + name);
        item.setCreativeTab(TAB);
        ALL.add(item);
    }

    /**
     * Model registration, kept in its own class so a dedicated server never loads it. The client
     * classes it touches do not exist there.
     */
    @Mod.EventBusSubscriber(value = Side.CLIENT, modid = Tags.MOD_ID)
    public static final class Models {

        private Models() {
        }

        @SubscribeEvent
        public static void registerModels(ModelRegistryEvent event) {
            for (Item item : ALL) {
                ModelLoader.setCustomModelResourceLocation(item, 0,
                        new ModelResourceLocation(item.getRegistryName(), "inventory"));
            }
        }
    }
}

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
import java.util.Collections;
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

    /** Registry name of the shared crafting ingredient. */
    public static final String UPGRADE_CORE_NAME = "compartment_upgrade_core";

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

    private static UpgradeCoreItem baseUpgrade;

    private ModItems() {
    }

    /** The upgrade item that grants {@code tier}, or null when no item grants it. */
    public static CompartmentUpgradeItem upgradeFor(Tier tier) {
        return tier == null ? null : UPGRADES.get(tier);
    }

    /** The shared crafting ingredient, or null before registration has run. */
    public static UpgradeCoreItem baseUpgrade() {
        return baseUpgrade;
    }

    /** Every item this mod registers, in registration order. */
    public static List<Item> all() {
        return Collections.unmodifiableList(ALL);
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

        baseUpgrade = new UpgradeCoreItem();
        prepare(baseUpgrade, UPGRADE_CORE_NAME);

        // Every tier above the starting one gets an upgrade item. Walking the chain keeps the fact
        // that Common is where a compartment starts inside Tier, where it belongs.
        Tier tier = Tier.lowest();
        while (!tier.isMaximum()) {
            tier = tier.next();
            CompartmentUpgradeItem upgrade = new CompartmentUpgradeItem(tier);
            prepare(upgrade, "compartment_upgrade_" + tier.name().toLowerCase(Locale.ROOT));
            UPGRADES.put(tier, upgrade);
        }

        for (Item item : ALL) {
            event.getRegistry().register(item);
        }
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

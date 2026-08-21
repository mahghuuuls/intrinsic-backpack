package com.mahghuuuls.intrinsicbackpack.inventory;

import com.mahghuuuls.intrinsicbackpack.IntrinsicBackpackMod;
import com.mahghuuuls.intrinsicbackpack.backpack.BackpackData;
import com.mahghuuuls.intrinsicbackpack.backpack.Compartment;
import com.mahghuuuls.intrinsicbackpack.backpack.CompartmentFilter;
import com.mahghuuuls.intrinsicbackpack.backpack.FilterMode;
import com.mahghuuuls.intrinsicbackpack.backpack.ItemIdentity;
import com.mahghuuuls.intrinsicbackpack.backpack.Tier;
import com.mahghuuuls.intrinsicbackpack.capability.Backpacks;
import com.mahghuuuls.intrinsicbackpack.capability.ItemStackCompartmentStorage;
import com.mahghuuuls.intrinsicbackpack.config.BackpackConfig;
import com.mahghuuuls.intrinsicbackpack.item.ItemIdentities;
import com.mahghuuuls.intrinsicbackpack.item.ModItems;
import com.mahghuuuls.intrinsicbackpack.upgrade.UpgradeApplication;
import com.mahghuuuls.intrinsicbackpack.upgrade.UpgradeResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.PlayerMainInvWrapper;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The open backpack, showing one compartment at a time.
 *
 * <p>Only the visible compartment's slots exist here. Switching tabs rebuilds the slot set rather
 * than holding every compartment at once, which keeps the container the size of what is shown and
 * keeps synchronization to the compartment the player is looking at. A fully upgraded
 * five-compartment backpack would otherwise put 495 slots on the wire for every change.
 *
 * <p>There are two of these per open screen, and they are built differently on purpose. The
 * server's is built from the player's capability, which is the authority on tier and on how many
 * compartments exist. The client's is built from a shape the server sends it, because the client's
 * own copy of the capability is never filled in and its config file is its own. Letting the client
 * size itself from local data worked only while every compartment was Common: the first upgrade
 * would have given the two sides different slot counts, and a slot index means nothing if the two
 * sides disagree about it.
 */
public class BackpackContainer extends Container {

    /** The player's own inventory is nine wide, whatever the compartment grid is. */
    private static final int PLAYER_COLUMNS = 9;

    private final EntityPlayer player;

    /** The authority, on the server. Null on the client, which is told its shape instead. */
    @Nullable
    private final BackpackData backpack;

    /** What the client displays into. Null on the server, which uses the real storage. */
    @Nullable
    private ItemStackHandler clientView;

    /**
     * The filter as the client last heard it described. Meaningless on the server, which reads the
     * real one, and never read there.
     *
     * <p>Held apart from the slots because a filter is not made of items. A mark is a type, not a
     * stack: it has no count, it cannot be picked up, and the compartment holds no copy of it.
     * Slots would have made every mark look like something a player owns and could take out.
     */
    private boolean clientAutopick;
    private FilterMode clientMode = FilterMode.WHITELIST;
    private List<ItemIdentity> clientMarks = Collections.emptyList();

    private int compartmentCount;
    private int activeIndex;
    private Tier activeTier = Tier.lowest();
    private BackpackView view = BackpackView.ITEMS;

    /**
     * How many slots at the front of the list belong to the backpack rather than the player: the
     * grid in the items view, the panel's single slot in the upgrade view.
     *
     * <p>Recorded when the slots were built rather than derived on demand, and asked of the view
     * rather than worked out here. Both a tier change and a view change move this boundary, and a
     * boundary that moved without the slot list moving would send a shift-clicked stack into the
     * player's own inventory slots.
     */
    private int backpackSlots;

    /**
     * The upgrade panel's single slot. It belongs to the open screen rather than to the backpack,
     * so it is never persisted and its contents are handed back when the screen closes.
     */
    private final ItemStackHandler upgradePanel = new ItemStackHandler(1);

    /** The server's container, built from the player's own backpack. */
    public BackpackContainer(EntityPlayer player, int activeIndex) {
        this.player = player;
        this.backpack = Backpacks.of(player);
        this.compartmentCount = BackpackConfig.compartmentCount();
        this.activeIndex = visibleOrFirst(activeIndex);
        rebuildSlots();
        // A locked compartment has no contents to open on, and a compartment at the top has no
        // upgrade panel. Both sides work this out from the tier alone, so it needs no wire value.
        if (leaveUnavailableView()) {
            rebuildSlots();
        }
    }

    private BackpackContainer(EntityPlayer player, int activeIndex, Tier tier, int compartmentCount) {
        if (tier == null) {
            throw new IllegalArgumentException("A displayed compartment must have a tier");
        }
        this.player = player;
        this.backpack = null;
        this.compartmentCount = compartmentCount;
        this.activeIndex = activeIndex;
        this.activeTier = tier;
        this.view = BackpackView.openingViewFor(tier);
        reportImpossibleShape(activeIndex, compartmentCount);
        rebuildSlots();
    }

    /**
     * The client's container, sized by what the server said rather than by local data.
     *
     * @param tier             the visible compartment's tier, which decides the slot count
     * @param compartmentCount how many compartments the server shows, which decides the tabs
     */
    public static BackpackContainer forDisplay(EntityPlayer player, int activeIndex, Tier tier,
                                               int compartmentCount) {
        return new BackpackContainer(player, activeIndex, tier, compartmentCount);
    }

    public int activeIndex() {
        return activeIndex;
    }

    public int compartmentCount() {
        return compartmentCount;
    }

    /** The tier being displayed, which decides the slot grid and therefore the screen size. */
    public Tier activeTier() {
        return activeTier;
    }

    /** Which view is open, which decides what slots exist and how tall the panel is. */
    public BackpackView view() {
        return view;
    }

    /**
     * Switches which view of the compartment is shown. Server-side only, for the same reason
     * selecting a compartment is: the slot set changes, and the server owns what a slot index means.
     *
     * @return true when the view actually changed
     */
    public boolean selectView(BackpackView requested) {
        if (backpack == null || requested == null || requested == view
                || !requested.isAvailableFor(activeTier)) {
            return false;
        }
        view = requested;
        rebuildSlots();
        return true;
    }

    /**
     * Falls back to the contents when the open view has nothing left to show.
     *
     * <p>Reached by upgrading the compartment on display to the top of the chain, and by switching
     * to a compartment already there. Both leave the player looking at a view whose tab is gone.
     *
     * @return true when the view changed
     */
    private boolean leaveUnavailableView() {
        if (view.isAvailableFor(activeTier)) {
            return false;
        }
        view = BackpackView.openingViewFor(activeTier);
        return true;
    }

    /**
     * How many slots belong to the backpack rather than to the player, as the slot list was actually
     * built. In the items view this is the compartment grid; in the upgrade view it is one.
     */
    public int backpackSlotCount() {
        return backpackSlots;
    }

    /**
     * How many tabs to show. On the server this is what the backpack actually holds within the
     * configured count; on the client it is what the server said.
     */
    public int visibleCompartmentCount() {
        return backpack == null ? compartmentCount
                : backpack.visibleCompartments(compartmentCount).size();
    }

    @Nullable
    private Compartment activeCompartment() {
        return backpack == null ? null : backpack.visibleCompartmentAt(activeIndex, compartmentCount);
    }

    private int visibleOrFirst(int requested) {
        if (backpack == null) {
            return 0;
        }
        int visible = backpack.visibleCompartments(compartmentCount).size();
        return requested < 0 || requested >= visible ? 0 : requested;
    }

    /**
     * Switches the visible compartment. Server-side only: the client is told what it is showing and
     * never decides for itself.
     *
     * <p>An index that is not visible is ignored rather than replaced with the first compartment.
     * The index arrives from a client and must not be trusted, and answering an impossible request
     * by silently moving the player somewhere else is a worse answer than doing nothing.
     *
     * @return true when the compartment actually changed
     */
    public boolean selectCompartment(int requested) {
        if (backpack == null) {
            return false;
        }
        int visible = backpack.visibleCompartments(compartmentCount).size();
        if (requested < 0 || requested >= visible || requested == activeIndex) {
            return false;
        }
        activeIndex = requested;
        rebuildSlots();
        if (leaveUnavailableView()) {
            // The new compartment cannot be upgraded, so the view the player was in no longer
            // exists. Rebuilt again rather than left showing a tab that is not drawn.
            rebuildSlots();
        }
        return true;
    }

    /**
     * Whether the compartment on display takes items as they are picked up.
     *
     * <p>Its own setting, like its filter. It sits beside the filter on the same view because the
     * two are one decision: what this compartment collects, and whether it is collecting.
     */
    public boolean autopickEnabled() {
        if (backpack == null) {
            return clientAutopick;
        }
        Compartment active = activeCompartment();
        return active != null && active.isAutopickEnabled();
    }

    /**
     * How the compartment on display reads its marks: as the only things it wants, or as the only
     * things it does not.
     */
    public FilterMode filterMode() {
        if (backpack == null) {
            return clientMode;
        }
        Compartment active = activeCompartment();
        return active == null ? FilterMode.WHITELIST : active.filter().mode();
    }

    /**
     * The types the compartment on display has marked, in the order they were marked.
     *
     * <p>A list rather than the filter's own set, because the screen draws them in cells and a
     * player clicks one of those cells. Order is what makes a cell mean the same mark from one
     * frame to the next.
     */
    public List<ItemIdentity> marks() {
        if (backpack == null) {
            return clientMarks;
        }
        Compartment active = activeCompartment();
        return active == null ? Collections.<ItemIdentity>emptyList()
                : new ArrayList<ItemIdentity>(active.filter().marked());
    }

    /**
     * The compartment a filter request is allowed to touch, or null.
     *
     * <p>Three things have to hold: this is the server, the filter is the open view, and the index
     * names the compartment already on display. The index is a confirmation rather than an
     * instruction, exactly as it is for an upgrade. A request that arrives just after the player
     * switched tabs must not land on the compartment they moved away from.
     */
    @Nullable
    private Compartment compartmentForFilterRequest(int expectedIndex) {
        if (backpack == null
                || !FilterRequest.addressesTheOpenCompartment(view, activeIndex, expectedIndex)) {
            return null;
        }
        // Bounded again by what the player may see. The rule above says the request names the
        // compartment on display; this says the compartment on display is one that exists and is
        // not hidden by a lowered count.
        return activeCompartment();
    }

    /**
     * Turns the displayed compartment's autopick on or off. Server-side only.
     *
     * <p>The index confirms which compartment, exactly as it does for the mode and the marks. This
     * setting was once the backpack's, and a request for it carried no index at all; the owner
     * found that a switch reading as one compartment's while changing every one of them is
     * confusing, and it is now per compartment like everything else on the view.
     *
     * @return true when the setting changed
     */
    public boolean toggleAutopick(int expectedIndex) {
        Compartment active = compartmentForFilterRequest(expectedIndex);
        if (active == null) {
            return false;
        }
        active.setAutopickEnabled(!active.isAutopickEnabled());
        return true;
    }

    /**
     * Switches the compartment on display between whitelist and blacklist. Server-side only.
     *
     * @return true when the mode actually changed
     */
    public boolean setFilterMode(int expectedIndex, FilterMode mode) {
        Compartment active = compartmentForFilterRequest(expectedIndex);
        if (active == null || mode == null || active.filter().mode() == mode) {
            return false;
        }
        active.filter().setMode(mode);
        return true;
    }

    /**
     * Marks whatever the player is holding on the cursor. Server-side only.
     *
     * <p>The item is read, not taken: marking records a type and leaves the stack on the cursor
     * where the player put it. Nothing here consumes anything, which is why the request can carry
     * no item and the server has to trust none.
     */
    public MarkResult markFromCursor(int expectedIndex) {
        if (backpack == null) {
            return MarkResult.NOT_ON_DISPLAY;
        }
        if (view != BackpackView.AUTOPICK) {
            return MarkResult.WRONG_VIEW;
        }
        Compartment active = compartmentForFilterRequest(expectedIndex);
        if (active == null) {
            return MarkResult.NOT_ON_DISPLAY;
        }

        ItemStack held = player.inventory.getItemStack();
        if (held.isEmpty()) {
            return MarkResult.NOTHING_HELD;
        }
        ItemIdentity identity = ItemIdentities.of(held);
        if (identity == null) {
            return MarkResult.UNIDENTIFIABLE;
        }

        CompartmentFilter filter = active.filter();
        if (filter.isMarked(identity)) {
            return MarkResult.ALREADY_MARKED;
        }
        if (filter.isFull()) {
            return MarkResult.FILTER_FULL;
        }
        filter.mark(identity);
        return MarkResult.MARKED;
    }

    /**
     * Removes a marked type from the compartment on display. Server-side only.
     *
     * <p>Named by identity rather than by position in the grid. A player clearing a filter clicks
     * several cells in a row and every removal shifts the ones after it, so by the time the second
     * click arrives a position would name a mark the player never aimed at. A name removes what
     * they clicked or nothing at all.
     *
     * @return true when a mark was removed
     */
    public boolean unmark(int expectedIndex, @Nullable ItemIdentity identity) {
        Compartment active = compartmentForFilterRequest(expectedIndex);
        if (active == null || identity == null) {
            return false;
        }
        return active.filter().unmark(identity);
    }

    /**
     * Applies the filter state the server sent. Client-side only.
     *
     * <p>Sent apart from the compartment's shape because the two change for different reasons. A
     * mark changes nothing about the slots, and rebuilding them for it would throw away a drag the
     * player is in the middle of.
     */
    public void applyFilterState(boolean autopick, FilterMode mode, List<ItemIdentity> marks) {
        if (backpack != null) {
            throw new IllegalStateException("The server container reads the real filter");
        }
        this.clientAutopick = autopick;
        this.clientMode = mode == null ? FilterMode.WHITELIST : mode;
        this.clientMarks = marks == null ? Collections.<ItemIdentity>emptyList()
                : Collections.unmodifiableList(new ArrayList<ItemIdentity>(marks));
    }

    /**
     * Applies the shape the server sent: which compartment is shown, what tier it is, and how many
     * tabs exist. Client-side only.
     */
    public void applyDisplayShape(int index, Tier tier, int visibleCount, BackpackView shownView) {
        if (backpack != null) {
            throw new IllegalStateException("The server's container is the authority on its own shape");
        }
        if (tier == null || shownView == null) {
            throw new IllegalArgumentException("A displayed compartment must have a tier and a view");
        }
        this.view = shownView;
        // Applied as sent. Quietly bending an impossible shape into a possible one is how the two
        // sides came to disagree in the first place: the client would show a different compartment
        // than the server was sending contents for, and nothing would say so.
        this.compartmentCount = visibleCount;
        this.activeIndex = index;
        this.activeTier = tier;
        reportImpossibleShape(index, visibleCount);
        rebuildSlots();
    }

    /**
     * Says so when the server describes a shape that cannot exist. Nothing is corrected here; this
     * only makes a disagreement visible in the log instead of silently changing what is displayed.
     */
    private static void reportImpossibleShape(int index, int visibleCount) {
        if (visibleCount < 1 || index < 0 || index >= visibleCount) {
            IntrinsicBackpackMod.LOGGER.warn(
                    "Server described compartment {} of {}, which cannot exist; displaying it as sent",
                    index, visibleCount);
        }
    }

    /**
     * Replaces every slot with those of the active compartment plus the player's inventory.
     *
     * <p>Both backing lists are cleared together. They are paired by index during synchronization,
     * so leaving them different lengths would mismatch stacks against slots. The drag state is
     * cleared with them, because it holds slot objects from the list being discarded.
     */
    public final void rebuildSlots() {
        inventorySlots.clear();
        inventoryItemStacks.clear();
        resetDrag();

        IItemHandler storage;
        if (backpack != null) {
            Compartment active = activeCompartment();
            // No compartment means nothing to show, which is what the bottom of the chain is. The
            // old fallback of Common would have claimed 26 slots the server does not have.
            activeTier = active == null ? Tier.lowest() : active.tier();
            // The concrete storage is what implements Forge's item handler. The domain interface
            // deliberately does not, so that the backpack package stays free of Forge types.
            storage = active == null ? null : (ItemStackCompartmentStorage) active.storage();
        } else {
            // The client holds no real contents; the server sends them into these slots.
            clientView = new ItemStackHandler(activeTier.slotCount());
            storage = clientView;
        }

        // Each view has its own slot set. Only the slots a view actually shows exist while it is
        // open, so a slot index always means something the player can see.
        backpackSlots = storage == null && view == BackpackView.ITEMS
                ? 0 : view.backpackSlotCount(activeTier);
        if (view == BackpackView.ITEMS) {
            for (int index = 0; index < backpackSlots; index++) {
                addSlotToContainer(new CompartmentSlot(storage, index,
                        BackpackLayout.slotX(index), BackpackLayout.slotY(index)));
            }
        } else if (view == BackpackView.UPGRADE) {
            addSlotToContainer(new UpgradeSlot(upgradePanel, UpgradeApplication.UPGRADE_SLOT,
                    BackpackLayout.upgradeSlotX(), BackpackLayout.upgradeSlotY()));
        }
        // The filter view adds none of its own. Its cells hold types rather than stacks, so there
        // is nothing for a slot to be: no stack to synchronize, nothing to pick up, and nothing a
        // shift-click could move into them.

        InventoryPlayer inventory = player.inventory;
        int playerTop = BackpackLayout.playerInventoryTop(view, activeTier);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < PLAYER_COLUMNS; column++) {
                addSlotToContainer(new Slot(inventory, column + row * 9 + 9,
                        BackpackLayout.PLAYER_GRID_LEFT + column * BackpackLayout.SLOT_SIZE,
                        playerTop + row * BackpackLayout.SLOT_SIZE));
            }
        }
        int hotbarTop = BackpackLayout.hotbarTop(view, activeTier);
        for (int column = 0; column < PLAYER_COLUMNS; column++) {
            addSlotToContainer(new Slot(inventory, column,
                    BackpackLayout.PLAYER_GRID_LEFT + column * BackpackLayout.SLOT_SIZE, hotbarTop));
        }
    }

    /**
     * Ignores a click naming a slot this container no longer has.
     *
     * <p>Switching view or compartment rebuilds the slot list while the window stays open, and the
     * client goes on drawing the old one until the server's reply arrives. A click made in that
     * window names a slot by an index that has since stopped existing: leaving an Epic compartment
     * for the filter view takes the count from 127 to 36, and anything the player clicks in the
     * grid still on their screen arrives as an index past the end.
     *
     * <p>Vanilla does not defend against this. {@code Container.slotClick} guards only against a
     * negative index and then reads the list directly, so the click throws out of the network
     * handler rather than being dropped. Refusing it here costs the player nothing: the slot they
     * clicked is not on their screen any more either.
     */
    @Override
    public ItemStack slotClick(int slotId, int dragType, ClickType clickType, EntityPlayer playerIn) {
        if (slotId >= inventorySlots.size()) {
            return ItemStack.EMPTY;
        }
        if (slotId < 0 && clickType == ClickType.SWAP) {
            // A hotbar swap names the slot it swaps with, so a negative one names nothing. Vanilla
            // reads the list without checking, and a crafted packet would throw out of the network
            // handler rather than being ignored.
            return ItemStack.EMPTY;
        }
        if (slotId >= 0 && refusesBlockedClick(inventorySlots.get(slotId), playerIn)) {
            return ItemStack.EMPTY;
        }
        return super.slotClick(slotId, dragType, clickType, playerIn);
    }

    /**
     * Stops a click that offers a blocked item to a compartment before vanilla can interpret it.
     *
     * <p>Refusing through the slot alone is not enough, for two separate reasons.
     *
     * <p>The first is what vanilla does when a slot says no. Its click handling falls through to a
     * branch that stacks the two together the other way round: the stored items jump onto the
     * cursor and the compartment slot is emptied. A player topping up a stack of something that was
     * blocked after they stored it would empty the slot in one click and be unable to put any of it
     * back. Nothing is destroyed, but nothing about that is what they asked for.
     *
     * <p>The second is worse and is why this is a refusal of the whole click rather than a tidier
     * fallback. The client keeps its own copy of this rule, read from its own configuration file,
     * and a client whose file says the item is allowed will store it on screen while the server
     * refuses. The server only corrects a client whose click produced a different answer, and in
     * this case both sides answer the same while holding different items; the correction never
     * comes. The player watches the item go into the backpack, and the server, still holding it on
     * the cursor, drops it at their feet when the screen closes. So the server says so out loud
     * here: nothing moves, and both the container and the held item are sent again.
     */
    private boolean refusesBlockedClick(Slot clicked, EntityPlayer playerIn) {
        if (!(clicked instanceof CompartmentSlot)
                || !CompartmentSlot.isBlocked(playerIn.inventory.getItemStack())) {
            return false;
        }
        if (playerIn instanceof EntityPlayerMP) {
            // Sent from here, before the click returns. The check that suppresses a correction runs
            // after that, on the two sides agreeing about what the click returned.
            EntityPlayerMP receiver = (EntityPlayerMP) playerIn;
            receiver.sendAllContents(this, getInventory());
            receiver.updateHeldItem();
        }
        return true;
    }

    /**
     * Moves many stacks at once, in whichever direction the button asked for. Server-side only.
     *
     * <p>The index confirms the compartment, as every request on this screen does, and the view has
     * to be the one with the grid in it. Both are checked against the same rule the filter requests
     * use.
     *
     * <p>Sending items in respects the blocked list; taking them out does not, and must not. An item
     * a server forbids might already be sitting in a compartment from before the rule existed, and
     * refusing to let a player take it back out would strand it there for good.
     *
     * @return how many items moved, which is zero for a request that names the wrong compartment
     */
    public int applyQuickTransfer(@Nullable QuickTransferKind kind, int expectedIndex) {
        if (backpack == null) {
            return 0;
        }
        Compartment active = activeCompartment();
        if (active == null) {
            return 0;
        }

        // PlayerMainInvWrapper is the main inventory and the hotbar, and deliberately not the
        // armour slots or the offhand. "Store everything" must not take what somebody is wearing
        // or holding.
        int moved = quickTransfer(kind, expectedIndex, view, activeIndex,
                (ItemStackCompartmentStorage) active.storage(),
                new PlayerMainInvWrapper(player.inventory));

        if (moved > 0) {
            // Both sides of the screen changed, and several slots of each. The client is told
            // rather than left to work out what a button press did.
            detectAndSendChanges();
        }
        return moved;
    }

    /**
     * The decision itself, with no player and no container in it, so that all four of its parts can
     * be tested: whether the request may act at all, which way the items go, whether only matching
     * types move, and which direction consults the blocked list.
     *
     * <p>That last asymmetry is why this is one function rather than two call sites. Sending items
     * in refuses blocked ones. Taking them out passes no rule at all, and must not: an item
     * forbidden after it was already stored would otherwise be stranded in the compartment for good.
     */
    static int quickTransfer(@Nullable QuickTransferKind kind, int expectedIndex, BackpackView view,
            int activeIndex, IItemHandler compartment, IItemHandler inventory) {
        if (kind == null || !FilterRequest.addressesTheOpenCompartment(BackpackView.ITEMS, view,
                activeIndex, expectedIndex)) {
            return 0;
        }
        return kind.intoCompartment()
                ? QuickTransfer.move(inventory, compartment, kind.matchingOnly(),
                        stack -> !CompartmentSlot.isBlocked(stack))
                : QuickTransfer.move(compartment, inventory, kind.matchingOnly(), null);
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn) {
        // A backpack has no position, so there is nothing to walk away from.
        return playerIn.isEntityAlive();
    }

    /** What is sitting in the upgrade panel, for the screen to judge and the server to consume. */
    public ItemStack upgradeOffered() {
        return upgradePanel.getStackInSlot(UpgradeApplication.UPGRADE_SLOT);
    }

    /**
     * Applies the upgrade in the panel to the compartment on display. Server-side only.
     *
     * <p>The index is a confirmation, not an instruction: it must name the compartment the server
     * already has open. A player who clicks the button just as a tab switch lands would otherwise
     * upgrade a compartment they were not looking at.
     */
    public UpgradeResult applyUpgrade(int expectedIndex) {
        if (backpack == null) {
            return UpgradeResult.NO_COMPARTMENT;
        }
        if (expectedIndex != activeIndex) {
            // The compartment exists; it just is not the one on display any more.
            return UpgradeResult.NOT_ON_DISPLAY;
        }
        if (view != BackpackView.UPGRADE) {
            // The panel holding the upgrade is not the open view. Reported apart from the
            // compartment case, because the log line is the only account of why a press did nothing
            // and these two have different causes.
            return UpgradeResult.WRONG_VIEW;
        }
        UpgradeResult result = UpgradeApplication.apply(activeCompartment(), upgradePanel);
        if (result.applied()) {
            // The compartment now has more slots than the slot list describes, and if that was its
            // last upgrade the view the player is looking at has just stopped existing.
            rebuildSlots();
            if (leaveUnavailableView()) {
                rebuildSlots();
            }
        }
        return result;
    }

    /**
     * Returns anything left in the upgrade panel when the screen closes.
     *
     * <p>The panel is not storage. Leaving an item there would put it somewhere the player cannot
     * reach without reopening the screen, and losing it would be worse.
     */
    @Override
    public void onContainerClosed(EntityPlayer playerIn) {
        super.onContainerClosed(playerIn);
        if (playerIn.world.isRemote) {
            return;
        }

        ItemStack leftover = upgradePanel.getStackInSlot(UpgradeApplication.UPGRADE_SLOT);
        if (leftover.isEmpty()) {
            return;
        }
        upgradePanel.setStackInSlot(UpgradeApplication.UPGRADE_SLOT, ItemStack.EMPTY);

        boolean alive = playerIn.isEntityAlive();
        boolean disconnected = playerIn instanceof EntityPlayerMP
                && ((EntityPlayerMP) playerIn).hasDisconnected();
        LeftoverDestination destination = LeftoverDestination.decide(alive, disconnected);

        // Copied before anything is attempted, because adding a stack to an inventory drains it as
        // it merges. Logging the original afterwards reports an empty stack, which is worse than
        // no log at all: the one line that says what moved would name nothing.
        ItemStack moved = leftover.copy();

        if (destination == LeftoverDestination.PLAYER_INVENTORY
                && playerIn.inventory.addItemStackToInventory(leftover)) {
            // Recorded because this moves an item the player did not move, at a moment they are not
            // looking at the screen. When it goes wrong it goes wrong silently, and this line is
            // the only account of where the item went. It says where it ended up, not where it was
            // headed: an item that went to the floor because the inventory was full looks exactly
            // like a lost one to a player who does not think to check their feet.
            IntrinsicBackpackMod.LOGGER.info("Returned {} from the upgrade panel to {}'s inventory",
                    moved, playerIn.getName());
            return;
        }
        // Either the player cannot keep it or their inventory is full. Dropping it is always
        // recoverable; the one option that never is would be to leave it here.
        playerIn.dropItem(leftover, false);
        IntrinsicBackpackMod.LOGGER.info(
                "Dropped {} from the upgrade panel at {}'s feet (alive={}, disconnected={}, "
                        + "inventory had no room or the player could not keep it)",
                moved, playerIn.getName(), alive, disconnected);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer playerIn, int index) {
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }

        ItemStack inSlot = slot.getStack();
        ItemStack original = inSlot.copy();

        boolean moved;
        if (index < backpackSlots) {
            moved = mergeItemStack(inSlot, backpackSlots, inventorySlots.size(), true);
        } else if (view == BackpackView.ITEMS && CompartmentSlot.isBlocked(inSlot)) {
            // Asked here as well as in the slot, because merging into a stack that is already in a
            // compartment never asks the slot. Vanilla's merge checks a slot only before it uses an
            // empty one, so a compartment already holding a type that was blocked afterwards would
            // otherwise accept more of it by shift-click.
            moved = false;
        } else if (view == BackpackView.UPGRADE && ModItems.grantedTierOf(inSlot) == null) {
            // Only an upgrade has anywhere to go from here, and the panel slot would refuse the
            // rest anyway. Trying and failing would look like the screen had swallowed the click.
            moved = false;
        } else {
            moved = mergeItemStack(inSlot, 0, backpackSlots, false);
        }

        if (!moved) {
            return ItemStack.EMPTY;
        }

        if (inSlot.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        return original;
    }
}

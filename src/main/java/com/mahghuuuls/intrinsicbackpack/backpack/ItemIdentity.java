package com.mahghuuuls.intrinsicbackpack.backpack;

/**
 * What "the same item" means in this mod.
 *
 * <p>Identity is the registry name alone. Damage, durability, enchantments, and other NBT are
 * deliberately ignored, so a worn or enchanted tool matches a filter marked with a pristine one.
 *
 * <p>Filters and the configured blocked-item list both answer questions in terms of this type, so
 * the two can never disagree about what counts as the same item.
 */
public final class ItemIdentity {

    private final String namespace;
    private final String path;

    private ItemIdentity(String namespace, String path) {
        this.namespace = namespace;
        this.path = path;
    }

    /**
     * @param registryName a name of the form {@code namespace:path}
     * @throws IllegalArgumentException if the name is null, blank, or not of that form
     */
    public static ItemIdentity of(String registryName) {
        if (registryName == null) {
            throw new IllegalArgumentException("Registry name must not be null");
        }
        int separator = registryName.indexOf(':');
        if (separator <= 0 || separator == registryName.length() - 1) {
            throw new IllegalArgumentException("Expected namespace:path, got: " + registryName);
        }
        if (registryName.indexOf(':', separator + 1) >= 0) {
            throw new IllegalArgumentException("Expected one separator, got: " + registryName);
        }
        return new ItemIdentity(registryName.substring(0, separator), registryName.substring(separator + 1));
    }

    /**
     * The identity of an already-separated name.
     *
     * <p>Checked rather than joined and re-read. This is the form the item registry hands out, and
     * it is taken on every item any player picks up; building a string only to take it apart again
     * is work that path does not have to do.
     */
    public static ItemIdentity of(String namespace, String path) {
        if (namespace == null || path == null) {
            throw new IllegalArgumentException("Namespace and path must not be null");
        }
        if (namespace.isEmpty() || path.isEmpty()) {
            throw new IllegalArgumentException("Expected namespace:path, got: " + namespace + ":" + path);
        }
        if (namespace.indexOf(':') >= 0 || path.indexOf(':') >= 0) {
            throw new IllegalArgumentException("Expected one separator, got: " + namespace + ":" + path);
        }
        return new ItemIdentity(namespace, path);
    }

    public String namespace() {
        return namespace;
    }

    public String path() {
        return path;
    }

    /**
     * The {@code namespace:path} form, which is what {@link #of(String)} reads back.
     *
     * <p>Named rather than left to {@link #toString()}, because this string is persisted. A
     * debugging method is free to change how it reads; a saved filter is not, and pointing
     * persistence at one would make a cosmetic edit silently drop every player's marks.
     */
    public String registryName() {
        return namespace + ":" + path;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ItemIdentity)) {
            return false;
        }
        ItemIdentity that = (ItemIdentity) other;
        return namespace.equals(that.namespace) && path.equals(that.path);
    }

    @Override
    public int hashCode() {
        return 31 * namespace.hashCode() + path.hashCode();
    }

    @Override
    public String toString() {
        return registryName();
    }
}

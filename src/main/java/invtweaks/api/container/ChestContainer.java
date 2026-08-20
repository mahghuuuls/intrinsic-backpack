/*
 * Inventory Tweaks Mod License (MIT)
 *
 * "Copyright (c) 2011-2013 Marwane Kalam-Alami
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE."
 */
package invtweaks.api.container;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a container as something Inventory Tweaks may show its sort buttons on.
 *
 * <p>Part of the Inventory Tweaks API, carried here rather than depended on. The annotation is read
 * reflectively by name, so a copy in this mod's own jar is enough for the integration to work when
 * Inventory Tweaks is installed, and is inert when it is not: an annotation whose reader is absent
 * does nothing at all. That is what makes this integration soft, and it is why no class in this mod
 * refers to an Inventory Tweaks type outside this package.
 *
 * <p>Every element the published API declares is reproduced, including the two nested callbacks
 * this mod does not use. Whichever copy of this class the game loads has to satisfy every container
 * that refers to it, and one missing element would fail on somebody else's container rather than on
 * ours.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface ChestContainer {

    /** Whether the sort buttons are drawn for this container. */
    boolean showButtons() default true;

    /** How many slots make up one row of the sortable section. */
    int rowSize() default 9;

    /** Whether the container should be treated as a double chest. */
    boolean isLargeChest() default false;

    /** Marks a method that returns the row size when it cannot be a constant. */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    @interface RowSizeCallback {
    }

    /** Marks a method that returns whether the container is a large chest. */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    @interface IsLargeCallback {
    }
}

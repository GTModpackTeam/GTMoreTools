package com.github.gtexpert.gtmt.integration.storagedrawers;

import com.jaquadro.minecraft.storagedrawers.api.storage.IDrawer;
import com.jaquadro.minecraft.storagedrawers.api.storage.IDrawerGroup;

/**
 * Capacity helpers that only rely on the public Storage Drawers API.
 */
public final class DrawerCapacityUtil {

    private DrawerCapacityUtil() {}

    /**
     * Checks whether every enabled, non-empty drawer can still hold its stored items after the
     * stack capacity of each drawer changes by {@code capacityDelta} stack capacity units
     * (negative when capacity is removed).
     */
    public static boolean canHoldAfterCapacityChange(IDrawerGroup group, long capacityDelta) {
        if (group == null) {
            return true;
        }

        for (int i = 0; i < group.getDrawerCount(); i++) {
            IDrawer drawer = group.getDrawer(i);
            if (drawer == null || !drawer.isEnabled() || drawer.isEmpty()) {
                continue;
            }

            long remainingAfter = (long) drawer.getRemainingCapacity() +
                    capacityDelta * drawer.getStoredItemStackSize();
            if (remainingAfter < 0L) {
                return false;
            }
        }

        return true;
    }
}

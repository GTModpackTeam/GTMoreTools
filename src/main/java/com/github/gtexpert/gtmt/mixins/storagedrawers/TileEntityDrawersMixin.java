package com.github.gtexpert.gtmt.mixins.storagedrawers;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.jaquadro.minecraft.storagedrawers.api.storage.IDrawer;
import com.jaquadro.minecraft.storagedrawers.api.storage.IDrawerAttributes;
import com.jaquadro.minecraft.storagedrawers.api.storage.IDrawerGroup;
import com.jaquadro.minecraft.storagedrawers.block.tile.TileEntityDrawers;

@Mixin(value = TileEntityDrawers.class, remap = false)
public abstract class TileEntityDrawersMixin {

    /**
     * Stops insertions into a drawer that is already over its maximum capacity (for example after a config
     * change or a drawer saved by an older version). Without this guard a negative remaining capacity makes
     * putItemsIntoSlot destroy stored items while growing the held stack past its limit.
     */
    @Inject(method = "putItemsIntoSlot", at = @At("HEAD"), cancellable = true)
    private void gtmt$guardOverCapacityInsertion(int slot, ItemStack stack, int count,
                                                 CallbackInfoReturnable<Integer> cir) {
        TileEntityDrawers self = (TileEntityDrawers) (Object) this;
        IDrawerAttributes attributes = self.getDrawerAttributes();

        if (attributes.isVoid()) {
            return;
        }

        IDrawer drawer = ((IDrawerGroup) self).getDrawer(slot);
        if (drawer != null && drawer.isEnabled() && !drawer.isEmpty() && drawer.getRemainingCapacity() < 0) {
            cir.setReturnValue(0);
        }
    }
}

package com.github.gtexpert.gtmt.mixins.storagedrawers;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.jaquadro.minecraft.storagedrawers.inventory.InventoryUpgrade;

@Mixin(InventoryUpgrade.class)
public abstract class InventoryUpgradeMixin {

    /**
     * Last line of defense for the upgrade slot: Storage Drawers itself ignores the result of
     * {@code setUpgrade} here, so a refused removal would still hand the upgrade to the caller.
     */
    @Inject(method = "decrStackSize", at = @At("HEAD"), cancellable = true)
    private void gtmt$lockUpgradeRemoval(int slot, int count, CallbackInfoReturnable<ItemStack> cir) {
        InventoryUpgrade self = (InventoryUpgrade) (Object) this;
        ItemStack stack = self.getStackInSlot(slot);

        if (count > 0 && stack != null && !stack.isEmpty() && !self.canRemoveStorageUpgrade(slot)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}

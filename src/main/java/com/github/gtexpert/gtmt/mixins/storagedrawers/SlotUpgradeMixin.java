package com.github.gtexpert.gtmt.mixins.storagedrawers;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.jaquadro.minecraft.storagedrawers.inventory.InventoryUpgrade;
import com.jaquadro.minecraft.storagedrawers.inventory.SlotUpgrade;

import com.github.gtexpert.gtmt.integration.storagedrawers.storageupgrades.IGTMaterialStorageUpgrade;

@Mixin(SlotUpgrade.class)
public abstract class SlotUpgradeMixin {

    @Unique
    private boolean gtmt$isCustomStorageUpgrade(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof IGTMaterialStorageUpgrade;
    }

    /**
     * SlotUpgrade overrides canTakeStack, so the lock has to be injected here (targeting Slot would
     * never run for this slot). The refmap maps this to Slot.func_82869_a in production.
     */
    @Inject(method = "canTakeStack", at = @At("HEAD"), cancellable = true)
    private void gtmt$canTakeStack(EntityPlayer player, CallbackInfoReturnable<Boolean> cir) {
        Slot self = (Slot) (Object) this;
        if (!(self.inventory instanceof InventoryUpgrade inventoryUpgrade)) {
            return;
        }

        if (!gtmt$isCustomStorageUpgrade(self.getStack())) {
            return;
        }

        cir.setReturnValue(inventoryUpgrade.canRemoveStorageUpgrade(self.getSlotIndex()));
    }
}

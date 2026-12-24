package com.github.gtexpert.gtmt.mixins.storagedrawers;

import javax.annotation.Nonnull;

import net.minecraft.item.ItemStack;

import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.jaquadro.minecraft.storagedrawers.StorageDrawers;
import com.jaquadro.minecraft.storagedrawers.api.storage.EnumBasicDrawer;
import com.jaquadro.minecraft.storagedrawers.api.storage.IDrawerGroup;
import com.jaquadro.minecraft.storagedrawers.block.tile.TileEntityDrawers;
import com.jaquadro.minecraft.storagedrawers.block.tile.tiledata.UpgradeData;
import com.jaquadro.minecraft.storagedrawers.core.ModItems;
import com.jaquadro.minecraft.storagedrawers.item.EnumUpgradeStorage;

import com.github.gtexpert.gtmt.integration.storagedrawers.DrawerCapacityUtil;
import com.github.gtexpert.gtmt.integration.storagedrawers.api.IStorageMultiplier;
import com.github.gtexpert.gtmt.integration.storagedrawers.storageupgrades.IGTMaterialStorageUpgrade;

@Mixin(targets = "com.jaquadro.minecraft.storagedrawers.block.tile.TileEntityDrawers$DrawerUpgradeData", remap = false)
public abstract class DrawerUpgradeDataMixin extends UpgradeData {

    @Unique
    private static final int MAX_MULTIPLIER = Integer.MAX_VALUE /
            (StorageDrawers.config.getBlockBaseStorage(EnumBasicDrawer.FULL1.getUnlocalizedName()) * 64);

    protected DrawerUpgradeDataMixin() {
        super(0);
    }

    @Shadow(aliases = "this$0")
    private TileEntityDrawers gtmt$outer;

    @Shadow
    public abstract boolean canAddUpgrade(@Nonnull ItemStack upgrade);

    @Unique
    private int gtmt$clampEffectiveMultiplier(long raw) {
        if (raw <= 1L) {
            return 1;
        }
        if (raw >= MAX_MULTIPLIER) {
            return MAX_MULTIPLIER;
        }
        return (int) raw;
    }

    @Unique
    private boolean gtmt$canHoldAfterUpgradeChange(int effectiveMultiplierBefore, int effectiveCapacityBefore,
                                                   int effectiveMultiplierAfter, int effectiveCapacityAfter) {
        long capacityDelta = (long) effectiveMultiplierAfter * effectiveCapacityAfter -
                (long) effectiveMultiplierBefore * effectiveCapacityBefore;
        return DrawerCapacityUtil.canHoldAfterCapacityChange((IDrawerGroup) gtmt$outer, capacityDelta);
    }

    @Unique
    private int gtmt$getCustomMultiplier(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }

        if (stack.getItem() instanceof IGTMaterialStorageUpgrade upgrade) {
            return upgrade.getStorageMultiplier(stack);
        }

        return 0;
    }

    @Unique
    private int gtmt$getMultiplierOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }

        if (stack.getItem() == ModItems.upgradeStorage) {
            int level = EnumUpgradeStorage.byMetadata(stack.getMetadata()).getLevel();
            return StorageDrawers.config.getStorageUpgradeMultiplier(level);
        }

        return gtmt$getCustomMultiplier(stack);
    }

    @Unique
    private long gtmt$getRawTotalMultiplier() {
        return ((IStorageMultiplier) (Object) this).gtmt$getRawStorageMultiplier();
    }

    @Unique
    private long gtmt$normalizeRawMultiplier(long raw) {
        if (raw <= 0L) {
            return StorageDrawers.config.getStorageUpgradeMultiplier(1);
        }
        return raw;
    }

    @Unique
    private int gtmt$getEffectiveCapacityAfterSwap(ItemStack current, ItemStack add) {
        if (add.getItem() == ModItems.upgradeOneStack) {
            return 1;
        }
        if (current.getItem() == ModItems.upgradeOneStack) {
            return gtmt$outer.getDrawerCapacity();
        }
        return gtmt$outer.getEffectiveDrawerCapacity();
    }

    @Inject(method = "canRemoveUpgrade", at = @At("HEAD"), cancellable = true)
    private void gtmt$canRemoveUpgrade(int slot, CallbackInfoReturnable<Boolean> cir) {
        ItemStack upgrade = this.getUpgrade(slot);

        if (upgrade == null || upgrade.isEmpty()) {
            return;
        }

        int currentCustomMultiplier = gtmt$getCustomMultiplier(upgrade);

        if (currentCustomMultiplier <= 0) {
            return;
        }

        long rawBefore = gtmt$getRawTotalMultiplier();
        int effectiveMultiplierBefore = gtmt$clampEffectiveMultiplier(rawBefore);
        int effectiveCapacity = gtmt$outer.getEffectiveDrawerCapacity();

        long rawAfter = gtmt$normalizeRawMultiplier(rawBefore - (long) currentCustomMultiplier);
        int effectiveMultiplierAfter = gtmt$clampEffectiveMultiplier(rawAfter);

        cir.setReturnValue(gtmt$canHoldAfterUpgradeChange(effectiveMultiplierBefore, effectiveCapacity,
                effectiveMultiplierAfter, effectiveCapacity));
    }

    @Inject(method = "canSwapUpgrade", at = @At("HEAD"), cancellable = true)
    private void gtmt$canSwapUpgrade(int slot, @NotNull ItemStack add, CallbackInfoReturnable<Boolean> cir) {
        ItemStack current = this.getUpgrade(slot);
        if (current == null || current.isEmpty()) {
            return;
        }

        int currentMultiplier = gtmt$getMultiplierOf(current);
        int addMultiplier = gtmt$getMultiplierOf(add);
        boolean currentOneStack = current.getItem() == ModItems.upgradeOneStack;
        boolean addOneStack = add.getItem() == ModItems.upgradeOneStack;

        if (currentMultiplier <= 0 && addMultiplier <= 0 && !currentOneStack && !addOneStack) {
            return;
        }

        if (!this.canAddUpgrade(add)) {
            cir.setReturnValue(false);
            return;
        }

        long rawBefore = gtmt$getRawTotalMultiplier();
        int effectiveMultiplierBefore = gtmt$clampEffectiveMultiplier(rawBefore);
        int effectiveCapacityBefore = gtmt$outer.getEffectiveDrawerCapacity();

        long rawAfter = gtmt$normalizeRawMultiplier(rawBefore - (long) currentMultiplier + (long) addMultiplier);
        int effectiveMultiplierAfter = gtmt$clampEffectiveMultiplier(rawAfter);
        int effectiveCapacityAfter = gtmt$getEffectiveCapacityAfterSwap(current, add);

        cir.setReturnValue(gtmt$canHoldAfterUpgradeChange(effectiveMultiplierBefore, effectiveCapacityBefore,
                effectiveMultiplierAfter, effectiveCapacityAfter));
    }
}

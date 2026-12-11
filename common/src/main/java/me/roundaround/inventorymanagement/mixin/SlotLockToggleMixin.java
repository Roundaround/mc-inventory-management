package me.roundaround.inventorymanagement.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import me.roundaround.allay.api.MixinEnv;
import me.roundaround.inventorymanagement.config.InventoryManagementConfig;
import me.roundaround.inventorymanagement.inventory.IgnoredSlots;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
@MixinEnv(MixinEnv.Env.CLIENT)
public abstract class SlotLockToggleMixin {
  @Shadow
  @Nullable
  protected abstract SlotWidget getHoveredSlot();

  @Inject(
      method = "mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z", at = @At("HEAD"), cancellable = true
  )
  private void invMgmt$toggleLockOnCtrlClick(
      MouseButtonEvent event,
      boolean doubleClick,
      CallbackInfoReturnable<Boolean> cir
  ) {
    if (!InventoryManagementConfig.getInstance().isSlotLockingEnabled()) {
      return;
    }
    if (!Minecraft.getInstance().hasControlDown()) {
      return;
    }
    if (event.button() != InputConstants.MOUSE_BUTTON_LEFT && event.button() != InputConstants.MOUSE_BUTTON_RIGHT) {
      return;
    }

    SlotWidget hovered = this.getHoveredSlot();
    if (hovered == null) {
      return;
    }
    Slot slot = hovered.slot();
    if (!(slot.container instanceof Inventory)) {
      return;
    }

    int index = slot.getContainerSlot();
    if (!IgnoredSlots.isLockable(index)) {
      return;
    }

    InventoryManagementConfig.getInstance().toggleLockedPlayerSlot(index);
    cir.setReturnValue(true);
  }
}

package me.roundaround.inventorymanagement.mixin;

import me.roundaround.allay.api.MixinEnv;
import me.roundaround.inventorymanagement.client.InventoryManagementKeyMappings;
import me.roundaround.inventorymanagement.config.InventoryManagementConfig;
import me.roundaround.inventorymanagement.config.LockedSlotDisplay;
import me.roundaround.inventorymanagement.inventory.IgnoredSlots;
import me.roundaround.trove.client.KeyBindings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.tooltip.BelowOrAboveWidgetTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Mixin(SlotWidget.class)
@MixinEnv(MixinEnv.Env.CLIENT)
public abstract class SlotLockMixin extends AbstractWidget {
  @Unique
  private static final int INV_MGMT$LOCK_BG_TINT = 0x50000000;

  @Unique
  private static final int INV_MGMT$LOCK_BORDER = 0x22FFFFFF;

  @Unique
  private static final Component INV_MGMT$LOCK_TOOLTIP = Component.translatable(
      "inventorymanagement.tooltip.slot_locked");

  @Shadow
  @Final
  private Slot slot;

  @Shadow
  @Final
  private SlotWidget.TooltipProvider tooltipProvider;

  @Shadow
  @Final
  protected Minecraft minecraft;

  private SlotLockMixin(int x, int y, int width, int height, Component message) {
    super(x, y, width, height, message);
  }

  /**
   * Mark a locked player slot with a darkened background and a border, after the hover highlight's back layer and
   * before the item, so the marker renders <em>underneath</em> the item. The widget is the slot's full 18x18 cell: a
   * 16x16 item area with a 1px surrounding gutter.
   */
  @Inject(
      method = "extractWidgetRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At(
      value = "INVOKE",
      target = "Lnet/minecraft/client/gui/components/inventory/SlotWidget;extractSlotHighlight(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;)V",
      ordinal = 0,
      shift = At.Shift.AFTER
  )
  )
  private void invMgmt$renderLockMarker(GuiGraphicsExtractor graphics, CallbackInfo ci) {
    if (!invMgmt$shouldRenderLockMarkers() || !this.invMgmt$isLocked()) {
      return;
    }

    int x = this.getX();
    int y = this.getY();
    // Darken the 16x16 item background; shows through transparent item pixels and on empty slots.
    graphics.fill(x + 1, y + 1, x + 17, y + 17, INV_MGMT$LOCK_BG_TINT);
    // Frame the full 18x18 cell; the 1px gutter ring stays visible even under a full-bleed item.
    graphics.outline(x, y, 18, 18, INV_MGMT$LOCK_BORDER);
  }

  /**
   * Whether the locked-slot marker (background + border) should be drawn this frame, per the
   * {@code lockedSlotDisplay} config option: always in {@link LockedSlotDisplay#SHOWN}, never in
   * {@link LockedSlotDisplay#HIDDEN}, and only while the "Peek locked slots" keybind is physically held
   * in {@link LockedSlotDisplay#HOTKEY} mode. The hover tooltip is independent of this and keeps locked
   * slots discoverable even when the marker is hidden.
   */
  private static boolean invMgmt$shouldRenderLockMarkers() {
    if (!InventoryManagementConfig.getInstance().isSlotLockingEnabled()) {
      return false;
    }
    return switch (InventoryManagementConfig.getInstance().getLockedSlotDisplay()) {
      case SHOWN -> true;
      case HIDDEN -> false;
      case HOTKEY -> KeyBindings.isHeld(InventoryManagementKeyMappings.peekLockedSlots);
    };
  }

  /**
   * When a locked player slot shows its tooltip, show the slot's normal tooltip with the lock line appended below
   * it instead, or just the lock line for an empty slot or while an item is carried.
   */
  @Inject(
      method = "extractTooltipForNextRenderPass(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
      at = @At("HEAD"),
      cancellable = true
  )
  private void invMgmt$appendLockTooltip(GuiGraphicsExtractor graphics, CallbackInfo ci) {
    if (!InventoryManagementConfig.getInstance().isSlotLockingEnabled() || !this.slot.isActive() ||
        !this.invMgmt$isLocked()) {
      return;
    }
    ci.cancel();

    boolean keyboardFocused = this.isFocused() && this.minecraft.getLastInputType().isKeyboard();
    if (!this.isHovered() && !keyboardFocused) {
      return;
    }

    Tooltip itemTooltip = this.slot.hasItem() && this.minecraft.player.containerMenu.getCarried().isEmpty() ?
        this.tooltipProvider.forSlot(this.slot) :
        null;
    List<FormattedCharSequence> lines = new ArrayList<>();
    if (itemTooltip != null) {
      lines.addAll(itemTooltip.toCharSequence(this.minecraft));
    }
    lines.add(INV_MGMT$LOCK_TOOLTIP.getVisualOrderText());

    ClientTooltipPositioner positioner = this.isHovered() ?
        DefaultTooltipPositioner.INSTANCE :
        new BelowOrAboveWidgetTooltipPositioner(this.getRectangle());
    graphics.setTooltipForNextFrame(
        this.minecraft.font,
        lines,
        itemTooltip == null ? Optional.empty() : itemTooltip.component(),
        positioner,
        graphics.mouseX(),
        graphics.mouseY(),
        this.isFocused(),
        itemTooltip == null ? null : itemTooltip.style(),
        itemTooltip == null ? 0 : itemTooltip.linesBeforeExtraSpace(this.minecraft)
    );
  }

  @Unique
  private boolean invMgmt$isLocked() {
    return this.slot.container instanceof Inventory && IgnoredSlots.isLockable(this.slot.getContainerSlot()) &&
        InventoryManagementConfig.getInstance().getLockedPlayerSlots().contains(this.slot.getContainerSlot());
  }
}

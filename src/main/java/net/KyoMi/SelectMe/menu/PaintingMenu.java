package net.KyoMi.SelectMe.menu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public class PaintingMenu extends AbstractContainerMenu {

    // Конструктор для клиента (вызывается из MenuType)
    public PaintingMenu(int containerId, Inventory playerInventory) {
        super(ModMenus.PAINTING_MENU.get(), containerId);
        // Здесь можно добавить слоты, если нужно
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}

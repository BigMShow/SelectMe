package net.KyoMi.SelectMe.menu;

import net.KyoMi.SelectMe.SelectMe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, SelectMe.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<PaintingMenu>> PAINTING_MENU =
            MENU_TYPES.register("painting_menu", () ->
                    new MenuType<>(PaintingMenu::new, FeatureFlags.VANILLA_SET)
            );
}

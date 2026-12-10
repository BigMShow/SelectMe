package net.KyoMi.SelectMe.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Painting.class)
public class PaintingMixin {

    @Inject(method = "getPickResult", at = @At("HEAD"), cancellable = true)
    private void onGetPickResult(CallbackInfoReturnable<ItemStack> cir) {
        Painting painting = (Painting) (Object) this;
        ItemStack stack = new ItemStack(Items.PAINTING);

        // Создаём NBT-тег, который будет хранить данные сущности
        CompoundTag entityTag = new CompoundTag();
        entityTag.putString("id", "minecraft:painting");
        // Сохраняем ID варианта (например, "minecraft:kebab")
        entityTag.putString("variant", painting.getVariant().value().assetId().toString());

        // Упаковываем тег в CustomData и устанавливаем в компонент ENTITY_DATA
        stack.set(DataComponents.ENTITY_DATA, CustomData.of(entityTag));

        cir.setReturnValue(stack);
    }
}
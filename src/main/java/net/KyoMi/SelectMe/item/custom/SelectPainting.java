package net.KyoMi.SelectMe.item.custom;

import net.KyoMi.SelectMe.ModDataComponents;
import net.KyoMi.SelectMe.menu.PaintingMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class SelectPainting extends Item {
    public SelectPainting(Properties properties) {
        super(properties);
    }

    // Существующий метод use (открытие GUI по воздуху/Shift+ПКМ)
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (containerId, playerInventory, p) -> new PaintingMenu(containerId, playerInventory),
                    Component.literal("Размести картину мечты")
            ));
        }
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    // НОВЫЙ МЕТОД: Вызывается при клике ПКМ по блоку
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction direction = context.getClickedFace();

        // 1. Картины можно вешать только на стены (не на пол и не на потолок)
        if (direction.getAxis().isVertical()) {
            return InteractionResult.FAIL;
        }

        // 2. ВАЖНО: Картина размещается в ПУСТОМ блоке, СОСЕДНЕМ с тем, по которому кликнули
        BlockPos placePos = pos.relative(direction);

        // На клиенте просто возвращаем успех для анимации руки
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();

        // 3. Получаем сохранённый ID картины из предмета
        ResourceLocation savedId = stack.get(ModDataComponents.SELECTED_PAINTING.get());
        if (savedId == null) {
            savedId = ResourceLocation.withDefaultNamespace("kebab"); // Дефолтная картина
        }

        var registry = level.registryAccess().registryOrThrow(Registries.PAINTING_VARIANT);
        var holderOpt = registry.getHolder(savedId);

        if (holderOpt.isEmpty()) {
            if (player != null) {
                player.sendSystemMessage(Component.literal("Неизвестный вариант картины!"));
            }
            return InteractionResult.FAIL;
        }

        Holder<PaintingVariant> variantHolder = holderOpt.get();

        // 4. Создаем сущность картины
        Painting painting = new Painting(level, placePos, direction, variantHolder);

        // 5. Проверяем, помещается ли она туда (проверка на наличие стен за ней)
        if (!painting.survives()) {
            if (player != null) {
                player.sendSystemMessage(Component.literal("this picture is soooo biiiiig.... Mhhh.....(｡•́︿•̀｡)"));
            }
            return InteractionResult.FAIL;
        }

        // НОВАЯ ЛОГИКА: Проверка инвентаря в режиме выживания
        if (player != null && !player.isCreative()) {
            boolean hasPainting = false;

            // Ищем обычную картину в инвентаре
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack invStack = player.getInventory().getItem(i);
                // Проверяем, что это обычная картина
                if (invStack.is(net.minecraft.world.item.Items.PAINTING)) {
                    invStack.shrink(1); // Забираем ровно одну штуку
                    hasPainting = true;
                    break; // Нашли и забрали, дальше не ищем
                }
            }

            // Если картин не нашлось — не даём поставить
            if (!hasPainting) {
                return InteractionResult.FAIL;
            }
        }


        // 6. Все отлично, ставим картину в мир
        level.addFreshEntity(painting);
        painting.playPlacementSound();

        return InteractionResult.SUCCESS;
    }
}
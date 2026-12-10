package net.KyoMi.SelectMe.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.KyoMi.SelectMe.ModDataComponents;
import net.KyoMi.SelectMe.item.custom.SelectPainting;
import net.KyoMi.SelectMe.menu.PaintingMenu;
import net.KyoMi.SelectMe.network.SelectPaintingPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.util.*;

public class PaintingScreen extends AbstractContainerScreen<PaintingMenu> {

    // Путь к нашей текстуре. Обязательно проверьте, что мод ID совпадает (selectme)
    // === Текстуры (замените пути на свои) ===
    private static final ResourceLocation BG_TEXTURE = ResourceLocation.fromNamespaceAndPath("selectme", "textures/gui/painting_background.png");
    private static final ResourceLocation ARROW_LEFT = ResourceLocation.fromNamespaceAndPath("selectme", "textures/gui/arrow_left.png");
    private static final ResourceLocation ARROW_LEFT_HOVER = ResourceLocation.fromNamespaceAndPath("selectme", "textures/gui/arrow_left_hover.png");
    private static final ResourceLocation ARROW_LEFT_PRESSED = ResourceLocation.fromNamespaceAndPath("selectme", "textures/gui/arrow_left_pressed.png");
    private static final ResourceLocation ARROW_RIGHT = ResourceLocation.fromNamespaceAndPath("selectme", "textures/gui/arrow_right.png");
    private static final ResourceLocation ARROW_RIGHT_HOVER = ResourceLocation.fromNamespaceAndPath("selectme", "textures/gui/arrow_right_hover.png");
    private static final ResourceLocation ARROW_RIGHT_PRESSED = ResourceLocation.fromNamespaceAndPath("selectme", "textures/gui/arrow_right_pressed.png");

    // === Данные ===
    private List<PaintingVariant> allVariants;
    private Map<Integer, Map<Integer, List<PaintingVariant>>> variantsBySize; // width -> height -> list
    private List<int[]> availableSizes; // [width, height]
    private int currentSizeIndex = 0;
    private int currentVariantIndex = 0;

    // === Позиции элементов ===
    private int sizeArrowLeftX, sizeArrowLeftY;
    private int sizeArrowRightX, sizeArrowRightY;
    private int variantArrowLeftX, variantArrowLeftY;
    private int variantArrowRightX, variantArrowRightY;
    private int sizeFieldX, sizeFieldY, sizeFieldW, sizeFieldH;
    private int variantFieldX, variantFieldY, variantFieldW, variantFieldH;
    private int previewX, previewY, previewW, previewH;

    // === Состояние нажатия (для эффекта «почернения») ===
    private long lastClickTime = 0;
    private int clickedArrow = -1; // 0: size left, 1: size right, 2: variant left, 3: variant right
    private static final long PRESS_DURATION_MS = 150;

    public PaintingScreen(PaintingMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);

        // Задаем размеры нашего интерфейса.
        this.imageWidth = 256;
        this.imageHeight = 256;
    }


    @Override
    protected void init() {
        super.init();
        loadPaintingData();
        setupPositions();
        loadInitialVariant();
    }

    private void loadPaintingData() {
        // Получаем доступ к реестрам через текущий уровень
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return;

        // ИСПОЛЬЗУЕМ registryOrThrow ВМЕСТО lookupOrThrow
        var registry = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.PAINTING_VARIANT);

        // Теперь stream() доступен, так как это полноценный Registry
        allVariants = registry.stream().toList();

        // Группируем по размерам
        variantsBySize = new HashMap<>();
        for (PaintingVariant v : allVariants) {
            variantsBySize
                    .computeIfAbsent(v.width(), k -> new HashMap<>())
                    .computeIfAbsent(v.height(), k -> new ArrayList<>())
                    .add(v);
        }

        // Собираем уникальные размеры и сортируем (сначала по ширине, потом по высоте)
        Set<int[]> sizeSet = new HashSet<>();
        for (var wEntry : variantsBySize.entrySet()) {
            for (var hEntry : wEntry.getValue().entrySet()) {
                sizeSet.add(new int[]{wEntry.getKey(), hEntry.getKey()});
            }
        }
        availableSizes = new ArrayList<>(sizeSet);
        availableSizes.sort(Comparator.<int[]>comparingInt(a -> a[0]).thenComparingInt(a -> a[1]));

        // Сбрасываем индексы на первый доступный размер
        currentSizeIndex = 0;
        currentVariantIndex = 0;
    }

    // Позиции по умолчанию
    private void setupPositions() {
        int left = (this.width - this.imageWidth) / 2;
        int top = (this.height - this.imageHeight) / 2;

        // Позиции стрелок размера (верхняя строка)
        sizeArrowLeftX = left + 20 + 45;
        sizeArrowLeftY = top + 10;
        sizeArrowRightX = left + 130 + 45;
        sizeArrowRightY = top + 10;

        // Позиции стрелок картины (вторая строка)
        variantArrowLeftX = left + 20 + 45;
        variantArrowLeftY = top + 40;
        variantArrowRightX = left + 130 + 45;
        variantArrowRightY = top + 40;

        // Поля ввода (просто фоны)
        sizeFieldX = left + 90;
        sizeFieldY = top + 8;
        sizeFieldW = 80;
        sizeFieldH = 20;

        variantFieldX = left + 90;
        variantFieldY = top + 38;
        variantFieldW = 80;
        variantFieldH = 20;

        // Область предпросмотра картины
        previewX = left + 10;
        previewY = top + 70;
        previewW = this.imageWidth - 20;
        previewH = this.imageHeight - 80;
    }

    private void loadInitialVariant() {
        if (Minecraft.getInstance().player == null) return;

        ItemStack stack = Minecraft.getInstance().player.getMainHandItem();
        if (!(stack.getItem() instanceof SelectPainting)) {
            stack = Minecraft.getInstance().player.getOffhandItem();
        }

        if (stack.getItem() instanceof SelectPainting) {
            ResourceLocation saved = stack.get(ModDataComponents.SELECTED_PAINTING.get());
            if (saved != null) {
                for (int i = 0; i < availableSizes.size(); i++) {
                    int[] size = availableSizes.get(i);
                    List<PaintingVariant> list = variantsBySize.get(size[0]).get(size[1]);
                    for (int j = 0; j < list.size(); j++) {
                        if (list.get(j).assetId().equals(saved)) {
                            currentSizeIndex = i;
                            currentVariantIndex = j;
                            return;
                        }
                    }
                }
            }
        }
    }

    @Override
    public void removed() {
        super.removed();
        if (Minecraft.getInstance().getConnection() != null && !availableSizes.isEmpty()) {
            int[] size = availableSizes.get(currentSizeIndex);
            List<PaintingVariant> list = variantsBySize.get(size[0]).get(size[1]);
            if (list != null && !list.isEmpty() && currentVariantIndex < list.size()) {
                ResourceLocation current = list.get(currentVariantIndex).assetId();
                // Отправляем пакет на сервер, чтобы он сохранил выбор в предмет
                Minecraft.getInstance().getConnection().send(new ServerboundCustomPayloadPacket(new SelectPaintingPayload(current)));
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int left = (this.width - this.imageWidth) / 2;
        int top = (this.height - this.imageHeight) / 2;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // Фон GUI
        guiGraphics.blit(BG_TEXTURE, left, top, 0, 0, this.imageWidth, this.imageHeight, 256, 256);

        // Отрисовка стрелок
        drawArrow(guiGraphics, sizeArrowLeftX, sizeArrowLeftY, mouseX, mouseY, 0, ARROW_LEFT, ARROW_LEFT_HOVER, ARROW_LEFT_PRESSED);
        drawArrow(guiGraphics, sizeArrowRightX, sizeArrowRightY, mouseX, mouseY, 1, ARROW_RIGHT, ARROW_RIGHT_HOVER, ARROW_RIGHT_PRESSED);
        drawArrow(guiGraphics, variantArrowLeftX, variantArrowLeftY, mouseX, mouseY, 2, ARROW_LEFT, ARROW_LEFT_HOVER, ARROW_LEFT_PRESSED);
        drawArrow(guiGraphics, variantArrowRightX, variantArrowRightY, mouseX, mouseY, 3, ARROW_RIGHT, ARROW_RIGHT_HOVER, ARROW_RIGHT_PRESSED);

        // Отрисовка выбранной картины
        renderCurrentPainting(guiGraphics);

        RenderSystem.disableBlend();
    }

    private void drawArrow(GuiGraphics g, int x, int y, int mouseX, int mouseY, int arrowId,
                           ResourceLocation normal, ResourceLocation hover, ResourceLocation pressed) {
        boolean isHovered = mouseX >= x && mouseX <= x + 16 && mouseY >= y && mouseY <= y + 16;
        boolean isPressed = clickedArrow == arrowId && (System.currentTimeMillis() - lastClickTime) < PRESS_DURATION_MS;

        ResourceLocation tex = normal;
        if (isPressed) tex = pressed;
        else if (isHovered) tex = hover;

        g.blit(tex, x, y, 0, 0, 16, 16, 16, 16);
    }

    private void renderCurrentPainting(GuiGraphics g) {
        if (availableSizes.isEmpty()) return;
        int[] size = availableSizes.get(currentSizeIndex);
        int w = size[0];
        int h = size[1];
        List<PaintingVariant> list = variantsBySize.get(w).get(h);
        if (list == null || list.isEmpty()) return;

        if (currentVariantIndex >= list.size()) currentVariantIndex = 0;
        PaintingVariant variant = list.get(currentVariantIndex);

        // 1. Получаем спрайт картины из PaintingTextureManager
        net.minecraft.client.renderer.texture.TextureAtlasSprite sprite =
                net.minecraft.client.Minecraft.getInstance()
                        .getPaintingTextures()
                        .get(variant);

        ResourceLocation assetId = variant.assetId();

        // Размер в пикселях (1 блок = 16 пикселей)
        int pxW = w * 16;
        int pxH = h * 16;

        // Масштабируем, чтобы вписать в область предпросмотра
        float scale = Math.min((float) previewW / pxW, (float) previewH / pxH);
        int drawW = (int) (pxW * scale);
        int drawH = (int) (pxH * scale);
        int drawX = previewX + (previewW - drawW) / 2;
        int drawY = previewY + (previewH - drawH) / 2;

        // 3. Отрисовываем с помощью правильного метода
        g.pose().pushPose();
        g.pose().translate(drawX, drawY, 0);
        g.pose().scale(scale, scale, 1);

        // В 1.21+ картины, поэтому используем blit
        g.blit(0, 0, 0, pxW, pxH, sprite);

        g.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // Вычисляем left и top, так как в renderLabels координаты уже относительные
        int left = (this.width - this.imageWidth) / 2;
        int top = (this.height - this.imageHeight) / 2;

        // Название размера (например, "1x1")
        if (!availableSizes.isEmpty()) {
            int[] size = availableSizes.get(currentSizeIndex);
            String sizeText = size[0] + "x" + size[1];

            // Вычисляем относительные координаты поля
            int fieldX = sizeFieldX - left;
            int fieldY = sizeFieldY - top;

            // Центрируем текст по X и Y
            int textWidth = this.font.width(sizeText);
            int textX = fieldX + (sizeFieldW - textWidth) / 2;
            int textY = fieldY + (sizeFieldH - 8) / 2; // 8 — стандартная высота шрифта

            guiGraphics.drawString(this.font, sizeText, textX, textY, 0xFFFFFF, false);
        }

        // Название картины
        if (!availableSizes.isEmpty()) {
            int[] size = availableSizes.get(currentSizeIndex);
            List<PaintingVariant> list = variantsBySize.get(size[0]).get(size[1]);
            if (list != null && !list.isEmpty() && currentVariantIndex < list.size()) {
                PaintingVariant v = list.get(currentVariantIndex);
                ResourceLocation assetId = v.assetId();
                String translationKey = "painting." + assetId.getNamespace() + "." + assetId.getPath() + ".title";
                String title = Component.translatable(translationKey).getString();

                int fieldX = variantFieldX - left;
                int fieldY = variantFieldY - top;

                int textWidth = this.font.width(title);
                int textX = fieldX + (variantFieldW - textWidth) / 2;
                int textY = fieldY + (variantFieldH - 8) / 2;

                guiGraphics.drawString(this.font, title, textX, textY, 0xFFFFFF, false);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (isHovering(sizeArrowLeftX, sizeArrowLeftY, 16, 16, mouseX, mouseY)) {
                // Воспроизводим звук клика
                Minecraft.getInstance().getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)
                );
                cycleSize(-1);
                clickedArrow = 0; lastClickTime = System.currentTimeMillis();
                return true;
            }
            if (isHovering(sizeArrowRightX, sizeArrowRightY, 16, 16, mouseX, mouseY)) {
                // Воспроизводим звук клика
                Minecraft.getInstance().getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)
                );
                cycleSize(1);
                clickedArrow = 1; lastClickTime = System.currentTimeMillis();
                return true;
            }
            if (isHovering(variantArrowLeftX, variantArrowLeftY, 16, 16, mouseX, mouseY)) {
                // Воспроизводим звук клика
                Minecraft.getInstance().getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)
                );
                cycleVariant(-1);
                clickedArrow = 2; lastClickTime = System.currentTimeMillis();
                return true;
            }
            if (isHovering(variantArrowRightX, variantArrowRightY, 16, 16, mouseX, mouseY)) {
                // Воспроизводим звук клика
                Minecraft.getInstance().getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)
                );
                cycleVariant(1);
                clickedArrow = 3; lastClickTime = System.currentTimeMillis();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void cycleSize(int direction) {
        if (availableSizes.isEmpty()) return;
        currentSizeIndex += direction;
        if (currentSizeIndex < 0) currentSizeIndex = availableSizes.size() - 1;
        if (currentSizeIndex >= availableSizes.size()) currentSizeIndex = 0;
        currentVariantIndex = 0; // сбрасываем выбор картины при смене размера
    }

    private void cycleVariant(int direction) {
        if (availableSizes.isEmpty()) return;
        int[] size = availableSizes.get(currentSizeIndex);
        List<PaintingVariant> list = variantsBySize.get(size[0]).get(size[1]);
        if (list == null || list.isEmpty()) return;
        currentVariantIndex += direction;
        if (currentVariantIndex < 0) currentVariantIndex = list.size() - 1;
        if (currentVariantIndex >= list.size()) currentVariantIndex = 0;
    }

    public boolean isHovering(int x, int y, int w, int h, double mouseX, double mouseY) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

}
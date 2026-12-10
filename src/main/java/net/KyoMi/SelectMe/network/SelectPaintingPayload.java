package net.KyoMi.SelectMe.network;

import io.netty.buffer.ByteBuf;
import net.KyoMi.SelectMe.SelectMe;
import net.KyoMi.SelectMe.ModDataComponents;
import net.KyoMi.SelectMe.item.custom.SelectPainting;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SelectPaintingPayload(ResourceLocation variantId) implements CustomPacketPayload {
    public static final Type<SelectPaintingPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SelectMe.MOD_ID, "select_painting"));

    public static final StreamCodec<ByteBuf, SelectPaintingPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, SelectPaintingPayload::variantId,
            SelectPaintingPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SelectPaintingPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            // Ищем предмет в руках
            ItemStack stack = player.getMainHandItem();
            if (!(stack.getItem() instanceof SelectPainting)) {
                stack = player.getOffhandItem();
            }
            // Сохраняем данные в предмет
            if (stack.getItem() instanceof SelectPainting) {
                stack.set(ModDataComponents.SELECTED_PAINTING.get(), payload.variantId());
            }
        });
    }
}
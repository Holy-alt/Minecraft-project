package dev.holyalt.pocketsun;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Сервер сообщает клиенту, что пора показывать финальную сцену. */
public record FinalePayload() implements CustomPacketPayload {
    public static final FinalePayload INSTANCE = new FinalePayload();
    public static final Type<FinalePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PocketSun.ID, "finale"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FinalePayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<FinalePayload> type() {
        return TYPE;
    }
}

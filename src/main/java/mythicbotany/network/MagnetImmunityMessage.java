package mythicbotany.network;

import mythicbotany.MythicBotany;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.HandlerThread;
import org.moddingx.libx.network.PacketHandler;

import javax.annotation.Nonnull;

public record MagnetImmunityMessage(int entityId, boolean immune, double x, double y, double z) implements CustomPacketPayload {

    public static final Type<MagnetImmunityMessage> TYPE = new Type<>(MythicBotany.getInstance().resource("magnet_immunity"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MagnetImmunityMessage> CODEC = StreamCodec.of(
            (buffer, msg) -> {
                buffer.writeInt(msg.entityId());
                buffer.writeBoolean(msg.immune());
                buffer.writeDouble(msg.x());
                buffer.writeDouble(msg.y());
                buffer.writeDouble(msg.z());
            },
            buffer -> new MagnetImmunityMessage(buffer.readInt(), buffer.readBoolean(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble())
    );

    @Nonnull
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static class Handler extends PacketHandler<MagnetImmunityMessage> {

        public Handler() {
            super(TYPE, PacketFlow.CLIENTBOUND, CODEC, HandlerThread.MAIN);
        }

        @Override
        public void handle(MagnetImmunityMessage msg, IPayloadContext ctx) {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientPacketHandlers.handleMagnetImmunity(msg);
            }
        }
    }
}

package mythicbotany.network;

import mythicbotany.MythicBotany;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.HandlerThread;
import org.moddingx.libx.network.PacketHandler;

import javax.annotation.Nonnull;

public record ParticleMessage(ResourceLocation particleId, double x, double y, double z, int amount, double xm, double ym, double zm, double xd, double yd, double zd, boolean randomizePosition) implements CustomPacketPayload {

    public static final Type<ParticleMessage> TYPE = new Type<>(MythicBotany.getInstance().resource("particle"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ParticleMessage> CODEC = StreamCodec.of(
            (buffer, msg) -> {
                buffer.writeResourceLocation(msg.particleId());
                buffer.writeDouble(msg.x());
                buffer.writeDouble(msg.y());
                buffer.writeDouble(msg.z());
                buffer.writeInt(msg.amount());
                buffer.writeDouble(msg.xm());
                buffer.writeDouble(msg.ym());
                buffer.writeDouble(msg.zm());
                buffer.writeDouble(msg.xd());
                buffer.writeDouble(msg.yd());
                buffer.writeDouble(msg.zd());
                buffer.writeBoolean(msg.randomizePosition());
            },
            buffer -> new ParticleMessage(
                    buffer.readResourceLocation(),
                    buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                    buffer.readInt(),
                    buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                    buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                    buffer.readBoolean()
            )
    );

    @Nonnull
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static class Handler extends PacketHandler<ParticleMessage> {

        public Handler() {
            super(TYPE, PacketFlow.CLIENTBOUND, CODEC, HandlerThread.MAIN);
        }

        @Override
        public void handle(ParticleMessage msg, IPayloadContext ctx) {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientPacketHandlers.handleParticle(msg);
            }
        }
    }
}

package mythicbotany.network;

import mythicbotany.MythicBotany;
import net.minecraft.core.BlockPos;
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

public record InfusionMessage(BlockPos pos, double progress, int fromColor, int toColor) implements CustomPacketPayload {

    public static final Type<InfusionMessage> TYPE = new Type<>(MythicBotany.getInstance().resource("infusion"));
    public static final StreamCodec<RegistryFriendlyByteBuf, InfusionMessage> CODEC = StreamCodec.of(
            (buffer, msg) -> {
                buffer.writeBlockPos(msg.pos());
                buffer.writeDouble(msg.progress());
                buffer.writeInt(msg.fromColor());
                buffer.writeInt(msg.toColor());
            },
            buffer -> new InfusionMessage(buffer.readBlockPos(), buffer.readDouble(), buffer.readInt(), buffer.readInt())
    );

    @Nonnull
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static class Handler extends PacketHandler<InfusionMessage> {

        public Handler() {
            super(TYPE, PacketFlow.CLIENTBOUND, CODEC, HandlerThread.MAIN);
        }

        @Override
        public void handle(InfusionMessage msg, IPayloadContext ctx) {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientPacketHandlers.handleInfusion(msg);
            }
        }
    }
}

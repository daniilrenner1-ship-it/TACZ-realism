package com.taczrealism.net;

import com.taczrealism.TaczRealism;
import com.taczrealism.client.ClientSounds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public class Net {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(TaczRealism.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public record Echo(float volume, float loudness) {
        void write(FriendlyByteBuf buf) {
            buf.writeFloat(volume);
            buf.writeFloat(loudness);
        }

        static Echo read(FriendlyByteBuf buf) {
            return new Echo(buf.readFloat(), buf.readFloat());
        }
    }

    public static void register() {
        CHANNEL.registerMessage(0, Echo.class, Echo::write, Echo::read, (msg, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ClientSounds.echo(msg.volume(), msg.loudness())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendEcho(ServerPlayer player, float volume, float loudness) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Echo(volume, loudness));
    }
}

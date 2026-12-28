package com.taczrealism.net;

import com.taczrealism.TaczRealism;
import com.taczrealism.client.ClientFx;
import com.taczrealism.feature.GunCondition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public class Net {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(TaczRealism.ID, "main"), () -> "2", "2"::equals, "2"::equals);

    public record Shot(int shooter, int casing, int delay, boolean suppressed) {}
    public record Explosion(double x, double y, double z) {}
    public record Animation() {}
    public record Clear() {}

    public static void register() {
        CHANNEL.registerMessage(0, Shot.class, (m, b) -> {
            b.writeInt(m.shooter());
            b.writeInt(m.casing());
            b.writeInt(m.delay());
            b.writeBoolean(m.suppressed());
        }, b -> new Shot(b.readInt(), b.readInt(), b.readInt(), b.readBoolean()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ClientFx.shot(m.shooter(), m.casing(), m.delay(), m.suppressed())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(1, Explosion.class, (m, b) -> {
            b.writeDouble(m.x());
            b.writeDouble(m.y());
            b.writeDouble(m.z());
        }, b -> new Explosion(b.readDouble(), b.readDouble(), b.readDouble()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ClientFx.explosion(m.x(), m.y(), m.z())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(2, Animation.class, (m, b) -> {}, b -> new Animation(), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ClientFx.clearAnimation()));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(3, Clear.class, (m, b) -> {}, b -> new Clear(), (m, ctx) -> {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null) GunCondition.startClear(player);
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendShot(ServerPlayer to, int shooter, int casing, int delay, boolean suppressed) {
        send(to, new Shot(shooter, casing, delay, suppressed));
    }

    public static void sendExplosion(ServerPlayer to, Vec3 at) {
        send(to, new Explosion(at.x, at.y, at.z));
    }

    public static void sendAnimation(ServerPlayer to) {
        send(to, new Animation());
    }

    public static void sendClear() {
        CHANNEL.sendToServer(new Clear());
    }

    private static void send(ServerPlayer to, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> to), message);
    }
}

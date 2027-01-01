package dev.ryanhcode.sable.network.tcp;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import dev.ryanhcode.sable.network.codec.StreamCodec;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * Sends typed packets over one Fabric channel per packet id.
 * Shared by every mod built on Sable, so packets are looked up by their class.
 */
public final class SablePacketManager {
    private static final Map<Class<?>, StreamCodec<? super FriendlyByteBuf, ?>> CODECS = new ConcurrentHashMap<>();
    private static final List<Runnable> CLIENT_RECEIVERS = new ArrayList<>();

    public <P extends CustomPacketPayload> void registerClientbound(
            final CustomPacketPayload.Type<P> type,
            final StreamCodec<? super FriendlyByteBuf, P> codec,
            final BiConsumer<P, PacketContext> handler) {
        this.registerCodec(type, codec);
        CLIENT_RECEIVERS.add(() -> ClientReceiver.register(type.id(), codec, handler));
    }

    public <P extends CustomPacketPayload> void registerServerbound(
            final CustomPacketPayload.Type<P> type,
            final StreamCodec<? super FriendlyByteBuf, P> codec,
            final BiConsumer<P, ServerPacketContext> handler) {
        this.registerCodec(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type.id(), (server, player, listener, buffer, sender) -> {
            final P packet = codec.decode(buffer);
            server.execute(() -> handler.accept(packet, new ServerPacketContext(player)));
        });
    }

    private <P extends CustomPacketPayload> void registerCodec(final CustomPacketPayload.Type<P> type, final StreamCodec<? super FriendlyByteBuf, P> codec) {
        if (CODECS.putIfAbsent(type.packetClass(), codec) != null) {
            throw new IllegalArgumentException("Duplicate packet: " + type.id());
        }
    }

    /**
     * Must be called once from the client entrypoint, after every mod registered its packets.
     */
    public static void registerClientReceivers() {
        CLIENT_RECEIVERS.forEach(Runnable::run);
        CLIENT_RECEIVERS.clear();
    }

    @SuppressWarnings("unchecked")
    private static FriendlyByteBuf encode(final CustomPacketPayload packet) {
        final StreamCodec<? super FriendlyByteBuf, CustomPacketPayload> codec = (StreamCodec<? super FriendlyByteBuf, CustomPacketPayload>) CODECS.get(packet.getClass());
        if (codec == null) {
            throw new IllegalStateException("Packet was never registered: " + packet.getClass().getName());
        }
        final FriendlyByteBuf buffer = PacketByteBufs.create();
        codec.encode(buffer, packet);
        return buffer;
    }

    public static PacketSink player(final ServerPlayer player) {
        return packet -> player.connection.send(clientboundVanillaPacket(packet));
    }

    public static PacketSink all(final MinecraftServer server) {
        return packet -> server.getPlayerList().broadcastAll(clientboundVanillaPacket(packet));
    }

    public static PacketSink tracking(final ServerLevel level, final BlockPos pos) {
        return packet -> PlayerLookup.tracking(level, pos).forEach(player -> player(player).sendPacket(packet));
    }

    public static PacketSink tracking(final BlockEntity blockEntity) {
        return tracking((ServerLevel) blockEntity.getLevel(), blockEntity.getBlockPos());
    }

    public static PacketSink tracking(final Entity entity) {
        return packet -> PlayerLookup.tracking(entity).forEach(player -> player(player).sendPacket(packet));
    }

    public static PacketSink server() {
        return packet -> ClientReceiver.send(packet.type().id(), encode(packet));
    }

    /**
     * Converts a packet to a vanilla custom-payload packet, so it can keep its order inside a vanilla bundle with chunk data.
     */
    public static Packet<ClientGamePacketListener> clientboundVanillaPacket(final CustomPacketPayload packet) {
        return ServerPlayNetworking.createS2CPacket(packet.type().id(), encode(packet));
    }

    @FunctionalInterface
    public interface PacketSink {
        void sendPacket(CustomPacketPayload packet);
    }

    public record ServerPacketContext(ServerPlayer player) implements PacketContext {
        @Override
        public ServerLevel level() {
            return this.player.serverLevel();
        }
    }

    /**
     * Kept apart so a dedicated server never loads client classes.
     */
    private static final class ClientReceiver implements PacketContext {

        private static <P extends CustomPacketPayload> void register(final ResourceLocation id, final StreamCodec<? super FriendlyByteBuf, P> codec, final BiConsumer<P, PacketContext> handler) {
            ClientPlayNetworking.registerGlobalReceiver(id, (minecraft, listener, buffer, sender) -> {
                final P packet = codec.decode(buffer);
                // Bundled packets arrive on the main thread and must be handled in order with the chunk data around them
                if (minecraft.isSameThread()) {
                    handler.accept(packet, new ClientReceiver());
                } else {
                    minecraft.execute(() -> handler.accept(packet, new ClientReceiver()));
                }
            });
        }

        private static void send(final ResourceLocation id, final FriendlyByteBuf buffer) {
            ClientPlayNetworking.send(id, buffer);
        }

        @Override
        public Level level() {
            return Minecraft.getInstance().level;
        }

        @Override
        public Player player() {
            return Minecraft.getInstance().player;
        }
    }
}

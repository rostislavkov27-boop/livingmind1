package ru.livingmind.mod;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Строка «Эйрон» в списке игроков по Tab. Это только запись в списке: сам Эйрон остаётся существом мода,
 * поэтому не занимает место на сервере и не считается игроком для команд и сна.
 */
@Mod.EventBusSubscriber(modid = LivingMindMod.ID)
public final class TabList {
    private static final UUID ID = UUID.nameUUIDFromBytes("livingmind:eyron".getBytes(StandardCharsets.UTF_8));
    private static final Set<UUID> SHOWN = new HashSet<>();

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = event.getServer();
        if (event.phase != TickEvent.Phase.END || server.getTickCount() % 40 != 0) return;
        boolean present = false;
        for (ServerLevel level : server.getAllLevels())
            present |= !level.getEntities(LivingMindMod.COMPANION.get(), e -> e.isAlive()).isEmpty();
        if (!present) {
            if (!SHOWN.isEmpty()) server.getPlayerList().broadcastAll(new ClientboundPlayerInfoRemovePacket(List.of(ID)));
            SHOWN.clear();
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!SHOWN.add(player.getUUID())) continue;
            ServerPlayer entry = FakePlayerFactory.get(player.serverLevel(), new GameProfile(ID, CompanionEntity.NAME));
            player.connection.send(new ClientboundPlayerInfoUpdatePacket(EnumSet.of(
                    ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER,
                    ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LISTED,
                    ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LATENCY), List.<ServerPlayer>of(entry)));
        }
    }

    @SubscribeEvent
    public static void left(PlayerEvent.PlayerLoggedOutEvent event) { SHOWN.remove(event.getEntity().getUUID()); }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) { SHOWN.clear(); }
}

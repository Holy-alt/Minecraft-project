package dev.holyalt.pocketsun;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class Countdown {
    static final int DURATION = 3 * 60 * 20;
    private static final int CHECKS_PER_TICK = 20000;
    private static final int BLOCKS_PER_TICK = 600;

    private static final ServerBossEvent BAR = new ServerBossEvent(Component.empty(),
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);

    private Countdown() {
    }

    static void start(ServerLevel level, BlockPos pos) {
        SunData data = SunData.get(level.getServer());
        if (!data.isIdle()) {
            return;
        }
        data.phase = SunData.Phase.COUNTDOWN;
        data.pos = pos.immutable();
        data.ticks = DURATION;
        data.shell = 1;
        data.cursor = 0;
        data.setDirty();
        level.getServer().getPlayerList().broadcastSystemMessage(
                Component.translatable("pocketsun.started"), false);
    }

    static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        SunData data = SunData.get(server);
        if (data.phase != SunData.Phase.COUNTDOWN) {
            return;
        }
        data.ticks--;
        data.setDirty();
        if (data.ticks <= 0) {
            explode(server, data);
            return;
        }
        ServerLevel level = server.overworld();
        updateBar(server, data);
        destroy(level, data);
        effects(level, data);
    }

    private static void updateBar(MinecraftServer server, SunData data) {
        int seconds = (data.ticks + 19) / 20;
        BAR.setName(Component.translatable("pocketsun.timer",
                String.format("%d:%02d", seconds / 60, seconds % 60)));
        BAR.setProgress((float) data.ticks / DURATION);
        if (seconds <= 30) {
            BAR.setColor(BossEvent.BossBarColor.RED);
        } else {
            BAR.setColor(BossEvent.BossBarColor.YELLOW);
        }
        server.getPlayerList().getPlayers().forEach(BAR::addPlayer);
    }

    /** Выедает мир слоями от центра. Радиус растёт вместе с прошедшим временем. */
    private static void destroy(ServerLevel level, SunData data) {
        int max = PocketSun.RADIUS.get();
        int allowed = (int) Math.ceil((double) max * (DURATION - data.ticks) / DURATION);
        int checks = 0;
        int removed = 0;
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        while (data.shell <= allowed && checks < CHECKS_PER_TICK && removed < BLOCKS_PER_TICK) {
            int r = data.shell;
            int side = 2 * r + 1;
            if (data.cursor >= side * side * side) {
                data.shell++;
                data.cursor = 0;
                continue;
            }
            int x = data.cursor % side - r;
            int y = data.cursor / side % side - r;
            int z = data.cursor / (side * side) - r;
            data.cursor++;
            checks++;
            int distance = x * x + y * y + z * z;
            if (distance > r * r || distance <= (r - 1) * (r - 1)) {
                continue;
            }
            target.setWithOffset(data.pos, x, y, z);
            if (level.isOutsideBuildHeight(target) || !level.isLoaded(target)) {
                continue;
            }
            if (!level.getBlockState(target).isAir() && !level.getBlockState(target).is(PocketSun.SUN.get())) {
                // 2 = сообщить клиентам, 16 = не обновлять соседей (иначе лаги от воды и песка)
                level.setBlock(target, Blocks.AIR.defaultBlockState(), 2 | 16);
                removed++;
            }
        }
    }

    private static void effects(ServerLevel level, SunData data) {
        double x = data.pos.getX() + 0.5;
        double y = data.pos.getY() + 0.5;
        double z = data.pos.getZ() + 0.5;
        if (level.isLoaded(data.pos)) {
            level.sendParticles(ParticleTypes.FLAME, x, y, z, 12, 0.6, 0.6, 0.6, 0.08);
            if (data.ticks % 10 == 0) {
                level.sendParticles(ParticleTypes.LAVA, x, y, z, 8, 0.8, 0.8, 0.8, 0.0);
                level.getEntitiesOfClass(LivingEntity.class, new AABB(data.pos).inflate(6))
                        .forEach(entity -> entity.igniteForSeconds(3));
            }
        }
        int seconds = data.ticks / 20;
        if (data.ticks % 20 == 0) {
            SoundEvent sound = seconds <= 10 ? SoundEvents.NOTE_BLOCK_PLING.value() : SoundEvents.WARDEN_HEARTBEAT;
            playForEveryone(level.getServer(), sound);
        }
    }

    private static void playForEveryone(MinecraftServer server, SoundEvent sound) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.playNotifySound(sound, SoundSource.MASTER, 1.0F, 1.0F);
        }
    }

    private static void explode(MinecraftServer server, SunData data) {
        data.phase = SunData.Phase.DESTROYED;
        data.ticks = 0;
        data.setDirty();
        BAR.removeAllPlayers();
        playForEveryone(server, SoundEvents.GENERIC_EXPLODE.value());
        server.getPlayerList().getPlayers().forEach(Countdown::showFinale);
    }

    private static void showFinale(ServerPlayer player) {
        player.setGameMode(GameType.SPECTATOR);
        PacketDistributor.sendToPlayer(player, FinalePayload.INSTANCE);
    }

    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && SunData.get(player.server).phase == SunData.Phase.DESTROYED) {
            showFinale(player);
        }
    }

    static void onServerStopped(ServerStoppedEvent event) {
        BAR.removeAllPlayers();
    }

    /** Только после взрыва: вернуть игроков в выживание. Разрушенные блоки не восстанавливаются. */
    static boolean restore(MinecraftServer server) {
        SunData data = SunData.get(server);
        if (data.phase != SunData.Phase.DESTROYED) {
            return false;
        }
        data.phase = SunData.Phase.IDLE;
        data.setDirty();
        if (server.overworld().getBlockState(data.pos).is(PocketSun.SUN.get())) {
            server.overworld().removeBlock(data.pos, false);
        }
        server.getPlayerList().getPlayers().forEach(player -> player.setGameMode(GameType.SURVIVAL));
        return true;
    }
}

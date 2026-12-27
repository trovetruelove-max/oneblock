package com.oneblock;

import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.level.PistonEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class OneBlockEvents {
    public static final BlockPos ORIGIN = new BlockPos(0, 64, 0);
    private static final String JOINED = "oneblock_joined";

    /** Mod chi hoat dong trong the gioi One Block (overworld phang khong co lop nao). */
    private static boolean active(ServerLevel level) {
        return level.dimension() == Level.OVERWORLD
                && level.getChunkSource().getGenerator() instanceof FlatLevelSource flat
                && flat.settings().getLayers().isEmpty();
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        RandomPool.rebuild(server);
        ServerLevel level = server.overworld();
        if (!active(level)) return;

        OneBlockData data = OneBlockData.get(level);
        if (data.initialized) return;
        level.setBlock(ORIGIN, Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
        level.setDefaultSpawnPos(ORIGIN.above(), 0);
        level.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, server);
        level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(Config.KEEP_INVENTORY.get(), server);
        data.initialized = true;
        data.setDirty();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel level = player.server.overworld();
        if (!active(level)) return;

        CompoundTag saved = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (saved.getBoolean(JOINED)) return;
        saved.putBoolean(JOINED, true);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, saved);
        toOrigin(player, level);
        player.sendSystemMessage(Component.literal(
                "§aTầng 1: đập " + Config.DIRT_COUNT.get() + " khối đất dưới chân để nhận rương đồ!"));
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.isEndConquered()) return;
        ServerLevel level = player.server.overworld();
        if (active(level) && player.getRespawnPosition() == null) {
            toOrigin(player, level);
        }
    }

    private static void toOrigin(ServerPlayer player, ServerLevel level) {
        player.teleportTo(level, ORIGIN.getX() + 0.5, ORIGIN.getY() + 1, ORIGIN.getZ() + 0.5, 0, 45);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !(event.getPlayer() instanceof ServerPlayer player)
                || !event.getPos().equals(ORIGIN) || !active(level)) {
            return;
        }
        // Tu xu ly viec dap de khoi moi co ngay lap tuc, nguoi choi khong bi rot
        event.setCanceled(true);

        BlockState state = event.getState();
        BlockEntity blockEntity = level.getBlockEntity(ORIGIN);
        level.levelEvent(player, 2001, ORIGIN, Block.getId(state));

        // Lay het do trong ruong / thung ra truoc khi thay khoi
        if (blockEntity instanceof Container container) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                drop(level, container.removeItemNoUpdate(i));
            }
        }

        OneBlockData data = OneBlockData.get(level);
        if (!player.isCreative()) {
            ItemStack tool = player.getMainHandItem();
            if (state.canHarvestBlock(level, ORIGIN, player)) {
                for (ItemStack stack : Block.getDrops(state, level, ORIGIN, blockEntity, player, tool.copy())) {
                    drop(level, stack);
                }
                state.spawnAfterBreak(level, ORIGIN, tool, true);
                if (event.getExpToDrop() > 0) {
                    ExperienceOrb.award(level, Vec3.atCenterOf(ORIGIN.above()), event.getExpToDrop());
                }
            }
            player.awardStat(Stats.BLOCK_MINED.get(state.getBlock()));
            player.causeFoodExhaustion(0.005F);
            tool.mineBlock(level, state, ORIGIN, player);

            if (data.phase == OneBlockData.RANDOM
                    && level.random.nextDouble() < Config.ITEM_CHANCE.get()) {
                drop(level, RandomPool.randomItem(level.random));
            }
        }
        advance(level, player, data);
    }

    /** Chuyen tang va dat khoi tiep theo. */
    private static void advance(ServerLevel level, ServerPlayer player, OneBlockData data) {
        boolean giveGear = false;
        if (data.phase == OneBlockData.DIRT) {
            data.dirtBroken++;
            int need = Config.DIRT_COUNT.get();
            player.displayClientMessage(Component.literal(
                    "§eĐất: " + Math.min(data.dirtBroken, need) + "/" + need), true);
            if (data.dirtBroken >= need) {
                data.phase = OneBlockData.CHEST;
                giveGear = true;
                player.sendSystemMessage(Component.literal(
                        "§6Rương khởi đầu đã xuất hiện! Lấy đồ rồi đập rương để lên tầng 2."));
            }
        } else if (data.phase == OneBlockData.CHEST) {
            data.phase = OneBlockData.RANDOM;
            player.sendSystemMessage(Component.literal("§bTầng 2: từ giờ mọi thứ đều ngẫu nhiên!"));
        }
        data.setDirty();
        placeNext(level, data);
        if (giveGear) fillChest(level);
    }

    private static void placeNext(ServerLevel level, OneBlockData data) {
        BlockState next = switch (data.phase) {
            case OneBlockData.DIRT -> Blocks.DIRT.defaultBlockState();
            case OneBlockData.CHEST -> Blocks.CHEST.defaultBlockState();
            default -> RandomPool.randomBlock(level.random);
        };
        try {
            level.setBlock(ORIGIN, next, Block.UPDATE_ALL);
        } catch (Exception e) {
            level.setBlock(ORIGIN, Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                ORIGIN.getX() + 0.5, ORIGIN.getY() + 1.1, ORIGIN.getZ() + 0.5, 12, 0.4, 0.2, 0.4, 0);
        level.playSound(null, ORIGIN, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 0.8F);
    }

    private static void fillChest(ServerLevel level) {
        if (!(level.getBlockEntity(ORIGIN) instanceof Container chest)) return;
        ItemStack[] gear = {
                new ItemStack(Items.DIAMOND_PICKAXE),
                new ItemStack(Items.DIAMOND_AXE),
                new ItemStack(Items.STONE_SWORD),
                new ItemStack(Items.STONE_SHOVEL),
                new ItemStack(Items.STONE_HOE),
                new ItemStack(Items.CHAINMAIL_HELMET),
                new ItemStack(Items.CHAINMAIL_CHESTPLATE),
                new ItemStack(Items.CHAINMAIL_LEGGINGS),
                new ItemStack(Items.CHAINMAIL_BOOTS),
                new ItemStack(Items.BREAD, 32),
                new ItemStack(Items.TORCH, 32),
                new ItemStack(Items.CRAFTING_TABLE),
                new ItemStack(Items.FURNACE),
                new ItemStack(Items.OAK_SAPLING, 4),
                new ItemStack(Items.BONE_MEAL, 16),
                new ItemStack(Items.WATER_BUCKET),
                new ItemStack(Items.WATER_BUCKET)
        };
        for (int i = 0; i < gear.length; i++) {
            chest.setItem(i, gear[i]);
        }
        chest.setChanged();
    }

    private static void drop(ServerLevel level, ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemEntity item = new ItemEntity(level,
                ORIGIN.getX() + 0.5, ORIGIN.getY() + 1.1, ORIGIN.getZ() + 0.5, stack);
        item.setDeltaMovement(0, 0.1, 0);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    /** Neu khoi goc bi mat (enderman, ky nang cua mod khac...) thi tao lai. */
    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level
                && active(level) && level.isLoaded(ORIGIN) && level.getBlockState(ORIGIN).isAir()) {
            OneBlockData data = OneBlockData.get(level);
            if (data.initialized) placeNext(level, data);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level && active(level)) {
            event.getAffectedBlocks().remove(ORIGIN);
        }
    }

    @SubscribeEvent
    public static void onPiston(PistonEvent.Pre event) {
        if (event.getLevel() instanceof ServerLevel level && active(level)) {
            var helper = event.getStructureHelper();
            if (helper != null && helper.resolve()
                    && (helper.getToPush().contains(ORIGIN) || helper.getToDestroy().contains(ORIGIN))) {
                event.setCanceled(true);
            }
        }
    }

    /** /oneblock skip: doi khoi khac khi gap khoi loi (can bat cheat). */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("oneblock")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("skip").executes(context -> {
                    ServerLevel level = context.getSource().getServer().overworld();
                    OneBlockData data = OneBlockData.get(level);
                    if (!active(level) || data.phase != OneBlockData.RANDOM) return 0;
                    placeNext(level, data);
                    return 1;
                })));
    }
}

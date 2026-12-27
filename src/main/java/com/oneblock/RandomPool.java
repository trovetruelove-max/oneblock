package com.oneblock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.GameMasterBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/** Lay tat ca khoi va do trong registry, nen mod nao cai vao cung tu dong co mat. */
public class RandomPool {
    private static final List<Block> BLOCKS = new ArrayList<>();
    private static final List<Item> ITEMS = new ArrayList<>();

    /** Cac bien the (co NBT) cua tung mon do, lay tu tab sang tao. */
    private static final Map<Item, List<ItemStack>> VARIANTS = new HashMap<>();

    private static void collectVariants(MinecraftServer server) {
        VARIANTS.clear();
        CreativeModeTab.ItemDisplayParameters params = new CreativeModeTab.ItemDisplayParameters(
                server.getWorldData().enabledFeatures(), false, server.registryAccess());
        for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
            if (tab.getType() != CreativeModeTab.Type.CATEGORY) continue;
            try {
                tab.buildContents(params);
                for (ItemStack stack : tab.getDisplayItems()) {
                    VARIANTS.computeIfAbsent(stack.getItem(), k -> new ArrayList<>()).add(stack.copy());
                }
            } catch (Exception e) {
                // tab cua mod nao bi loi thi cac mon trong do roi ra o dang co ban
            }
        }
    }

    public static void rebuild(MinecraftServer server) {
        collectVariants(server);
        BLOCKS.clear();
        ITEMS.clear();
        for (Block block : ForgeRegistries.BLOCKS.getValues()) {
            if (!blacklisted(ForgeRegistries.BLOCKS.getKey(block)) && usable(block)) {
                BLOCKS.add(block);
            }
        }
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            if (item == Items.AIR || item == Items.BARRIER || item == Items.BEDROCK
                    || item == Items.LIGHT || item == Items.DEBUG_STICK || item == Items.KNOWLEDGE_BOOK
                    || item instanceof GameMasterBlockItem
                    || blacklisted(ForgeRegistries.ITEMS.getKey(item))) {
                continue;
            }
            ITEMS.add(item);
        }
    }

    /** Chi nhan khoi dac, dung duoc, dap vo duoc, khong roi xuong hu khong. */
    private static boolean usable(Block block) {
        try {
            BlockState state = block.defaultBlockState();
            if (state.isAir() || block instanceof FallingBlock || !state.getFluidState().isEmpty()) {
                return false;
            }
            float hardness = state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            return hardness >= 0 && hardness <= 50
                    && state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        } catch (Exception e) {
            return false; // khoi cua mod khac bi loi thi bo qua
        }
    }

    private static boolean blacklisted(ResourceLocation id) {
        if (id == null) return true;
        List<? extends String> list = Config.BLACKLIST.get();
        return list.contains(id.toString()) || list.contains(id.getNamespace());
    }

    public static BlockState randomBlock(RandomSource random) {
        if (BLOCKS.isEmpty()) return Blocks.DIRT.defaultBlockState();
        BlockState state = BLOCKS.get(random.nextInt(BLOCKS.size())).defaultBlockState();
        if (state.hasProperty(LeavesBlock.PERSISTENT)) {
            state = state.setValue(LeavesBlock.PERSISTENT, true);
        }
        return state;
    }

    public static ItemStack randomItem(RandomSource random) {
        if (ITEMS.isEmpty()) return ItemStack.EMPTY;
        // Chon mon do truoc (ti le ngang nhau), roi moi chon bien the
        Item item = ITEMS.get(random.nextInt(ITEMS.size()));
        List<ItemStack> variants = VARIANTS.get(item);
        if (variants == null) return new ItemStack(item);
        ItemStack stack = variants.get(random.nextInt(variants.size())).copy();
        stack.setCount(1);
        return stack;
    }
}

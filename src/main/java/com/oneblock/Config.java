package com.oneblock;

import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

public class Config {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue DIRT_COUNT;
    public static final ForgeConfigSpec.DoubleValue ITEM_CHANCE;
    public static final ForgeConfigSpec.BooleanValue KEEP_INVENTORY;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLACKLIST;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        DIRT_COUNT = b.comment("So khoi dat phai dap o tang 1")
                .defineInRange("dirtCount", 10, 1, 10000);
        ITEM_CHANCE = b.comment("Ti le roi them 1 do vat ngau nhien moi lan dap o tang 2 (0.0 - 1.0)")
                .defineInRange("itemChance", 0.5D, 0.0D, 1.0D);
        KEEP_INVENTORY = b.comment("Bat keepInventory khi tao the gioi (chet khong mat do)")
                .define("keepInventory", true);
        BLACKLIST = b.comment("Khoi/do khong duoc random. Ghi \"modid:ten\" hoac \"modid\" de chan ca mod")
                .defineList("blacklist", List.of("minecraft:reinforced_deepslate"), o -> o instanceof String);
        SPEC = b.build();
    }
}

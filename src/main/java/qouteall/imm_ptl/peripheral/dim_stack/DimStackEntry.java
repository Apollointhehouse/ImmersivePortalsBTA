package qouteall.imm_ptl.peripheral.dim_stack;

import qouteall.imm_ptl.core.compat.bta.BtaResourceKey;
import net.minecraft.core.world.World;
import org.apache.commons.lang3.Validate;
import org.jetbrains.annotations.Nullable;
import qouteall.q_misc_util.Helper;

// will be serialized by GSON
public class DimStackEntry {
    public String dimensionIdStr;
    public double scale = 1;
    public boolean flipped = false;
    public double horizontalRotation = 0;
    @Nullable
    public Integer topY = null;
    @Nullable
    public Integer bottomY = null;
    @Nullable
    public String bedrockReplacementStr = "minecraft:obsidian";
    public boolean connectsPrevious = true;
    public boolean connectsNext = true;

    public DimStackEntry(BtaResourceKey<World> dimension) {
        this.dimensionIdStr = dimension.location().toString();
    }

    public DimStackEntry() {}

    public BtaResourceKey<World> getDimension() {
        Validate.notNull(dimensionIdStr);
        return Helper.dimIdToKey(dimensionIdStr);
    }

    public DimStackEntry copy() {
        DimStackEntry copy = new DimStackEntry();
        copy.dimensionIdStr = dimensionIdStr;
        copy.scale = scale;
        copy.flipped = flipped;
        copy.horizontalRotation = horizontalRotation;
        copy.topY = topY;
        copy.bottomY = bottomY;
        copy.bedrockReplacementStr = bedrockReplacementStr;
        copy.connectsPrevious = connectsPrevious;
        copy.connectsNext = connectsNext;
        return copy;
    }
}

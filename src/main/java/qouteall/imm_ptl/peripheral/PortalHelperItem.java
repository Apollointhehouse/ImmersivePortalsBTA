package qouteall.imm_ptl.peripheral;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.core.InteractionResult;
import net.minecraft.core.item.BlockItem;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.TooltipFlag;
import net.minecraft.core.item.context.UseOnContext;
import net.minecraft.core.world.block.Block;

import java.util.List;

public class PortalHelperItem extends BlockItem {
    private static boolean deprecationInformed = false;

    public PortalHelperItem(Block block, Properties settings) {
        super(block, settings);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel().isClientSide()) {
            if (context.getPlayer() != null) {
                if (!deprecationInformed) {
                    deprecationInformed = true;
                    context.getPlayer().sendSystemMessage(
                        Component.translatable(
                            "imm_ptl.portal_helper_deprecated",
                            Component.literal("/portal shape sculpt")
                                .withStyle(ChatFormatting.GOLD)
                        )
                    );
                }
            }
        }

        return super.useOn(context);
    }

    @Override
    public void appendHoverText(
        ItemStack itemStack, Item.TooltipContext tooltipContext,
        List<Component> list, TooltipFlag tooltipFlag
    ) {
        super.appendHoverText(itemStack, tooltipContext, list, tooltipFlag);

        list.add(Component.translatable("imm_ptl.portal_helper_tooltip"));
    }
}

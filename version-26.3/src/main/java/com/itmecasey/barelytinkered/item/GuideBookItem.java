package com.itmecasey.barelytinkered.item;

import com.itmecasey.barelytinkered.client.screen.GuideBookScreen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** The guide book: using it opens the book screen (Materials, Parts, Augments and Stations) on the client. */
public class GuideBookItem extends Item {
    public GuideBookItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            GuideBookScreen.open();
        }
        return InteractionResult.SUCCESS;
    }
}

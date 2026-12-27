package dev.holyalt.pocketsun;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class SunBlock extends Block {
    public SunBlock(Properties properties) {
        super(properties);
    }

    /** Солнце можно поставить только в верхнем мире и только одно. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        if (level.dimension() != Level.OVERWORLD) {
            return null;
        }
        if (level instanceof ServerLevel server && !SunData.get(server.getServer()).isIdle()) {
            return null;
        }
        return super.getStateForPlacement(context);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        if (level instanceof ServerLevel server && level.dimension() == Level.OVERWORLD && !oldState.is(this)) {
            Countdown.start(server, pos);
        }
    }
}

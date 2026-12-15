package me.juancarloscp52.bedrockify.common.block;

import me.juancarloscp52.bedrockify.Bedrockify;
import me.juancarloscp52.bedrockify.common.block.cauldron.BedrockCauldronBehavior;
import me.juancarloscp52.bedrockify.common.features.cauldron.BedrockCauldronBlocks;
import me.juancarloscp52.bedrockify.common.features.cauldron.BedrockCauldronProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Allows to keep the potion fluid.
 */
public class PotionCauldronBlock extends AbstractBECauldronBlock {
    public static final IntegerProperty LEVEL = BedrockCauldronProperties.LEVEL_8;
    public static final int MAX_LEVEL = BedrockCauldronProperties.MAX_LEVEL_8;
    /**
     * The level to increase/decrease using a Glass Bottle.
     */
    public static final int BOTTLE_LEVEL = 3;
    /**
     * The level to decrease when creating tipped arrows.
     */
    public static final int ARROW_TIP_LEVEL_PER_STEP = 2;

    /**
     * How many Max Item Stacks are to be divided.
     */
    private static final int ARROW_TIP_STEP = 4;

    public PotionCauldronBlock(Properties settings) {
        super(settings, BedrockCauldronBehavior.POTION_CAULDRON_BEHAVIOR);
        this.registerDefaultState(this.getStateDefinition().any().setValue(LEVEL, 2));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    @Override
    public boolean isFull(BlockState state) {
        return state.getValue(LEVEL) == MAX_LEVEL;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, Direction direction) {
        return (int) Math.ceil((float) state.getValue(LEVEL) / MAX_LEVEL * LayeredCauldronBlock.MAX_FILL_LEVEL);
    }

    @Override
    public double getContentHeight(BlockState state) {
        return Mth.lerp((float) state.getValue(LEVEL) / MAX_LEVEL, 0.375, 0.9375);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    public void animateTick(BlockState state, Level world, BlockPos pos, RandomSource random) {
        if (world == null || pos == null || state == null) {
            return;
        }
        if (random.nextInt() % 7 != 0) {
            return;
        }

        world.getBlockEntity(pos, BedrockCauldronBlocks.WATER_CAULDRON_ENTITY).ifPresent(blockEntity -> {
            final int effectColor = blockEntity.getTintColor();
            final float red = ((effectColor >> 16) & 0xff) / 255.f;
            final float green = ((effectColor >> 8) & 0xff) / 255.f;
            final float blue = (effectColor & 0xff) / 255.f;
            final double offsetY;
            if (state.getBlock() instanceof PotionCauldronBlock potionCauldronBlock) {
                offsetY = potionCauldronBlock.getContentHeight(state);
            } else {
                offsetY = 0.5;
            }
            final double x = pos.getX() + 0.45 + random.nextDouble() * 0.2;
            final double y = pos.getY() + offsetY;
            final double z = pos.getZ() + 0.45 + random.nextDouble() * 0.2;
            world.addParticle(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, red, green, blue), x, y, z, red, green, blue);
        });
    }

    /**
     * Tries to take out the fluid. If succeeded, the {@link BlockState} will be changed.
     *
     * @param state The BlockState that contains the state of {@link PotionCauldronBlock}.
     * @param world The instance of {@link Level}.
     * @param pos   Target block position.
     * @return <code>true</code> if it can be taken out.
     */
    public static boolean tryPickFluid(BlockState state, Level world, BlockPos pos) {
        if (world.isClientSide()) {
            return false;
        }

        if (!state.hasProperty(LEVEL)) {
            Bedrockify.LOGGER.error(
                    "[{}] cannot retrieve fluid level", Bedrockify.class.getSimpleName(),
                    new IllegalStateException("BlockState of %s does not have state: %s".formatted(state.getBlock(), LEVEL)));
            return false;
        }

        final int currentLevel = state.getValue(LEVEL);
        if (currentLevel < MAX_LEVEL - BOTTLE_LEVEL * 2) {
            return false;
        }

        final int nextLevel = currentLevel - BOTTLE_LEVEL;
        final BlockState blockState = (nextLevel <= 0) ? Blocks.CAULDRON.defaultBlockState() : state.setValue(LEVEL, nextLevel);
        world.setBlockAndUpdate(pos, blockState);
        world.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(blockState));

        return true;
    }

    /**
     * Gets the maximum number of available stack count for creating Tipped Arrow.<br>
     * This calculation is based on {@link #ARROW_TIP_STEP} and {@link #ARROW_TIP_LEVEL_PER_STEP}.
     * The result is as follows:<br>
     * <ul>
     *     <li>fluid: 2 - Potion 1x<br>
     *     <pre>16 * floor( 2 / 2) => 16 * 1 => returns 16</pre></li>
     *     <li>fluid: 5 - Potion 2x<br>
     *     <pre>16 * floor( 5 / 2) => 16 * 2 => returns 32</pre></li>
     *     <li>fluid: 8: MAX - Potion 3x<br>
     *     <pre>16 * floor( 8 / 2) => 16 * 4 => returns 64</pre></li>
     *     <li>fluid: 6 - when level is full and then 16 arrows tipped<br>
     *     <pre>16 * floor( 6 / 2) => 16 * 3 => returns 48</pre></li>
     * </ul>
     *
     * @param itemStack Target {@link ItemStack} that for creating Tipped Arrow.
     * @param state     The {@link BlockState} that contains the state of {@link PotionCauldronBlock}.
     * @return The stack count.
     * @see PotionCauldronBlock#getArrowTipStepCount
     */
    public static int getMaxTippedArrowCount(ItemStack itemStack, BlockState state) {
        if (!state.hasProperty(LEVEL)) {
            Bedrockify.LOGGER.error(
                    "[{}] cannot retrieve fluid level", Bedrockify.class.getSimpleName(),
                    new IllegalStateException("BlockState of %s does not have the state: LEVEL".formatted(state.getBlock())));
            return 0;
        }

        final int mul = (int) Math.floor((float) state.getValue(LEVEL) / ARROW_TIP_LEVEL_PER_STEP);
        return Math.min(getArrowTipStepCount(itemStack) * mul, itemStack.getCount());
    }

    /**
     * Gets the level to decrease the fluid.<br>
     * This calculation is based on {@link #ARROW_TIP_STEP} and {@link #ARROW_TIP_LEVEL_PER_STEP}.
     * The result is as follows:<br>
     * <ul>
     *     <li>count: 16<br>
     *     <pre>(ceil(16 / 16) + 0) * 2 - 0 => 1 * 2 - 0 => returns 2</pre></li>
     *     <li>count: 32<br>
     *     <pre>(ceil(32 / 16) + 1) * 2 - 1 => 3 * 2 - 1 => returns 5</pre></li>
     *     <li>count: 48<br>
     *     <pre>(ceil(48 / 16) + 1) * 2 - 2 => 4 * 2 - 2 => returns 6</pre></li>
     *     <li>count: 64<br>
     *     <pre>(ceil(64 / 16) + 2) * 2 - 3 => 6 * 2 - 3 => returns 9</pre></li>
     * </ul>
     *
     * @param itemStack Target {@link ItemStack} that for creating Tipped Arrow.
     * @param count     The item count in stack.
     * @return The fluid level to decrease.
     * @see PotionCauldronBlock#getArrowTipStepCount
     */
    public static int getDecLevelByStack(ItemStack itemStack, int count) {
        if (count <= 0) {
            return 0;
        }

        final int step = (int) Math.ceil((float) count / getArrowTipStepCount(itemStack));
        return (step + (step >> 1)) * ARROW_TIP_LEVEL_PER_STEP - (step - 1);
    }

    /**
     * Returns the step count.<br>
     * The count will be divided by {@link #ARROW_TIP_STEP} for the maximum number that can retrieve by {@link ItemStack#getMaxStackSize}.<br>
     * Default return value is <code>16</code>.
     *
     * @param itemStack Target item stack.
     * @return Divided by {@link #ARROW_TIP_STEP}.
     */
    private static int getArrowTipStepCount(ItemStack itemStack) {
        return (int) Math.ceil((float) itemStack.getMaxStackSize() / ARROW_TIP_STEP);
    }
}

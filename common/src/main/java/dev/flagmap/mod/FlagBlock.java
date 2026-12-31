package dev.flagmap.mod;

import java.util.UUID;
import java.util.function.Consumer;
import dev.flagmap.core.Colors;
import dev.flagmap.core.Waypoint;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** One block for every color. The model is the pole; the client draws the cloth and beam. */
public class FlagBlock extends Block {
    private static final VoxelShape SHAPE = Block.createCuboidShape(6, 0, 6, 10, 16, 10);
    /** Set by the client at startup, so this class never touches client-only code. */
    public static Consumer<BlockPos> openScreen = pos -> {};

    public FlagBlock(Settings settings) { super(settings); }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!(world instanceof ServerWorld sw) || !(placer instanceof ServerPlayerEntity player)) return;
        Text custom = stack.get(DataComponentTypes.CUSTOM_NAME);
        ServerLogic.createFlag(sw, pos, player, custom == null ? "Bandera" : custom.getString(), FlagItem.colorOf(stack));
    }

    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                             PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof DyeItem dye)) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (world instanceof ServerWorld sw && player instanceof ServerPlayerEntity sp) {
            if (ServerLogic.dyeFlag(sw, pos, sp, Colors.DYES[dye.getColor().getId()]) && !sp.isCreative()) {
                stack.decrement(1);
            }
        }
        return ItemActionResult.success(world.isClient);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient) openScreen.accept(pos);
        return ActionResult.success(world.isClient);
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        // Creative: forget the waypoint first, so onStateReplaced has nothing to drop.
        if (world instanceof ServerWorld sw && player.isCreative()) ServerLogic.removeFlag(sw, pos);
        return super.onBreak(world, pos, state, player);
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (world instanceof ServerWorld sw && !state.isOf(newState.getBlock())) {
            Waypoint w = ServerLogic.removeFlag(sw, pos);
            if (w != null) Block.dropStack(world, pos, stackFor(w));
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    public static ItemStack stackFor(Waypoint w) {
        ItemStack stack = new ItemStack(FlagMapMod.FLAG_ITEM);
        stack.set(DataComponentTypes.DYED_COLOR, new DyedColorComponent(w.rgb(), true));
        if (!w.name().equals("Bandera")) stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal(w.name()));
        return stack;
    }
}

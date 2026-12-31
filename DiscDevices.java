package discman;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Material;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class DiscDevices {
    public static final Block STAND = new DeviceBlock(true);
    public static final Block PROJECTOR = new DeviceBlock(false);
    public static final Item SHOULDER_PLAYER = new Item(new Item.Settings().group(ItemGroup.TOOLS).maxCount(1)) {
        @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack player = user.getStackInHand(hand);
            Hand otherHand = hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND;
            ItemStack other = user.getStackInHand(otherHand);
            if (!user.isSneaking()) {
                if (!world.isClient) user.sendMessage(new TranslatableText("message.discman.shoulder_hint"), true);
                return TypedActionResult.success(player, world.isClient);
            }
            if (other.isEmpty() ? Discman.inserted(player) < 0 : Discman.discIndex(other.getItem()) < 0)
                return TypedActionResult.pass(player);
            if (user.isSpectator()) return TypedActionResult.pass(player);
            if (!world.isClient) {
                ItemStack previous = Discman.readDisc(player.getSubNbt("Disc"));
                Discman.writeDisc(player, other);
                user.setStackInHand(otherHand, previous);
                user.getInventory().markDirty();
                user.playSound(SoundEvents.BLOCK_COPPER_PLACE, .6f, 1.4f);
            }
            // One exchange per press, even when the button is held.
            user.setCurrentHand(hand);
            return TypedActionResult.consume(player);
        }

        @Override public int getMaxUseTime(ItemStack stack) { return 72000; }

        @Override public void appendTooltip(ItemStack stack, World world, java.util.List<net.minecraft.text.Text> lines,
                                            net.minecraft.client.item.TooltipContext context) {
            super.appendTooltip(stack, world, lines, context);
            int disc = Discman.inserted(stack);
            lines.add(new TranslatableText(disc < 0 ? "message.discman.shoulder_hint" : "item.discman.shoulder_record",
                    disc < 0 ? "" : Discman.DISC_ITEMS[disc].getName()));
        }
    };
    public static BlockEntityType<DiscDeviceEntity> DEVICE;

    private DiscDevices() {}

    static void register() {
        registerBlock("disc_stand", STAND);
        registerBlock("disc_projector", PROJECTOR);
        Registry.register(Registry.ITEM, id("shoulder_player"), SHOULDER_PLAYER);
        DEVICE = Registry.register(Registry.BLOCK_ENTITY_TYPE, id("disc_device"),
                FabricBlockEntityTypeBuilder.create(DiscDeviceEntity::new, STAND, PROJECTOR).build());
    }

    private static void registerBlock(String name, Block block) {
        Registry.register(Registry.BLOCK, id(name), block);
        Registry.register(Registry.ITEM, id(name), new BlockItem(block, new Item.Settings().group(ItemGroup.DECORATIONS)));
    }

    private static Identifier id(String path) { return new Identifier("discman", path); }

    public static int companion(PlayerEntity player) {
        ItemStack stack = player.getOffHandStack();
        return stack.isOf(SHOULDER_PLAYER) ? Discman.inserted(stack) : -1;
    }

    private static final class DeviceBlock extends BlockWithEntity {
        private static final VoxelShape BASE = Block.createCuboidShape(1, 0, 1, 15, 5, 15);
        private static final VoxelShape NORTH = Block.createCuboidShape(0, 0, 11, 16, 16, 16);
        private static final VoxelShape SOUTH = Block.createCuboidShape(0, 0, 0, 16, 16, 5);
        private static final VoxelShape WEST = Block.createCuboidShape(11, 0, 0, 16, 16, 16);
        private static final VoxelShape EAST = Block.createCuboidShape(0, 0, 0, 5, 16, 16);

        private final boolean stand;

        DeviceBlock(boolean stand) {
            super(AbstractBlock.Settings.of(Material.METAL).strength(2.2f).sounds(BlockSoundGroup.COPPER).nonOpaque());
            this.stand = stand;
            setDefaultState(getStateManager().getDefaultState()
                    .with(Properties.HORIZONTAL_FACING, Direction.SOUTH).with(Properties.ATTACHED, stand));
        }

        @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(Properties.HORIZONTAL_FACING, Properties.ATTACHED);
        }

        @Override public BlockState getPlacementState(ItemPlacementContext context) {
            Direction side = context.getSide();
            boolean wall = side.getAxis().isHorizontal();
            return getDefaultState().with(Properties.ATTACHED, stand || wall)
                    .with(Properties.HORIZONTAL_FACING, wall ? side : context.getPlayerFacing().getOpposite());
        }

        @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
            return state.with(Properties.HORIZONTAL_FACING, rotation.rotate(state.get(Properties.HORIZONTAL_FACING)));
        }

        @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
            return rotate(state, mirror.getRotation(state.get(Properties.HORIZONTAL_FACING)));
        }

        @Override public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }

        @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos,
                                                    net.minecraft.block.ShapeContext context) {
            if (!state.get(Properties.ATTACHED)) return BASE;
            return switch (state.get(Properties.HORIZONTAL_FACING)) {
                case NORTH -> NORTH;
                case EAST -> EAST;
                case WEST -> WEST;
                default -> SOUTH;
            };
        }

        @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            return new DiscDeviceEntity(pos, state);
        }

        @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                            Hand hand, BlockHitResult hit) {
            ItemStack stack = player.getStackInHand(hand);
            int disc = Discman.discIndex(stack.getItem());
            if (disc < 0 && !stack.isEmpty()) return ActionResult.PASS;
            if (!(world.getBlockEntity(pos) instanceof DiscDeviceEntity device)) return ActionResult.PASS;
            if (!world.isClient && !player.isSpectator()) {
                if (disc >= 0) device.insert(player, stack, disc);
                else if (player.isSneaking()) device.eject(player);
                else device.next(player);
            }
            return ActionResult.success(world.isClient);
        }

        @Override public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
            if (!state.isOf(next.getBlock()) && !world.isClient && world.getBlockEntity(pos) instanceof DiscDeviceEntity device) {
                ItemScatterer.spawn(world, pos, device.contents());
                if (stand) world.updateComparators(pos, this);
            }
            super.onStateReplaced(state, world, pos, next, moved);
        }

        @Override public boolean emitsRedstonePower(BlockState state) { return stand; }
        @Override public boolean hasComparatorOutput(BlockState state) { return stand; }

        @Override public int getWeakRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
            return stand && world.getBlockEntity(pos) instanceof DiscDeviceEntity device ? device.power() : 0;
        }

        @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
            return getWeakRedstonePower(state, world, pos, Direction.UP);
        }
    }
}

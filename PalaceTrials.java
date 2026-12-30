package discman;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Material;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.World;

public final class PalaceTrials {
    static final int CENTER = 16, FLOOR = 7, CHAMBERS = 3;
    public static final IntProperty THEME = IntProperty.of("theme", 0, 6);
    public static final Block PANEL = new TrialPanel();
    public static final Block GATE = new TrialGate();
    public static BlockEntityType<PalacePanelEntity> ENTITY;

    private PalaceTrials() {}

    static void register() {
        Registry.register(Registry.BLOCK, id("palace_panel"), PANEL);
        Registry.register(Registry.BLOCK, id("palace_gate"), GATE);
        ENTITY = Registry.register(Registry.BLOCK_ENTITY_TYPE, id("palace_panel"),
                FabricBlockEntityTypeBuilder.create(PalacePanelEntity::new, PANEL).build());
        PalaceStructures.register();
    }

    static Identifier id(String path) { return new Identifier("discman", path); }
    static int roomZ(int room) { return 12 + room * 18; }
    static int gateZ(int room) { return room < 0 ? 10 : roomZ(room) + 15; }
    static int floorY() { return FLOOR + 1; }

    static BlockPos master(BlockPos origin, int room) {
        if (room < 0) return origin.add(13, floorY(), 7);
        if (room >= CHAMBERS) return origin.add(16, floorY(), 70);
        return origin.add(8, floorY(), roomZ(room) + 2);
    }

    private static final class TrialPanel extends BlockWithEntity {
        TrialPanel() {
            super(AbstractBlock.Settings.of(Material.METAL).strength(-1, 1200).nonOpaque().luminance(s -> 9)
                    .sounds(BlockSoundGroup.AMETHYST_BLOCK).dropsNothing());
            setDefaultState(getStateManager().getDefaultState().with(THEME, 0).with(Properties.LIT, false));
        }

        @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(THEME, Properties.LIT);
        }

        @Override public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }
        @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) { return new PalacePanelEntity(pos, state); }

        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
            return world.isClient ? null : checkType(type, ENTITY, PalacePanelEntity::tick);
        }

        @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity user,
                                            Hand hand, BlockHitResult hit) {
            if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
            if (!world.isClient && user instanceof net.minecraft.server.network.ServerPlayerEntity player
                    && player.isAlive() && !player.isSpectator() && world.getBlockEntity(pos) instanceof PalacePanelEntity panel)
                panel.use(player);
            return ActionResult.success(world.isClient);
        }
    }

    private static final class TrialGate extends Block {
        TrialGate() {
            super(AbstractBlock.Settings.of(Material.METAL).strength(-1, 1200).sounds(BlockSoundGroup.COPPER).dropsNothing());
            setDefaultState(getStateManager().getDefaultState().with(THEME, 0));
        }

        @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(THEME); }
    }
}

package discman;

import com.mojang.serialization.Codec;
import java.util.Optional;
import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.structure.SimpleStructurePiece;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructureGeneratorFactory;
import net.minecraft.structure.StructureManager;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.Heightmap;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.feature.FeatureConfig;
import net.minecraft.world.gen.feature.StructureFeature;

final class PalaceStructures {
    private static StructurePieceType pieceType;

    private record Config(String theme) implements FeatureConfig {
        static final Codec<Config> CODEC = Codec.STRING.fieldOf("theme").xmap(Config::new, Config::theme).codec();
    }

    private PalaceStructures() {}

    static void register() {
        pieceType = Registry.register(Registry.STRUCTURE_PIECE, new Identifier("discman", "palace_room"), Piece::new);
        Registry.register(Registry.STRUCTURE_FEATURE, new Identifier("discman", "palace"),
                new StructureFeature<>(Config.CODEC, PalaceStructures::findSite) {
                    @Override public GenerationStep.Feature getGenerationStep() {
                        return GenerationStep.Feature.SURFACE_STRUCTURES;
                    }
                });
    }

    private static Optional<net.minecraft.structure.StructurePiecesGenerator<Config>> findSite(
            StructureGeneratorFactory.Context<Config> context) {
        String theme = context.config().theme;
        Identifier name = new Identifier("discman", "palaces/" + theme);
        var template = context.structureManager().getStructure(name);
        if (template.isEmpty()) return Optional.empty();
        ChunkGenerator generator = context.chunkGenerator();
        ChunkPos chunk = context.chunkPos();
        int centerX = chunk.getStartX() + 8, startZ = chunk.getStartZ() - 3;
        boolean ocean = theme.equals("lapis"), nether = theme.equals("netherite");
        int sea = generator.getSeaLevel();
        Heightmap.Type heightmap = ocean ? Heightmap.Type.OCEAN_FLOOR_WG : Heightmap.Type.WORLD_SURFACE_WG;
        int front = generator.getHeightOnGround(centerX, startZ + 3, heightmap, context.world());
        int back = generator.getHeightOnGround(centerX, startZ + 66, heightmap, context.world());
        int right = generator.getHeightOnGround(centerX + 13, startZ + 37, heightmap, context.world());
        int left = generator.getHeightOnGround(centerX - 13, startZ + 37, heightmap, context.world());
        int low = Math.min(Math.min(front, back), Math.min(left, right));
        int high = Math.max(Math.max(front, back), Math.max(left, right));
        int y;
        if (nether) {
            var column = generator.getColumnSample(centerX, startZ + 4, context.world());
            int entry = sea + 5;
            while (entry < 75 && !(column.getState(entry).isAir() && column.getState(entry + 1).isAir())) entry += 2;
            if (entry >= 75) return Optional.empty();
            y = entry - PalaceTrials.FLOOR - 1;
        } else if (ocean) {
            if (high > sea - 11) return Optional.empty();
            y = Math.max(low - 2, sea - 30);
        } else {
            if (front < sea - 1 || high - low > 21) return Optional.empty();
            y = Math.max(front, high - 8) - PalaceTrials.FLOOR;
        }
        if (y < context.world().getBottomY() + 1 || y + template.get().getSize().getY() >= context.world().getTopY())
            return Optional.empty();
        int biomeY = y + PalaceTrials.FLOOR;
        if (!context.validBiome().test(context.biomeSource().getBiome(centerX >> 2, biomeY >> 2,
                (startZ + 6) >> 2, generator.getMultiNoiseSampler()))) return Optional.empty();
        BlockPos at = new BlockPos(centerX - PalaceTrials.CENTER, y, startZ);
        return Optional.of((collector, data) -> collector.addPiece(new Piece(data.structureManager(), name, at)));
    }

    private static final class Piece extends SimpleStructurePiece {
        Piece(StructureManager manager, Identifier id, BlockPos pos) {
            super(pieceType, 0, manager, id, id.toString(), new StructurePlacementData(), pos);
        }

        Piece(StructureContext context, NbtCompound nbt) {
            super(pieceType, nbt, context.structureManager(), id -> new StructurePlacementData());
        }

        @Override public void generate(StructureWorldAccess world, StructureAccessor accessor, ChunkGenerator generator,
                                       Random random, BlockBox box, ChunkPos chunk, BlockPos pivot) {
            super.generate(world, accessor, generator, random, box, chunk, pivot);
            // Stone feet support the template without flattening the hills or seabed around it.
            boolean lava = getId().getPath().endsWith("netherite");
            boolean ocean = getId().getPath().endsWith("lapis");
            var material = lava ? Blocks.POLISHED_BLACKSTONE_BRICKS : ocean ? Blocks.DARK_PRISMARINE : Blocks.STONE_BRICKS;
            for (int x : new int[]{5, 16, 27}) for (int z : new int[]{7, 17, 26, 35, 44, 53, 62, 69}) {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    BlockPos base = pos.add(x + dx, PalaceTrials.FLOOR - 3, z + dz);
                    if (!box.contains(base)) continue;
                    for (int step = 0; step < 15 && base.getY() - step > world.getBottomY(); step++) {
                        BlockPos foot = base.down(step);
                        var old = world.getBlockState(foot);
                        if (!old.isAir() && old.getFluidState().isEmpty()) {
                            if (step < 3 && (x + dx <= 5 || x + dx >= 27)) continue;
                            break;
                        }
                        world.setBlockState(foot, material.getDefaultState(), 2);
                    }
                }
            }
        }

        @Override protected void handleMetadata(String marker, BlockPos pos, ServerWorldAccess world, Random random, BlockBox box) {
        }
    }
}

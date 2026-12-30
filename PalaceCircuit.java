package discman;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class PalaceCircuit {
    public record Beam(List<BlockPos> points, boolean reachesReceiver) {}

    private PalaceCircuit() {}

    public static BlockPos source(BlockPos origin, int room) {
        return origin.add(9, PalaceTrials.floorY() + 1, PalaceTrials.roomZ(room) + 4);
    }

    public static BlockPos receiver(BlockPos origin, int room) {
        int z = PalaceTrials.roomZ(room) + (room == 0 ? 11 : 13);
        return origin.add(room == 2 ? 10 : 24, PalaceTrials.floorY() + 1, z);
    }

    public static List<BlockPos> mirrors(BlockPos origin, int room) {
        int z = PalaceTrials.roomZ(room), y = PalaceTrials.floorY() + 1;
        return switch (room) {
            case 0 -> List.of(origin.add(16, y, z + 4), origin.add(16, y, z + 11));
            case 1 -> List.of(origin.add(14, y, z + 4), origin.add(14, y, z + 8),
                    origin.add(20, y, z + 8), origin.add(20, y, z + 13));
            default -> List.of(origin.add(22, y, z + 4), origin.add(22, y, z + 13));
        };
    }

    public static Beam trace(BlockPos origin, int room, int turns) {
        BlockPos at = source(origin, room);
        var mirror = mirrors(origin, room);
        BlockPos end = receiver(origin, room);
        Direction dir = Direction.EAST;
        List<BlockPos> points = new ArrayList<>();
        points.add(at);
        for (int step = 0; step < 48; step++) {
            at = at.offset(dir);
            if (at.equals(end)) {
                points.add(at);
                return new Beam(points, true);
            }
            int index = mirror.indexOf(at);
            if (index >= 0) {
                points.add(at);
                boolean backslash = (turns & 1 << index) != 0;
                int dx = dir.getOffsetX(), dz = dir.getOffsetZ();
                dir = Direction.fromVector(backslash ? dz : -dz, 0, backslash ? dx : -dx);
            }
            int x = at.getX() - origin.getX(), z = at.getZ() - origin.getZ() - PalaceTrials.roomZ(room);
            if (x < 7 || x > 25 || z < 1 || z > 14) break;
        }
        points.add(at);
        return new Beam(points, false);
    }
}

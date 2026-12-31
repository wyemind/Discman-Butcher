package discman.client;

import discman.FxEntity;
import discman.RecordWorld;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;

public final class RecordClientFields {
    private static final List<FxEntity> fields = new ArrayList<>();
    private static ClientWorld world;

    private RecordClientFields() {}

    static void collect(ClientWorld newWorld) {
        world = newWorld;
        fields.clear();
        for (Entity entity : newWorld.getEntities())
            if (entity instanceof FxEntity field && field.kind() == FxEntity.RECORD_DIAMOND && !field.isRemoved())
                fields.add(field);
    }

    static void clear() {
        fields.clear();
        world = null;
    }

    public static boolean frozen(ClientWorld instance, Entity entity) {
        if (instance != world || fields.isEmpty() || !RecordWorld.canFreeze(entity)) return false;
        for (FxEntity field : fields) if (RecordWorld.insideSeal(field, entity)) return true;
        return false;
    }
}

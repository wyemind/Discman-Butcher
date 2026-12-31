package discman;

/** Trade milestones and animation clocks for the orbiting emeralds. */
public final class EmeraldHalo {
    public static final int ARRIVAL_SPACING = 7, ARRIVAL_LENGTH = 7, FALL_LENGTH = 40;
    private static final int LIFETIME = 1200;
    private static final int REVEAL_SHIFT = 4, FALL_SHIFT = 11;

    private int stones, revealedFor, fallingFor, expires;
    private boolean release;

    public void trade(int tick) {
        if (release) return;
        if (stones == 8) {
            release = true;
            return;
        }
        stones = switch (stones) {
            case 0 -> 3;
            case 3 -> 5;
            default -> 8;
        };
        expires = tick + LIFETIME;
    }

    public int tick(boolean active, int tick) {
        if (!active) {
            clear();
            return 0;
        }
        if (stones == 0) return 0;
        if (tick >= expires) release = true;

        int revealLength = (stones - 1) * ARRIVAL_SPACING + ARRIVAL_LENGTH;
        if (revealedFor < revealLength) revealedFor++;
        else if (release && ++fallingFor >= FALL_LENGTH) {
            clear();
            return 0;
        }
        return stones | revealedFor << REVEAL_SHIFT | fallingFor << FALL_SHIFT;
    }

    private void clear() {
        stones = revealedFor = fallingFor = expires = 0;
        release = false;
    }

    public static int stones(int signal) { return signal & 15; }
    public static int revealTime(int signal) { return (signal >>> REVEAL_SHIFT) & 127; }
    public static int fallTime(int signal) { return signal >>> FALL_SHIFT; }
}

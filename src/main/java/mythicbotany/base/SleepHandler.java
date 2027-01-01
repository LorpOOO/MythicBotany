package mythicbotany.base;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.violetmoon.botania.api.internal.WakeHandler;

import javax.annotation.Nullable;

/**
 * Lets a block entity stop ticking on the server until one of the events it waits for happens,
 * using the event system of our Botania build.
 */
public class SleepHandler implements WakeHandler.Sleeper {

    /**
     * Safety net for changes that don't cause any event.
     */
    public static final int MAX_SLEEP_TICKS = 200;

    private final BlockEntity blockEntity;
    @Nullable
    private WakeHandler.Conditions conditions;
    private long sleepUntil;

    public SleepHandler(BlockEntity blockEntity) {
        this.blockEntity = blockEntity;
    }

    /**
     * Returns true if the block entity must not do anything this tick.
     */
    public boolean isAsleep() {
        if (this.conditions == null) return false;
        Level level = this.blockEntity.getLevel();
        if (level != null && level.getGameTime() < this.sleepUntil) return true;
        this.wakeUp();
        return false;
    }

    public void sleep(WakeHandler.Conditions conditions, int maxTicks) {
        Level level = this.blockEntity.getLevel();
        WakeHandler handler = WakeHandler.get(level);
        if (level != null && handler != null && !this.blockEntity.isRemoved()) {
            this.conditions = conditions;
            this.sleepUntil = level.getGameTime() + Math.min(maxTicks, MAX_SLEEP_TICKS);
            handler.subscribe(this, conditions);
        }
    }

    @Override
    public void wakeUp() {
        if (this.conditions != null) {
            this.conditions = null;
            WakeHandler handler = WakeHandler.get(this.blockEntity.getLevel());
            if (handler != null) {
                handler.unsubscribe(this);
            }
        }
    }

    @Override
    public boolean isWokenBy(Entity entity) {
        return this.conditions != null && this.conditions.matches(entity);
    }
}

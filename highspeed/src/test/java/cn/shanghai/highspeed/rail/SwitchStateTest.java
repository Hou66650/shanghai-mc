package cn.shanghai.highspeed.rail;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SwitchStateTest {
    @Test
    void selectedExitSurvivesNbtRoundTrip() {
        SwitchState state = new SwitchState();
        BlockPos junction = new BlockPos(12, 70, -8);
        BlockPos exit = new BlockPos(13, 70, -8);
        state.select(junction, exit);

        SwitchState restored = SwitchState.fromNbt(state.writeNbt(new NbtCompound()));
        assertEquals(exit, restored.selected(junction).orElseThrow());
    }
}

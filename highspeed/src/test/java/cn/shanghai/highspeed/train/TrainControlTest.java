package cn.shanghai.highspeed.train;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainControlTest {
    @Test
    void trainStopsBeforeZeroDistance() {
        assertEquals(0, TrainControl.brakingSpeed(0));
        assertTrue(TrainControl.brakingSpeed(2) < TrainControl.brakingSpeed(10));
    }

    @Test
    void speedNeverExcludesServiceLimit() {
        assertEquals(TrainControl.MAX_AUTOMATIC_SPEED, TrainControl.brakingSpeed(Double.POSITIVE_INFINITY));
        assertEquals(TrainControl.MAX_AUTOMATIC_SPEED, TrainControl.brakingSpeed(500));
    }
}

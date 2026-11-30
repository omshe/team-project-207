package interface_adapter.camera;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import interface_adapter.game.GameState;
import interface_adapter.game.PlayerAnimation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Verifies the coordinates a renderer and its input handlers share for a displayed frame. */
class CameraViewportTest {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 640;
    private static final int PLAYER_SIZE = 48;
    private static final int START_X = 1512;
    private static final int START_Y = 1000;

    @Test
    void centresThePlayerBoxAtTheDungeonStart() {
        CameraViewport camera = viewportAt(START_X, START_Y);

        assertEquals(WIDTH, camera.getWidth());
        assertEquals(HEIGHT, camera.getHeight());
        assertEquals(1056, camera.getOriginX());
        assertEquals(704, camera.getOriginY());
        assertEquals(480, camera.toScreenX(1536));
        assertEquals(320, camera.toScreenY(1024));
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "4, 0", "0, -4", "-3, 3"})
    void followsOnlyTheDisplacementBetweenDisplayedPositions(int dx, int dy) {
        CameraViewport original = viewportAt(START_X, START_Y);
        double targetX = original.toWorldX(80);
        double targetY = original.toWorldY(50);

        CameraViewport next = viewportAt(START_X + dx, START_Y + dy);

        assertEquals(80 - dx, next.toScreenX(targetX));
        assertEquals(50 - dy, next.toScreenY(targetY));
        assertEquals(80, original.toScreenX(targetX));
        assertEquals(50, original.toScreenY(targetY));
    }

    @Test
    void showsWorldCoordinatesBeyondBothMapCorners() {
        CameraViewport topLeft = viewportAt(0, 0);
        assertEquals(-456, topLeft.toWorldX(0));
        assertEquals(-296, topLeft.toWorldY(0));

        CameraViewport bottomRight = viewportAt(3072 - PLAYER_SIZE, 2048 - PLAYER_SIZE);
        assertEquals(3527, bottomRight.toWorldX(WIDTH - 1));
        assertEquals(2343, bottomRight.toWorldY(HEIGHT - 1));
    }

    @Test
    void preservesFractionalAimInAnOddSizedViewport() {
        CameraViewport camera = new CameraViewport(playerAt(0, 0, PLAYER_SIZE), 101, 201);

        assertEquals(50.5, camera.toScreenX(24));
        assertEquals(100.5, camera.toScreenY(24));
        assertEquals(6.25, camera.toWorldX(32.75));
        assertEquals(-35.25, camera.toWorldY(41.25));
        assertEquals(32.75, camera.toScreenX(camera.toWorldX(32.75)));
        assertEquals(41.25, camera.toScreenY(camera.toWorldY(41.25)));
    }

    @ParameterizedTest
    @CsvSource({"0, 960, 640", "48, 0, 640", "48, 960, -1"})
    void rejectsInvalidDimensions(int size, int width, int height) {
        assertThrows(IllegalArgumentException.class,
                () -> new CameraViewport(playerAt(0, 0, size), width, height));
    }

    @Test
    void rejectsMissingPlayerSnapshot() {
        assertThrows(NullPointerException.class, () -> new CameraViewport(null, WIDTH, HEIGHT));
    }

    private CameraViewport viewportAt(int left, int top) {
        return new CameraViewport(playerAt(left, top, PLAYER_SIZE), WIDTH, HEIGHT);
    }

    private GameState playerAt(int left, int top, int size) {
        return new GameState(left, top, size, PlayerAnimation.IDLE, false, 0, 10, 10);
    }
}

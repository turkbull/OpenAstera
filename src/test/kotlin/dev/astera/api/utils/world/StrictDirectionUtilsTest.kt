package dev.astera.api.utils.world

import dev.astera.impl.modules.core.AntiCheatFunction.StrictDirection
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.phys.Vec3
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class StrictDirectionUtilsTest {
    private val block = BlockPos.ZERO

    @Test
    fun `horizontal faces require eyes beyond the clicked block boundary`() {
        for (mode in listOf(StrictDirection.NCP, StrictDirection.Grim)) {
            assertTrue(allowed(mode, Direction.EAST, Vec3(1.01, 2.0, 0.5)))
            assertFalse(allowed(mode, Direction.WEST, Vec3(1.01, 2.0, 0.5)))
            assertFalse(allowed(mode, Direction.EAST, Vec3(1.0, 2.0, 0.5)))
            assertFalse(allowed(mode, Direction.NORTH, Vec3(0.5, 2.0, 0.5)))
            assertTrue(allowed(mode, Direction.NORTH, Vec3(0.5, 2.0, -0.01)))
        }
    }

    @Test
    fun `grim checks possible pose heights instead of only current eye height`() {
        val eye = Vec3(0.5, 0.8, 0.5)
        assertTrue(allowed(StrictDirection.NCP, Direction.UP, eye, 0.4, 0.9))
        assertFalse(allowed(StrictDirection.Grim, Direction.UP, eye, 0.4, 0.9))
        assertTrue(allowed(StrictDirection.Grim, Direction.UP, eye, 0.4, 1.62))
        assertFalse(allowed(StrictDirection.NCP, Direction.DOWN, eye, -0.1, 1.2))
        assertTrue(allowed(StrictDirection.Grim, Direction.DOWN, eye, -0.1, 1.2))
    }

    @Test
    fun `off permits all faces even from inside the block`() {
        for (face in Direction.entries) {
            assertTrue(allowed(StrictDirection.Off, face, Vec3(0.5, 0.5, 0.5)))
        }
    }

    private fun allowed(mode: StrictDirection, face: Direction, eye: Vec3, low: Double = 0.4, high: Double = 1.62) =
        StrictDirectionUtils.isFaceAllowed(mode, face, block, eye, low, high)
}

package com.skalagrimmo.crucibleofruin

import com.skalagrimmo.crucibleofruin.game.GameEngine
import com.skalagrimmo.crucibleofruin.game.GameLevelFactory
import com.skalagrimmo.crucibleofruin.game.PlatformCollision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Stage 11b (#77): the key/lock seam. The reliquary portcullis blocks the
 * Undercroft Halls until its key is held; touching the door with the key
 * opens it and consumes the key; a fresh layout re-seals the door and
 * scatters the keys again; the sanctum lock stops a keyless approach dead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Stage11bGatingTest {

    private fun lockedDoor(engine: GameEngine) =
        engine.platforms.first { it.keyId == "reliquary_key" }

    @Test
    fun theLockedPortcullisBlocksTheHallsWithoutTheKey() {
        val engine = GameEngine()
        engine.initLevel(GameLevelFactory.create())
        engine.enemies.forEach { it.dead = true }

        assertEquals(PlatformCollision.SOLID, lockedDoor(engine).collision)
        assertTrue(
            "The locked door must rasterize as solid cells",
            engine.levelGrid.rectTouchesCollision(
                lockedDoor(engine).x, lockedDoor(engine).y, lockedDoor(engine).w, lockedDoor(engine).h
            )
        )

        // Stand on the descent floor left of the door and walk right.
        engine.player.x = 3420f
        engine.player.y = 1000f - 44f
        engine.inputRight = true
        repeat(150) { engine.update(1f / 60f) }

        assertTrue(
            "The sealed portcullis must stop the player at its bars",
            engine.player.x < 3480f
        )
        assertEquals("Walking into the bars must not open them", PlatformCollision.SOLID, lockedDoor(engine).collision)
    }

    @Test
    fun pickingUpTheKeyJoinsItToTheRing() {
        val engine = GameEngine()
        engine.initLevel(GameLevelFactory.create())
        engine.enemies.forEach { it.dead = true }

        val key = engine.levelKeys.first { it.keyId == "reliquary_key" }
        // Drop the player onto the key's cell on the descent floor.
        engine.player.x = key.x - 4f
        engine.player.y = 1000f - engine.player.h
        engine.update(1f / 60f)

        assertTrue("Touching the key must collect it", key.collected)
        assertTrue("The collected key must join the ring", engine.heldKeys.contains("reliquary_key"))
    }

    @Test
    fun theKeyOpensTheDoorAndIsConsumed() {
        val engine = GameEngine()
        engine.initLevel(GameLevelFactory.create())
        engine.enemies.forEach { it.dead = true }

        engine.heldKeys.add("reliquary_key")
        engine.player.x = 3420f
        engine.player.y = 1000f - 44f
        engine.inputRight = true
        var frames = 0
        while (engine.player.x < 3540f && frames < 300) {
            engine.update(1f / 60f)
            frames++
        }

        assertTrue("The key-holder must pass the portcullis", engine.player.x >= 3540f)
        assertEquals(PlatformCollision.OPEN, lockedDoor(engine).collision)
        assertFalse(
            "Opening the door must consume its key",
            engine.heldKeys.contains("reliquary_key")
        )
        assertFalse(
            "The opened door must no longer collide",
            engine.levelGrid.rectTouchesCollision(
                lockedDoor(engine).x, lockedDoor(engine).y, lockedDoor(engine).w, lockedDoor(engine).h
            )
        )
    }

    @Test
    fun aFreshLayoutResealsTheDoorAndScattersTheKeys() {
        val engine = GameEngine()
        engine.initLevel(GameLevelFactory.create())
        engine.enemies.forEach { it.dead = true }
        engine.heldKeys.add("reliquary_key")
        engine.player.x = 3300f
        engine.player.y = 1000f - 44f
        engine.update(1f / 60f)
        assertTrue(engine.levelKeys.first { it.keyId == "reliquary_key" }.collected)

        engine.initLevel(GameLevelFactory.create())

        assertEquals("A fresh layout re-seals the lock", PlatformCollision.SOLID, lockedDoor(engine).collision)
        assertTrue("A fresh layout scatters the keys", engine.levelKeys.all { !it.collected })
        assertTrue("A fresh layout empties the ring", engine.heldKeys.isEmpty())
    }

    @Test
    fun theSanctumLockStopsAKeylessApproach() {
        val engine = GameEngine()
        engine.initLevel(GameLevelFactory.create())
        engine.enemies.forEach { it.dead = true }

        engine.player.x = 5100f
        engine.player.y = 430f - 44f
        engine.inputRight = true
        repeat(240) { engine.update(1f / 60f) }

        assertTrue(
            "The sanctum lock must stop the keyless player at its bars",
            engine.player.x < 5235f
        )
        assertFalse("The arena must stay sealed without the key", engine.boss.active)
    }
}

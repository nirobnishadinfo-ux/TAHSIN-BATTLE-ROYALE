package com.example

import com.example.data.GameSettings
import com.example.data.MatchPhase
import com.example.engine.GameSimulation
import com.example.engine.IslandWorld
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun islandWorld_hasBuildingsTreesVehiclesAndLoot() {
        assertTrue(IslandWorld.buildings.size >= 15)
        assertTrue(IslandWorld.trees.size >= 60)
        assertTrue(IslandWorld.vehicleSpawns.size >= 4)
        assertTrue(IslandWorld.lootSpawnPoints.size >= 25)
        assertTrue(IslandWorld.terrainHeight(0f, 0f) > IslandWorld.WATER_LEVEL)
        assertTrue(IslandWorld.terrainHeight(220f, 220f) < IslandWorld.WATER_LEVEL)
    }

    @Test
    fun simulation_spawnsPlayerNamedTahsinAndMoves() {
        val sim = GameSimulation()
        sim.resetMatch(GameSettings(botCount = 7))
        assertEquals("TAHSIN", sim.player.name)
        assertEquals(8, sim.combatants.size)
        val startZ = sim.player.z
        sim.moveInputY = 1f
        repeat(20) { sim.step(0.03f) }
        assertTrue("Player should move forward on joystick input", sim.player.z < startZ)
    }

    @Test
    fun simulation_triggersVictoryWhenAllBotsEliminated() {
        var wonResult = false
        val sim = GameSimulation(onMatchEnded = { won, _, _ -> wonResult = won })
        sim.resetMatch(GameSettings(botCount = 5))
        sim.combatants.filter { !it.isPlayer }.forEach { it.alive = false }
        sim.step(0.016f)
        assertEquals(MatchPhase.VICTORY, sim.phase)
        assertTrue(wonResult)
    }

    @Test
    fun simulation_safeZoneShrinksAfterWaitTimer() {
        val sim = GameSimulation()
        sim.resetMatch(GameSettings(botCount = 5))
        val initialRadius = sim.zoneRadius
        // Advance past initial 20s wait timer and partway into shrink phase
        repeat(600) {
            sim.player.health = 100f
            sim.combatants.forEach { if (!it.isPlayer && it.alive) it.health = 100f }
            sim.step(0.05f)
        }
        assertTrue("Safe zone should shrink over time", sim.zoneRadius < initialRadius)
    }
}

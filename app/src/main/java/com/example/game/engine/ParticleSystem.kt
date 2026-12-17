package com.example.game.engine

import kotlin.random.Random

class Particle {
    var active = false
    var x = 0f; var y = 0f; var z = 0f
    var vx = 0f; var vy = 0f; var vz = 0f
    var life = 0f
    var maxLife = 1f
    var size = 0.12f
    var gravity = 0f
    var colorArgb = 0xFFFFFFFF.toInt()
    var rotY = 0f
    var rotSpeed = 0f
}

class ParticleSystem(private val maxCapacity: Int = 250) {
    val particles = Array(maxCapacity) { Particle() }
    private var activeBudget = maxCapacity
    private val rng = Random.Default

    fun setBudget(budget: Int) {
        activeBudget = budget.coerceIn(20, maxCapacity)
    }

    fun clear() {
        for (p in particles) p.active = false
    }

    fun spawn(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        size: Float, maxLife: Float,
        gravity: Float, colorArgb: Int,
        rotSpeed: Float = 2f
    ) {
        for (i in 0 until activeBudget) {
            val p = particles[i]
            if (!p.active) {
                p.active = true
                p.x = x; p.y = y; p.z = z
                p.vx = vx; p.vy = vy; p.vz = vz
                p.size = size
                p.life = maxLife
                p.maxLife = maxLife
                p.gravity = gravity
                p.colorArgb = colorArgb
                p.rotY = rng.nextFloat() * 6.28f
                p.rotSpeed = rotSpeed
                return
            }
        }
    }

    fun spawnCoinBurst(x: Float, y: Float, z: Float) {
        for (i in 0 until 8) {
            val angle = rng.nextFloat() * 6.283f
            val speed = 1.6f + rng.nextFloat() * 2.4f
            spawn(
                x, y, z,
                kotlin.math.cos(angle) * speed,
                1.8f + rng.nextFloat() * 2.5f,
                kotlin.math.sin(angle) * speed,
                0.11f, 0.42f, -9f,
                if (i % 2 == 0) 0xFFFFE585.toInt() else 0xFFF4B942.toInt(),
                6f
            )
        }
    }

    fun spawnDustPuff(x: Float, y: Float, z: Float, count: Int = 6) {
        for (i in 0 until count) {
            spawn(
                x + (rng.nextFloat() - 0.5f) * 0.6f,
                y + 0.08f,
                z + (rng.nextFloat() - 0.5f) * 0.6f,
                (rng.nextFloat() - 0.5f) * 2.2f,
                0.8f + rng.nextFloat() * 1.4f,
                (rng.nextFloat() - 0.5f) * 2.2f,
                0.15f + rng.nextFloat() * 0.1f,
                0.38f,
                -2.0f,
                0xFFD8C6A8.toInt(),
                3f
            )
        }
    }

    fun spawnSplash(x: Float, y: Float, z: Float) {
        for (i in 0 until 6) {
            spawn(
                x + (rng.nextFloat() - 0.5f) * 0.5f,
                y + 0.06f,
                z + (rng.nextFloat() - 0.5f) * 0.5f,
                (rng.nextFloat() - 0.5f) * 2.5f,
                1.8f + rng.nextFloat() * 2.0f,
                (rng.nextFloat() - 0.5f) * 2.5f,
                0.10f,
                0.42f,
                -11f,
                0xFF7BE0FF.toInt(),
                4f
            )
        }
    }

    fun spawnPowerUpBurst(x: Float, y: Float, z: Float, colorArgb: Int) {
        for (i in 0 until 14) {
            val a = (i / 14f) * 6.283f
            spawn(
                x, y + 0.8f, z,
                kotlin.math.cos(a) * 3.4f,
                1.4f + rng.nextFloat() * 2.6f,
                kotlin.math.sin(a) * 3.4f,
                0.15f,
                0.55f,
                -4.5f,
                colorArgb,
                7f
            )
        }
    }

    fun spawnShieldShatter(x: Float, y: Float, z: Float) {
        for (i in 0 until 16) {
            val a = rng.nextFloat() * 6.283f
            val sp = 2.5f + rng.nextFloat() * 3.5f
            spawn(
                x, y + 0.9f, z,
                kotlin.math.cos(a) * sp,
                1.0f + rng.nextFloat() * 3.5f,
                kotlin.math.sin(a) * sp,
                0.18f,
                0.6f,
                -9f,
                0xFF2FD388.toInt(),
                9f
            )
        }
    }

    fun spawnAmbientLeafOrMote(playerX: Float, playerY: Float, playerZ: Float, inCave: Boolean) {
        val color = if (inCave) 0xFF4CE8FF.toInt() else if (rng.nextBoolean()) 0xFF55A848.toInt() else 0xFFFFD875.toInt()
        spawn(
            playerX + (rng.nextFloat() - 0.5f) * 14f,
            playerY + 3.0f + rng.nextFloat() * 3.5f,
            playerZ + (rng.nextFloat() - 0.5f) * 14f,
            (rng.nextFloat() - 0.5f) * 1.1f,
            -0.7f - rng.nextFloat() * 0.6f,
            (rng.nextFloat() - 0.5f) * 1.1f,
            if (inCave) 0.08f else 0.14f,
            2.4f,
            0f,
            color,
            2.5f
        )
    }

    fun update(dt: Float) {
        for (i in 0 until activeBudget) {
            val p = particles[i]
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            val prevVy = p.vy
            p.vy += p.gravity * dt
            p.x += p.vx * dt
            p.y += 0.5f * (prevVy + p.vy) * dt
            p.z += p.vz * dt
            if (p.gravity < 0f && p.y < 0.03f) {
                p.y = 0.03f
                p.vy = -p.vy * 0.32f
                p.vx *= 0.72f
                p.vz *= 0.72f
            }
            p.rotY += p.rotSpeed * dt
        }
    }
}

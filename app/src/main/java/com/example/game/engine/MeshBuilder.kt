package com.example.game.engine

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex layout:
 * pos(3) + normal(3) + color(4) = 10 floats = 40 bytes per vertex.
 */
class Mesh(
    private val vertices: FloatArray,
    private val indices: ShortArray
) {
    private var vboId = 0
    private var iboId = 0
    private var vaoId = 0
    val indexCount = indices.size

    fun upload() {
        if (vaoId != 0) return

        val vaos = IntArray(1)
        val buffers = IntArray(2)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(2, buffers, 0)
        vaoId = vaos[0]
        vboId = buffers[0]
        iboId = buffers[1]

        val vb: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(vertices)
        vb.position(0)

        val ib: ShortBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .put(indices)
        ib.position(0)

        GLES30.glBindVertexArray(vaoId)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, vb, GLES30.GL_STATIC_DRAW)

        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, ib, GLES30.GL_STATIC_DRAW)

        val stride = 10 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 4, GLES30.GL_FLOAT, false, stride, 6 * 4)

        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        if (vaoId == 0) return
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
    }

    fun release() {
        if (vaoId != 0) {
            GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
            GLES30.glDeleteBuffers(2, intArrayOf(vboId, iboId), 0)
            vaoId = 0
            vboId = 0
            iboId = 0
        }
    }
}

data class ProfileRing(
    val y: Float,
    val rx: Float,
    val rz: Float,
    val cx: Float = 0f,
    val cz: Float = 0f,
    val color: Int
)

class MeshBuilder {
    private val verts = ArrayList<Float>(1024)
    private val inds = ArrayList<Short>(1024)

    fun addVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        argb: Int
    ): Short {
        val idx = (verts.size / 10).toShort()
        val a = ((argb ushr 24) and 0xFF) / 255f
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        verts.add(x); verts.add(y); verts.add(z)
        verts.add(nx); verts.add(ny); verts.add(nz)
        verts.add(r); verts.add(g); verts.add(b); verts.add(a)
        return idx
    }

    fun addQuad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        argb: Int
    ) {
        val i0 = addVertex(x0, y0, z0, nx, ny, nz, argb)
        val i1 = addVertex(x1, y1, z1, nx, ny, nz, argb)
        val i2 = addVertex(x2, y2, z2, nx, ny, nz, argb)
        val i3 = addVertex(x3, y3, z3, nx, ny, nz, argb)
        inds.add(i0); inds.add(i1); inds.add(i2)
        inds.add(i0); inds.add(i2); inds.add(i3)
    }

    fun addQuadLit(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        c0: Int, c1: Int, c2: Int, c3: Int
    ) {
        val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
        val vx = x3 - x0; val vy = y3 - y0; val vz = z3 - z0
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        val i0 = addVertex(x0, y0, z0, nx, ny, nz, c0)
        val i1 = addVertex(x1, y1, z1, nx, ny, nz, c1)
        val i2 = addVertex(x2, y2, z2, nx, ny, nz, c2)
        val i3 = addVertex(x3, y3, z3, nx, ny, nz, c3)
        inds.add(i0); inds.add(i1); inds.add(i2)
        inds.add(i0); inds.add(i2); inds.add(i3)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        wx: Float, hy: Float, dz: Float,
        colorTop: Int,
        colorSide: Int = shadeColor(colorTop, 0.84f),
        colorBottom: Int = shadeColor(colorTop, 0.65f)
    ) {
        val x0 = cx - wx * 0.5f; val x1 = cx + wx * 0.5f
        val y0 = cy - hy * 0.5f; val y1 = cy + hy * 0.5f
        val z0 = cz - dz * 0.5f; val z1 = cz + dz * 0.5f

        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, colorTop)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, colorBottom)
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, colorSide)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, colorSide)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, shadeColor(colorSide, 0.9f))
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, shadeColor(colorSide, 0.9f))
    }

    fun addCylinderY(
        cx: Float, cy: Float, cz: Float,
        radiusBottom: Float, radiusTop: Float, height: Float,
        segments: Int, color: Int,
        capTop: Boolean = true, capBottom: Boolean = false
    ) {
        val y0 = cy - height * 0.5f
        val y1 = cy + height * 0.5f
        val sideColor = shadeColor(color, 0.94f)
        val topColor = color

        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * Math3D.PI * 2f
            val a1 = ((i + 1).toFloat() / segments) * Math3D.PI * 2f
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val nMidA = (a0 + a1) * 0.5f
            val nx = cos(nMidA); val nz = sin(nMidA)

            addQuad(
                cx + c0 * radiusBottom, y0, cz + s0 * radiusBottom,
                cx + c1 * radiusBottom, y0, cz + s1 * radiusBottom,
                cx + c1 * radiusTop, y1, cz + s1 * radiusTop,
                cx + c0 * radiusTop, y1, cz + s0 * radiusTop,
                nx, 0.12f, nz,
                if (i % 2 == 0) sideColor else shadeColor(sideColor, 0.94f)
            )
        }
        if (capTop && radiusTop > 0.001f) {
            val center = addVertex(cx, y1, cz, 0f, 1f, 0f, topColor)
            for (i in 0 until segments) {
                val a0 = (i.toFloat() / segments) * Math3D.PI * 2f
                val a1 = ((i + 1).toFloat() / segments) * Math3D.PI * 2f
                val v0 = addVertex(cx + cos(a0) * radiusTop, y1, cz + sin(a0) * radiusTop, 0f, 1f, 0f, topColor)
                val v1 = addVertex(cx + cos(a1) * radiusTop, y1, cz + sin(a1) * radiusTop, 0f, 1f, 0f, topColor)
                inds.add(center); inds.add(v1); inds.add(v0)
            }
        }
        if (capBottom && radiusBottom > 0.001f) {
            val botColor = shadeColor(color, 0.68f)
            val center = addVertex(cx, y0, cz, 0f, -1f, 0f, botColor)
            for (i in 0 until segments) {
                val a0 = (i.toFloat() / segments) * Math3D.PI * 2f
                val a1 = ((i + 1).toFloat() / segments) * Math3D.PI * 2f
                val v0 = addVertex(cx + cos(a0) * radiusBottom, y0, cz + sin(a0) * radiusBottom, 0f, -1f, 0f, botColor)
                val v1 = addVertex(cx + cos(a1) * radiusBottom, y0, cz + sin(a1) * radiusBottom, 0f, -1f, 0f, botColor)
                inds.add(center); inds.add(v0); inds.add(v1)
            }
        }
    }

    fun addCylinderZ(
        cx: Float, cy: Float, cz: Float,
        radius: Float, depth: Float, segments: Int, color: Int
    ) {
        val z0 = cz - depth * 0.5f
        val z1 = cz + depth * 0.5f
        val rimColor = shadeColor(color, 0.85f)
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * Math3D.PI * 2f
            val a1 = ((i + 1).toFloat() / segments) * Math3D.PI * 2f
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val nMid = (a0 + a1) * 0.5f
            addQuad(
                cx + c0 * radius, cy + s0 * radius, z0,
                cx + c1 * radius, cy + s1 * radius, z0,
                cx + c1 * radius, cy + s1 * radius, z1,
                cx + c0 * radius, cy + s0 * radius, z1,
                cos(nMid), sin(nMid), 0f,
                if (i % 2 == 0) rimColor else shadeColor(rimColor, 0.92f)
            )
        }
        val fCenter = addVertex(cx, cy, z1, 0f, 0f, 1f, color)
        val bCenter = addVertex(cx, cy, z0, 0f, 0f, -1f, shadeColor(color, 0.88f))
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * Math3D.PI * 2f
            val a1 = ((i + 1).toFloat() / segments) * Math3D.PI * 2f
            val fv0 = addVertex(cx + cos(a0) * radius, cy + sin(a0) * radius, z1, 0f, 0f, 1f, color)
            val fv1 = addVertex(cx + cos(a1) * radius, cy + sin(a1) * radius, z1, 0f, 0f, 1f, color)
            inds.add(fCenter); inds.add(fv0); inds.add(fv1)

            val bv0 = addVertex(cx + cos(a0) * radius, cy + sin(a0) * radius, z0, 0f, 0f, -1f, shadeColor(color, 0.88f))
            val bv1 = addVertex(cx + cos(a1) * radius, cy + sin(a1) * radius, z0, 0f, 0f, -1f, shadeColor(color, 0.88f))
            inds.add(bCenter); inds.add(bv1); inds.add(bv0)
        }
    }

    fun addSphere(
        cx: Float, cy: Float, cz: Float,
        radius: Float, rings: Int, sectors: Int, color: Int
    ) {
        addEllipsoid(cx, cy, cz, radius, radius, radius, rings, sectors, color)
    }

    /**
     * Smooth organic ellipsoid with optional deterministic surface displacement for rocks, foliage, and anatomy.
     */
    fun addEllipsoid(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        rings: Int, sectors: Int,
        color: Int,
        noiseAmp: Float = 0f,
        seed: Float = 0f,
        shadeGradient: Boolean = true
    ) {
        val startIdx = verts.size / 10
        for (r in 0..rings) {
            val phi = (r.toFloat() / rings) * Math3D.PI
            val nyBase = cos(phi)
            val sinPhi = sin(phi)
            val vertTone = if (shadeGradient) (0.86f + 0.16f * (nyBase * 0.5f + 0.5f)) else 1.0f
            for (s in 0..sectors) {
                val theta = (s.toFloat() / sectors) * Math3D.PI * 2f
                val nxBase = cos(theta) * sinPhi
                val nzBase = sin(theta) * sinPhi

                val nVal = if (noiseAmp > 0f && r in 1 until rings) {
                    val sWrap = s % sectors
                    1f + noiseAmp * (
                        sin(seed + r * 2.9f + sWrap * 1.7f) * 0.6f +
                        cos(seed * 1.3f + r * 5.1f - sWrap * 2.3f) * 0.4f
                    )
                } else 1f

                val vx = cx + nxBase * rx * nVal
                val vy = cy + nyBase * ry * nVal
                val vz = cz + nzBase * rz * nVal

                var nx = nxBase / rx.coerceAtLeast(0.01f)
                var ny = nyBase / ry.coerceAtLeast(0.01f)
                var nz = nzBase / rz.coerceAtLeast(0.01f)
                val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
                nx /= nLen; ny /= nLen; nz /= nLen

                val col = if (noiseAmp > 0f) {
                    shadeColor(color, vertTone * (0.90f + 0.16f * (nVal - 1f + noiseAmp) / (2f * noiseAmp + 0.01f)))
                } else {
                    shadeColor(color, vertTone)
                }
                addVertex(vx, vy, vz, nx, ny, nz, col)
            }
        }
        val stride = sectors + 1
        for (r in 0 until rings) {
            for (s in 0 until sectors) {
                val i0 = (startIdx + r * stride + s).toShort()
                val i1 = (startIdx + r * stride + s + 1).toShort()
                val i2 = (startIdx + (r + 1) * stride + s).toShort()
                val i3 = (startIdx + (r + 1) * stride + s + 1).toShort()
                inds.add(i0); inds.add(i2); inds.add(i1)
                inds.add(i1); inds.add(i2); inds.add(i3)
            }
        }
    }

    /**
     * Tapered elliptical capsule along a 3D segment (ideal for human limbs, branches, and trunks).
     */
    fun addCapsuleLimb(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        r0x: Float, r0z: Float,
        r1x: Float, r1z: Float,
        sectors: Int,
        colorTop: Int,
        colorBot: Int = shadeColor(colorTop, 0.90f),
        capStart: Boolean = true,
        capEnd: Boolean = true
    ) {
        val dx = x1 - x0
        val dy = y1 - y0
        val dz = z1 - z0
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-5f)
        val ax = dx / len; val ay = dy / len; val az = dz / len

        // Construct orthonormal basis (right, fwd, axis)
        var rx = 1f; var ry = 0f; var rz = 0f
        if (abs(ax) > 0.9f) { rx = 0f; ry = 0f; rz = 1f }
        // tangent1 = normalize(cross(axis, ref))
        var t1x = ay * rz - az * ry
        var t1y = az * rx - ax * rz
        var t1z = ax * ry - ay * rx
        val t1Len = sqrt(t1x * t1x + t1y * t1y + t1z * t1z).coerceAtLeast(1e-5f)
        t1x /= t1Len; t1y /= t1Len; t1z /= t1Len
        // tangent2 = cross(axis, tangent1)
        val t2x = ay * t1z - az * t1y
        val t2y = az * t1x - ax * t1z
        val t2z = ax * t1y - ay * t1x

        val baseIdx = verts.size / 10
        val rings = 4
        for (ring in 0..rings) {
            val t = ring.toFloat() / rings
            val px = x0 + dx * t
            val py = y0 + dy * t
            val pz = z0 + dz * t
            // Subtle organic muscle bulge mid-limb
            val bulge = 1f + sin(t * Math3D.PI) * 0.08f
            val rxCur = Math3D.lerp(r0x, r1x, t) * bulge
            val rzCur = Math3D.lerp(r0z, r1z, t) * bulge
            val col = lerpColor(colorTop, colorBot, t)

            for (s in 0..sectors) {
                val a = (s.toFloat() / sectors) * Math3D.PI * 2f
                val ca = cos(a); val sa = sin(a)
                val ox = t1x * (ca * rxCur) + t2x * (sa * rzCur)
                val oy = t1y * (ca * rxCur) + t2y * (sa * rzCur)
                val oz = t1z * (ca * rxCur) + t2z * (sa * rzCur)

                var nx = t1x * (ca / rxCur.coerceAtLeast(0.01f)) + t2x * (sa / rzCur.coerceAtLeast(0.01f))
                var ny = t1y * (ca / rxCur.coerceAtLeast(0.01f)) + t2y * (sa / rzCur.coerceAtLeast(0.01f))
                var nz = t1z * (ca / rxCur.coerceAtLeast(0.01f)) + t2z * (sa / rzCur.coerceAtLeast(0.01f))
                val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
                nx /= nLen; ny /= nLen; nz /= nLen
                addVertex(px + ox, py + oy, pz + oz, nx, ny, nz, col)
            }
        }
        val stride = sectors + 1
        for (ring in 0 until rings) {
            for (s in 0 until sectors) {
                val i0 = (baseIdx + ring * stride + s).toShort()
                val i1 = (baseIdx + ring * stride + s + 1).toShort()
                val i2 = (baseIdx + (ring + 1) * stride + s).toShort()
                val i3 = (baseIdx + (ring + 1) * stride + s + 1).toShort()
                inds.add(i0); inds.add(i1); inds.add(i2)
                inds.add(i1); inds.add(i3); inds.add(i2)
            }
        }

        if (capStart) {
            addEllipsoid(x0, y0, z0, r0x, r0x * 0.85f, r0z, 4, sectors, colorTop, shadeGradient = false)
        }
        if (capEnd) {
            addEllipsoid(x1, y1, z1, r1x, r1x * 0.85f, r1z, 4, sectors, colorBot, shadeGradient = false)
        }
    }

    /**
     * Multi-ring vertical lofted surface for sculpted human torso, fluted columns, trees, and statues.
     */
    fun addLoftedProfile(
        rings: List<ProfileRing>,
        sectors: Int,
        fluteAmp: Float = 0f,
        fluteFreq: Int = 8,
        capBottom: Boolean = true,
        capTop: Boolean = true
    ) {
        if (rings.size < 2) return
        val baseIdx = verts.size / 10
        for (rIdx in rings.indices) {
            val ring = rings[rIdx]
            for (s in 0..sectors) {
                val a = (s.toFloat() / sectors) * Math3D.PI * 2f
                val flute = if (fluteAmp > 0f) 1f + fluteAmp * cos(a * fluteFreq) else 1f
                val ca = cos(a) * flute; val sa = sin(a) * flute
                val vx = ring.cx + ca * ring.rx
                val vz = ring.cz + sa * ring.rz
                var nx = ca / ring.rx.coerceAtLeast(0.01f)
                var nz = sa / ring.rz.coerceAtLeast(0.01f)
                var ny = 0f
                if (rIdx > 0 && rIdx < rings.lastIndex) {
                    val prevR = rings[rIdx - 1]
                    val nextR = rings[rIdx + 1]
                    val dr = ((nextR.rx + nextR.rz) - (prevR.rx + prevR.rz)) * 0.5f
                    val dy = (nextR.y - prevR.y).coerceAtLeast(0.01f)
                    ny = -dr / dy
                }
                val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
                nx /= nLen; ny /= nLen; nz /= nLen
                addVertex(vx, ring.y, vz, nx, ny, nz, ring.color)
            }
        }
        val stride = sectors + 1
        for (r in 0 until rings.size - 1) {
            for (s in 0 until sectors) {
                val i0 = (baseIdx + r * stride + s).toShort()
                val i1 = (baseIdx + r * stride + s + 1).toShort()
                val i2 = (baseIdx + (r + 1) * stride + s).toShort()
                val i3 = (baseIdx + (r + 1) * stride + s + 1).toShort()
                inds.add(i0); inds.add(i2); inds.add(i1)
                inds.add(i1); inds.add(i2); inds.add(i3)
            }
        }
        if (capTop) {
            val top = rings.last()
            val cIdx = addVertex(top.cx, top.y, top.cz, 0f, 1f, 0f, top.color)
            for (s in 0 until sectors) {
                val a0 = (s.toFloat() / sectors) * Math3D.PI * 2f
                val a1 = ((s + 1).toFloat() / sectors) * Math3D.PI * 2f
                val v0 = addVertex(top.cx + cos(a0) * top.rx, top.y, top.cz + sin(a0) * top.rz, 0f, 1f, 0f, top.color)
                val v1 = addVertex(top.cx + cos(a1) * top.rx, top.y, top.cz + sin(a1) * top.rz, 0f, 1f, 0f, top.color)
                inds.add(cIdx); inds.add(v1); inds.add(v0)
            }
        }
        if (capBottom) {
            val bot = rings.first()
            val cIdx = addVertex(bot.cx, bot.y, bot.cz, 0f, -1f, 0f, shadeColor(bot.color, 0.72f))
            for (s in 0 until sectors) {
                val a0 = (s.toFloat() / sectors) * Math3D.PI * 2f
                val a1 = ((s + 1).toFloat() / sectors) * Math3D.PI * 2f
                val v0 = addVertex(bot.cx + cos(a0) * bot.rx, bot.y, bot.cz + sin(a0) * bot.rz, 0f, -1f, 0f, shadeColor(bot.color, 0.72f))
                val v1 = addVertex(bot.cx + cos(a1) * bot.rx, bot.y, bot.cz + sin(a1) * bot.rz, 0f, -1f, 0f, shadeColor(bot.color, 0.72f))
                inds.add(cIdx); inds.add(v0); inds.add(v1)
            }
        }
    }

    /**
     * Sculpted uneven terrain shoulder grid along Z so ground flanks look natural instead of flat slabs.
     */
    fun addTerrainBank(
        xInner: Float,
        xOuter: Float,
        yInner: Float,
        yOuterBase: Float,
        len: Float,
        stepsX: Int,
        stepsZ: Int,
        colorInner: Int,
        colorOuter: Int,
        undulationAmp: Float,
        seed: Float
    ) {
        val baseIdx = verts.size / 10
        for (iz in 0..stepsZ) {
            val tz = iz.toFloat() / stepsZ
            val z = -len * 0.5f + tz * len
            for (ix in 0..stepsX) {
                val tx = ix.toFloat() / stepsX
                val x = Math3D.lerp(xInner, xOuter, tx)
                val wave = sin(tz * Math3D.PI * 2f + seed + tx * 2.1f) * undulationAmp * tx
                val hill = cos(tx * Math3D.PI * 0.85f + seed * 0.7f) * undulationAmp * 0.55f * tx
                val y = Math3D.lerp(yInner, yOuterBase, tx) + wave + hill
                val col = lerpColor(colorInner, colorOuter, tx)
                // Approximate normal tilted slightly toward path
                val slopeSign = if (xOuter > xInner) -0.22f else 0.22f
                addVertex(x, y, z, slopeSign * tx, 0.96f, 0f, col)
            }
        }
        val stride = stepsX + 1
        for (iz in 0 until stepsZ) {
            for (ix in 0 until stepsX) {
                val i0 = (baseIdx + iz * stride + ix).toShort()
                val i1 = (baseIdx + iz * stride + ix + 1).toShort()
                val i2 = (baseIdx + (iz + 1) * stride + ix).toShort()
                val i3 = (baseIdx + (iz + 1) * stride + ix + 1).toShort()
                if (xOuter > xInner) {
                    inds.add(i0); inds.add(i2); inds.add(i1)
                    inds.add(i1); inds.add(i2); inds.add(i3)
                } else {
                    inds.add(i0); inds.add(i1); inds.add(i2)
                    inds.add(i1); inds.add(i3); inds.add(i2)
                }
            }
        }
    }

    fun build(): Mesh = Mesh(verts.toFloatArray(), inds.toShortArray())

    companion object {
        fun shadeColor(argb: Int, factor: Float): Int {
            val a = (argb ushr 24) and 0xFF
            val r = (((argb ushr 16) and 0xFF) * factor).toInt().coerceIn(0, 255)
            val g = (((argb ushr 8) and 0xFF) * factor).toInt().coerceIn(0, 255)
            val b = ((argb and 0xFF) * factor).toInt().coerceIn(0, 255)
            return (a shl 24) or (r shl 16) or (g shl 8) or b
        }

        fun lerpColor(c0: Int, c1: Int, t: Float): Int {
            val a = Math3D.lerp(((c0 ushr 24) and 0xFF).toFloat(), ((c1 ushr 24) and 0xFF).toFloat(), t).toInt().coerceIn(0, 255)
            val r = Math3D.lerp(((c0 ushr 16) and 0xFF).toFloat(), ((c1 ushr 16) and 0xFF).toFloat(), t).toInt().coerceIn(0, 255)
            val g = Math3D.lerp(((c0 ushr 8) and 0xFF).toFloat(), ((c1 ushr 8) and 0xFF).toFloat(), t).toInt().coerceIn(0, 255)
            val b = Math3D.lerp((c0 and 0xFF).toFloat(), (c1 and 0xFF).toFloat(), t).toInt().coerceIn(0, 255)
            return (a shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
}

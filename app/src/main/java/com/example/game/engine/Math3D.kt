package com.example.game.engine

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class Vec3(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    fun set(nx: Float, ny: Float, nz: Float): Vec3 {
        x = nx; y = ny; z = nz
        return this
    }

    fun set(other: Vec3): Vec3 {
        x = other.x; y = other.y; z = other.z
        return this
    }

    fun addScaled(dir: Vec3, scale: Float): Vec3 {
        x += dir.x * scale
        y += dir.y * scale
        z += dir.z * scale
        return this
    }

    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalize(): Vec3 {
        val len = length()
        if (len > 1e-6f) {
            val inv = 1f / len
            x *= inv; y *= inv; z *= inv
        }
        return this
    }

    fun copy(): Vec3 = Vec3(x, y, z)
}

object Math3D {
    const val PI = 3.1415927f
    const val HALF_PI = 1.5707964f

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun clamp(v: Float, minV: Float, maxV: Float): Float = when {
        v < minV -> minV
        v > maxV -> maxV
        else -> v
    }

    fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        val t = clamp((x - edge0) / (edge1 - edge0), 0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun forwardFromYaw(yawRad: Float, out: Vec3): Vec3 {
        return out.set(-sin(yawRad), 0f, -cos(yawRad))
    }

    fun rightFromYaw(yawRad: Float, out: Vec3): Vec3 {
        return out.set(cos(yawRad), 0f, -sin(yawRad))
    }

    fun setIdentity(m: FloatArray) {
        for (i in 0 until 16) m[i] = 0f
        m[0] = 1f; m[5] = 1f; m[10] = 1f; m[15] = 1f
    }

    fun setTransform(
        m: FloatArray,
        tx: Float, ty: Float, tz: Float,
        rx: Float, ry: Float, rz: Float,
        sx: Float, sy: Float, sz: Float
    ) {
        // Order: T * Ry * Rx * Rz * S (column-major OpenGL)
        val cx = cos(rx); val sxr = sin(rx)
        val cy = cos(ry); val syr = sin(ry)
        val cz = cos(rz); val szr = sin(rz)

        // R = Ry * Rx * Rz
        val r00 = cy * cz + syr * sxr * szr
        val r01 = -cy * szr + syr * sxr * cz
        val r02 = syr * cx

        val r10 = cx * szr
        val r11 = cx * cz
        val r12 = -sxr

        val r20 = -syr * cz + cy * sxr * szr
        val r21 = syr * szr + cy * sxr * cz
        val r22 = cy * cx

        m[0] = r00 * sx; m[1] = r10 * sx; m[2] = r20 * sx; m[3] = 0f
        m[4] = r01 * sy; m[5] = r11 * sy; m[6] = r21 * sy; m[7] = 0f
        m[8] = r02 * sz; m[9] = r12 * sz; m[10] = r22 * sz; m[11] = 0f
        m[12] = tx;      m[13] = ty;      m[14] = tz;      m[15] = 1f
    }

    fun setTransformYaw(
        m: FloatArray,
        tx: Float, ty: Float, tz: Float,
        yawRad: Float,
        sx: Float = 1f, sy: Float = 1f, sz: Float = 1f
    ) {
        val c = cos(yawRad)
        val s = sin(yawRad)
        m[0] = c * sx;  m[1] = 0f; m[2] = -s * sx; m[3] = 0f
        m[4] = 0f;      m[5] = sy; m[6] = 0f;      m[7] = 0f
        m[8] = s * sz;  m[9] = 0f; m[10] = c * sz; m[11] = 0f
        m[12] = tx;     m[13] = ty; m[14] = tz;    m[15] = 1f
    }

    fun multiply(out: FloatArray, a: FloatArray, b: FloatArray) {
        for (col in 0 until 4) {
            val b0 = b[col * 4]
            val b1 = b[col * 4 + 1]
            val b2 = b[col * 4 + 2]
            val b3 = b[col * 4 + 3]
            out[col * 4]     = a[0] * b0 + a[4] * b1 + a[8]  * b2 + a[12] * b3
            out[col * 4 + 1] = a[1] * b0 + a[5] * b1 + a[9]  * b2 + a[13] * b3
            out[col * 4 + 2] = a[2] * b0 + a[6] * b1 + a[10] * b2 + a[14] * b3
            out[col * 4 + 3] = a[3] * b0 + a[7] * b1 + a[11] * b2 + a[15] * b3
        }
    }

    fun setPerspective(m: FloatArray, fovYDeg: Float, aspect: Float, near: Float, far: Float) {
        val f = 1f / kotlin.math.tan((fovYDeg * PI / 180f) * 0.5f)
        val rangeInv = 1f / (near - far)
        for (i in 0 until 16) m[i] = 0f
        m[0] = f / aspect
        m[5] = f
        m[10] = (far + near) * rangeInv
        m[11] = -1f
        m[14] = 2f * far * near * rangeInv
    }

    fun setLookAt(
        m: FloatArray,
        eyeX: Float, eyeY: Float, eyeZ: Float,
        centerX: Float, centerY: Float, centerZ: Float,
        upX: Float, upY: Float, upZ: Float
    ) {
        var fx = centerX - eyeX
        var fy = centerY - eyeY
        var fz = centerZ - eyeZ
        val fLen = sqrt(fx * fx + fy * fy + fz * fz).coerceAtLeast(1e-6f)
        fx /= fLen; fy /= fLen; fz /= fLen

        // s = f x up
        var sx = fy * upZ - fz * upY
        var sy = fz * upX - fx * upZ
        var sz = fx * upY - fy * upX
        val sLen = sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(1e-6f)
        sx /= sLen; sy /= sLen; sz /= sLen

        // u = s x f
        val ux = sy * fz - sz * fy
        val uy = sz * fx - sx * fz
        val uz = sx * fy - sy * fx

        m[0] = sx;  m[1] = ux;  m[2] = -fx; m[3] = 0f
        m[4] = sy;  m[5] = uy;  m[6] = -fy; m[7] = 0f
        m[8] = sz;  m[9] = uz;  m[10] = -fz; m[11] = 0f
        m[12] = -(sx * eyeX + sy * eyeY + sz * eyeZ)
        m[13] = -(ux * eyeX + uy * eyeY + uz * eyeZ)
        m[14] = fx * eyeX + fy * eyeY + fz * eyeZ
        m[15] = 1f
    }
}

package com.sleepearly.app.camera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File

object PhotoSaver {
    fun jpegFromCapture(file: File, mirrorFront: Boolean): ByteArray {
        val raw = BitmapFactory.decodeFile(file.absolutePath) ?: error("无法读取照片")
        val rotated = rotateByExif(raw, file)
        val oriented = if (mirrorFront) {
            val matrix = Matrix().apply { preScale(-1f, 1f) }
            Bitmap.createBitmap(rotated, 0, 0, rotated.width, rotated.height, matrix, true)
        } else rotated
        val out = ByteArrayOutputStream()
        oriented.compress(Bitmap.CompressFormat.JPEG, 90, out)
        if (oriented !== rotated) oriented.recycle()
        if (rotated !== raw) rotated.recycle()
        raw.recycle()
        return out.toByteArray()
    }

    private fun rotateByExif(bitmap: Bitmap, file: File): Bitmap {
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

package net.matsudamper.money.frontend.common.feature.uploader

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.ByteArrayOutputStream

/**
 * 元画像は数MBあり、アップロードキューの一覧で全件読むとOOMになるため、プレビュー用の縮小版を作る
 */
internal object ImagePreviewDownscaler {
    private const val PREVIEW_MAX_SIDE_PX = 512
    private const val PREVIEW_JPEG_QUALITY = 80

    fun createPreview(imageBytes: ByteArray): ByteArray? {
        // プレビューは表示の補助なので、作れなくてもキュー登録とアップロードは止めない
        return try {
            createPreviewOrThrow(imageBytes)
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    private fun createPreviewOrThrow(imageBytes: ByteArray): ByteArray? {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, boundsOptions)
        val longerSide = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
        if (longerSide <= 0) return null

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(longerSide)
        }
        val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, decodeOptions) ?: return null
        // compress後のJPEGにはEXIFが残らないため、向きを画素に反映してから保存する
        val rotatedBitmap = rotateByExif(imageBytes, bitmap)
        return try {
            ByteArrayOutputStream().use { outputStream ->
                rotatedBitmap.compress(Bitmap.CompressFormat.JPEG, PREVIEW_JPEG_QUALITY, outputStream)
                outputStream.toByteArray()
            }
        } finally {
            if (rotatedBitmap !== bitmap) rotatedBitmap.recycle()
            bitmap.recycle()
        }
    }

    private fun rotateByExif(imageBytes: ByteArray, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(imageBytes.inputStream()).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix()
        matrix.postRotate(degrees)
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun calculateInSampleSize(longerSide: Int): Int {
        return generateSequence(1) { it * 2 }
            .first { longerSide / (it * 2) < PREVIEW_MAX_SIDE_PX }
    }
}

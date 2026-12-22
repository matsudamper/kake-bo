package net.matsudamper.money.frontend.common.feature.uploader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class ImageUploadLocalStorageAndroidImpl(
    private val context: Context,
) : ImageUploadLocalStorage {

    private fun rawImageFile(id: String): File =
        File(context.cacheDir, "image_uploads/$id.raw")

    private fun previewFile(id: String): File =
        File(context.cacheDir, "image_uploads/$id.preview")

    override suspend fun writeRawImage(id: String, bytes: ByteArray) {
        withContext(Dispatchers.IO) {
            rawImageFile(id).also { it.parentFile?.mkdirs() }.writeBytes(bytes)
        }
    }

    override suspend fun writePreview(id: String, bytes: ByteArray) {
        withContext(Dispatchers.IO) {
            previewFile(id).also { it.parentFile?.mkdirs() }.writeBytes(bytes)
        }
    }

    override suspend fun readRawImage(id: String): ByteArray? {
        return withContext(Dispatchers.IO) {
            rawImageFile(id).takeIf { it.exists() }?.readBytes()
        }
    }

    override suspend fun readPreview(id: String): ByteArray? {
        return withContext(Dispatchers.IO) {
            val previewFile = previewFile(id)
            if (previewFile.exists()) {
                previewFile.readBytes()
            } else {
                // 元画像は数MBあり、一覧の更新ごとに全件読むとOOMになるため、縮小版を作って保存する
                val rawImageFile = rawImageFile(id)
                if (rawImageFile.exists()) {
                    createDownscaledPreview(rawImageFile)
                        ?.also { previewBytes ->
                            // 保存できなくても次回作り直せばよいので、一覧の表示は止めない
                            try {
                                previewFile.writeBytes(previewBytes)
                            } catch (_: IOException) {
                                // 書きかけのファイルが残ると次回それを読んでしまうため消す
                                previewFile.delete()
                            }
                        }
                } else {
                    null
                }
            }
        }
    }

    override suspend fun deleteImages(id: String) {
        withContext(Dispatchers.IO) {
            rawImageFile(id).delete()
            previewFile(id).delete()
        }
    }

    private fun createDownscaledPreview(rawImageFile: File): ByteArray? {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(rawImageFile.path, boundsOptions)
        val longerSide = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
        if (longerSide <= 0) return null

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(longerSide)
        }
        val bitmap = BitmapFactory.decodeFile(rawImageFile.path, decodeOptions) ?: return null
        // compress後のJPEGにはEXIFが残らないため、向きを画素に反映してから保存する
        val rotatedBitmap = rotateByExif(rawImageFile, bitmap)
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

    private fun rotateByExif(rawImageFile: File, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(rawImageFile.path).getAttributeInt(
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

    private companion object {
        const val PREVIEW_MAX_SIDE_PX = 512
        const val PREVIEW_JPEG_QUALITY = 80
    }
}

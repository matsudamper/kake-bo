package net.matsudamper.money.frontend.common.feature.uploader

import android.content.Context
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
            val previewFile = previewFile(id)
            // プレビューは表示の補助なので、保存できなくてもキュー登録とアップロードは止めない
            try {
                previewFile.also { it.parentFile?.mkdirs() }.writeBytes(bytes)
            } catch (_: IOException) {
                // 書きかけのファイルが残ると壊れたプレビューを読んでしまうため消す
                previewFile.delete()
            }
        }
    }

    override suspend fun readRawImage(id: String): ByteArray? {
        return withContext(Dispatchers.IO) {
            rawImageFile(id).takeIf { it.exists() }?.readBytes()
        }
    }

    override suspend fun readPreview(id: String): ByteArray? {
        return withContext(Dispatchers.IO) {
            previewFile(id).takeIf { it.exists() }?.readBytes()
        }
    }

    override suspend fun deleteImages(id: String) {
        withContext(Dispatchers.IO) {
            rawImageFile(id).delete()
            previewFile(id).delete()
        }
    }
}

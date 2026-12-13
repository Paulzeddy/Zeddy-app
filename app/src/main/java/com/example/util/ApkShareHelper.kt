package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object ApkShareHelper {
    suspend fun shareInstalledApk(context: Context): Result<Unit> = runCatching {
        val apkFile = withContext(Dispatchers.IO) {
            val sourceApk = File(context.applicationInfo.sourceDir)
            require(sourceApk.exists() && sourceApk.canRead()) {
                "Installed APK file is not accessible"
            }
            val shareDir = File(context.cacheDir, "shared_apk").apply { mkdirs() }
            val exportApk = File(shareDir, "JeanPaulZeddysGame.apk")
            sourceApk.inputStream().use { input ->
                exportApk.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            exportApk
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, apkUri)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.app_name))
            putExtra(
                Intent.EXTRA_TEXT,
                "Install ${context.getString(R.string.app_name)} — 100 endless offline mini-games!"
            )
            clipData = ClipData.newRawUri(context.getString(R.string.app_name), apkUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(
            shareIntent,
            context.getString(R.string.share_apk_chooser_title)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }
}

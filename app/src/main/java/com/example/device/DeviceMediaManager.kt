package com.example.device

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object DeviceMediaManager {

    fun hasCameraHardware(context: Context): Boolean {
        return try {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        } catch (_: Exception) {
            false
        }
    }

    fun requiredGalleryPermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    fun isPermissionGranted(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun isPermanentlyDenied(context: Context, permission: String, requestedBefore: Boolean): Boolean {
        if (!requestedBefore) return false
        val activity = context.findActivity() ?: return false
        return !isPermissionGranted(context, permission) &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    }

    fun openAppSettings(context: Context) {
        try {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            // Fallback safe guard if settings activity cannot be resolved
        }
    }

    fun createTempCameraCaptureUri(context: Context, prefix: String = "capture"): Uri? {
        return try {
            val captureDir = File(context.cacheDir, "camera_captures")
            if (!captureDir.exists()) captureDir.mkdirs()
            val tempFile = File(captureDir, "${prefix}_${System.currentTimeMillis()}.jpg")
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                tempFile
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun copyUriToInternalStorage(
        context: Context,
        sourceUri: Uri,
        targetFileName: String
    ): String? = withContext(Dispatchers.IO) {
        try {
            val destFile = File(context.filesDir, targetFileName)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            if (destFile.exists() && destFile.length() > 0L) {
                destFile.absolutePath
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun deleteInternalFile(path: String?): Boolean = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext false
        try {
            val file = File(path)
            if (file.exists()) file.delete() else false
        } catch (_: Exception) {
            false
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

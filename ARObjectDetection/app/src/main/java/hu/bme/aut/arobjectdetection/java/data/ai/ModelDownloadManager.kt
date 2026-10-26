/*
 * Copyright 2026 Tamas Gal - All Rights Reserved
 */
package hu.bme.aut.arobjectdetection.java.data.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.StatFs
import android.util.Log
import hu.bme.aut.arobjectdetection.ml.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Downloading(val progress: Float) : DownloadState
    data object Completed : DownloadState
    data class Error(val message: String) : DownloadState
}

class ModelDownloadManager(private val context: Context) {

    companion object {
        const val MODEL_FILENAME = "Gemma3-1B-IT_multi-prefill-seq_q4_block128_ekv4096.task"
        const val MODEL_URL = "https://huggingface.co/GTamas818/gemma3-1b-android-task/resolve/main/Gemma3-1B-IT_multi-prefill-seq_q4_block128_ekv4096.task"
        private const val REQUIRED_BYTES = 2L * 1024 * 1024 * 1024 // 2 GB
    }

    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState

    fun isModelInstalled(): Boolean {
        val file = File(context.noBackupFilesDir, MODEL_FILENAME)
        return file.exists() && file.length() > 0
    }

    fun deleteModel() {
        val file = File(context.noBackupFilesDir, MODEL_FILENAME)
        if (file.exists()) {
            file.delete()
        }
        _downloadState.value = DownloadState.Idle
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun hasEnoughStorage(): Boolean {
        return try {
            val stat = StatFs(context.noBackupFilesDir.absolutePath)
            val availableBytes = stat.availableBlocksLong * stat.blockSizeLong
            availableBytes >= REQUIRED_BYTES
        } catch (e: Exception) {
            Log.e("ModelDownloadManager", "Error checking storage space", e)
            true // fallback to allow attempt if StatFs fails
        }
    }

    suspend fun downloadModel() = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            _downloadState.value = DownloadState.Error(context.getString(R.string.error_no_internet))
            return@withContext
        }

        if (!hasEnoughStorage()) {
            _downloadState.value = DownloadState.Error(context.getString(R.string.error_not_enough_storage))
            return@withContext
        }

        val targetFile = File(context.noBackupFilesDir, MODEL_FILENAME)
        val client = OkHttpClient()
        val request = Request.Builder().url(MODEL_URL).build()

        try {
            _downloadState.value = DownloadState.Downloading(0f)
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw RuntimeException("Server returned HTTP ${response.code}")
                }
                val body = response.body ?: throw RuntimeException("Empty response body")
                val contentLength = body.contentLength()
                
                body.byteStream().use { inputStream ->
                    FileOutputStream(targetFile).use { outputStream ->
                        val buffer = ByteArray(8 * 1024)
                        var bytesDownloaded = 0L
                        var bytesRead: Int
                        while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                            outputStream.write(buffer, 0, bytesRead)
                            bytesDownloaded += bytesRead
                            if (contentLength > 0) {
                                val progress = bytesDownloaded.toFloat() / contentLength.toFloat()
                                _downloadState.value = DownloadState.Downloading(progress.coerceIn(0f, 1f))
                            }
                        }
                        outputStream.flush()
                    }
                }
            }
            _downloadState.value = DownloadState.Completed
            Log.d("ModelDownloadManager", "Model downloaded successfully to ${targetFile.absolutePath}")
        } catch (e: UnknownHostException) {
            Log.e("ModelDownloadManager", "No internet connection", e)
            if (targetFile.exists()) targetFile.delete()
            _downloadState.value = DownloadState.Error(context.getString(R.string.error_no_internet))
        } catch (e: SocketTimeoutException) {
            Log.e("ModelDownloadManager", "Download timed out", e)
            if (targetFile.exists()) targetFile.delete()
            _downloadState.value = DownloadState.Error(context.getString(R.string.error_connection_timeout))
        } catch (e: IOException) {
            Log.e("ModelDownloadManager", "Network IO error", e)
            if (targetFile.exists()) targetFile.delete()
            _downloadState.value = DownloadState.Error(context.getString(R.string.error_network))
        } catch (e: Exception) {
            Log.e("ModelDownloadManager", "Download failed", e)
            if (targetFile.exists()) targetFile.delete()
            val errorMsg = e.localizedMessage ?: context.getString(R.string.error_unknown)
            _downloadState.value = DownloadState.Error(context.getString(R.string.download_dialog_error, errorMsg))
        }
    }
}

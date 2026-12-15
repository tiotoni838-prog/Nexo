package com.example.updates

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

private const val TAG = "AppUpdateCoordinator"

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Long,
        val detail: String,
    ) : AppUpdateUiState

    data class RemoteUpdateAvailable(
        val versionCode: Long,
        val versionName: String,
        val title: String,
        val changelog: String,
        val downloadUrl: String,
        val mandatory: Boolean,
        val isPreview: Boolean = false,
    ) : AppUpdateUiState

    data class PlayUpdateAvailable(
        val availableVersionCode: Int,
        val appUpdateInfo: AppUpdateInfo,
    ) : AppUpdateUiState

    data object PlayUpdateReadyToInstall : AppUpdateUiState

    data class Error(val message: String) : AppUpdateUiState
}

class AppUpdateCoordinator(context: Context) {
    private val appContext = context.applicationContext
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val playUpdateManager: AppUpdateManager? = runCatching {
        AppUpdateManagerFactory.create(appContext)
    }.getOrNull()

    private val _updateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val updateState: StateFlow<AppUpdateUiState> = _updateState.asStateFlow()

    private val installListener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            _updateState.value = AppUpdateUiState.PlayUpdateReadyToInstall
        }
    }

    init {
        runCatching { playUpdateManager?.registerListener(installListener) }
    }

    fun getCurrentVersionInfo(): Pair<String, Long> {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.packageManager.getPackageInfo(
                    appContext.packageName,
                    PackageManager.PackageInfoFlags.of(0),
                )
            } else {
                @Suppress("DEPRECATION")
                appContext.packageManager.getPackageInfo(appContext.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            (info.versionName ?: "1.0") to code
        }.getOrDefault("1.0" to 1L)
    }

    suspend fun checkForUpdates(
        updateChannel: String,
        remoteManifestUrl: String,
        userInitiated: Boolean,
    ) {
        if (userInitiated) {
            _updateState.value = AppUpdateUiState.Checking
        }

        val (_, currentCode) = getCurrentVersionInfo()
        val (currentName, _) = getCurrentVersionInfo()

        val checkPlay = updateChannel == "BOTH" || updateChannel == "PLAY_STORE"
        val checkRemote = (updateChannel == "BOTH" || updateChannel == "REMOTE_JSON") &&
            remoteManifestUrl.isNotBlank()

        if (checkPlay) {
            val foundPlay = checkGooglePlayUpdates(userInitiated)
            if (foundPlay) return
        }

        if (checkRemote) {
            val remoteResult = fetchRemoteManifest(remoteManifestUrl, currentCode)
            remoteResult.fold(
                onSuccess = { remoteUpdate ->
                    if (remoteUpdate != null) {
                        _updateState.value = remoteUpdate
                        return
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) throw err
                    Log.w(TAG, "Remote manifest check failed", err)
                    if (userInitiated) {
                        _updateState.value = AppUpdateUiState.Error(
                            err.localizedMessage ?: "No se pudo consultar el manifiesto remoto."
                        )
                        return
                    }
                }
            )
        }

        if (userInitiated) {
            val channelDesc = when {
                updateChannel == "PLAY_STORE" -> "Canal Google Play verificado."
                remoteManifestUrl.isBlank() -> "No hay URL JSON remota configurada aún; versión actual activa."
                else -> "Tu APK está en la versión más reciente."
            }
            _updateState.value = AppUpdateUiState.UpToDate(
                currentVersionName = currentName,
                currentVersionCode = currentCode,
                detail = channelDesc,
            )
        }
    }

    private suspend fun checkGooglePlayUpdates(userInitiated: Boolean): Boolean = withContext(Dispatchers.Main) {
        val manager = playUpdateManager ?: return@withContext false
        try {
            val info = suspendPlayTask(manager.appUpdateInfo) ?: return@withContext false
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                _updateState.value = AppUpdateUiState.PlayUpdateReadyToInstall
                return@withContext true
            }
            if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
            ) {
                _updateState.value = AppUpdateUiState.PlayUpdateAvailable(
                    availableVersionCode = info.availableVersionCode(),
                    appUpdateInfo = info,
                )
                return@withContext true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Play Store check skipped (sideloaded/non-Play install): ${e.message}")
            if (userInitiated && playUpdateManager == null) {
                _updateState.value = AppUpdateUiState.Error("Google Play Services no disponible en este dispositivo.")
            }
        }
        false
    }

    fun startPlayFlexibleUpdate(activity: Activity, info: AppUpdateInfo) {
        runCatching {
            playUpdateManager?.startUpdateFlow(
                info,
                activity,
                AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build(),
            )
        }.onFailure { err ->
            _updateState.value = AppUpdateUiState.Error(err.localizedMessage ?: "No se pudo iniciar la descarga en Play.")
        }
    }

    fun completePlayUpdate() {
        runCatching {
            playUpdateManager?.completeUpdate()
        }
    }

    fun triggerPreviewDialog(remoteManifestUrl: String) {
        val (currentName, currentCode) = getCurrentVersionInfo()
        val nextCode = currentCode + 1L
        val targetLink = remoteManifestUrl.takeIf { it.startsWith("http") }
            ?: "https://github.com/releases"
        _updateState.value = AppUpdateUiState.RemoteUpdateAvailable(
            versionCode = nextCode,
            versionName = "$currentName.$nextCode",
            title = "Nueva actualización de Aether Studio",
            changelog = "• Nuevo motor conversacional Aether IA estilo Claude/ChatGPT.\n• Conectores universales interactivos en el chat.\n• Navegador Google Chrome limpio con modo PC.\n• Mejoras de rendimiento y estabilidad.",
            downloadUrl = targetLink,
            mandatory = false,
            isPreview = true,
        )
    }

    fun dismissPrompt() {
        _updateState.value = AppUpdateUiState.Idle
    }

    private suspend fun fetchRemoteManifest(
        url: String,
        currentCode: Long,
    ): Result<AppUpdateUiState.RemoteUpdateAvailable?> = withContext(Dispatchers.IO) {
        try {
            val normalized = url.trim()
            if (!normalized.startsWith("https://") && !normalized.startsWith("http://")) {
                return@withContext Result.failure(IllegalArgumentException("La URL debe empezar con https://"))
            }
            val request = Request.Builder()
                .url(normalized)
                .header("Accept", "application/json")
                .header("User-Agent", "AetherStudio-Updater/1.0")
                .build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("El servidor respondió HTTP ${response.code}")
                    )
                }
                val body = response.body?.string().orEmpty()
                val json = JSONObject(body)

                // Support both custom version.json AND GitHub Releases API JSON (/releases/latest)
                val parsed = if (json.has("tag_name") && json.has("html_url")) {
                    parseGitHubRelease(json, currentCode)
                } else {
                    parseCustomManifest(json, currentCode)
                }
                Result.success(parsed)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseCustomManifest(
        json: JSONObject,
        currentCode: Long,
    ): AppUpdateUiState.RemoteUpdateAvailable? {
        val latestCode = json.optLong("latestVersionCode", 0L)
        if (latestCode <= currentCode) return null
        val versionName = json.optString("latestVersionName", "v$latestCode")
        val title = json.optString("title", "Actualización disponible ($versionName)")
        val changelog = json.optString("changelog", "Mejoras generales y nuevas funciones en Aether Studio.")
        val downloadUrl = json.optString("apkDirectUrl").ifBlank { json.optString("downloadUrl") }
        if (downloadUrl.isBlank()) return null
        val mandatory = json.optBoolean("mandatory", false)
        return AppUpdateUiState.RemoteUpdateAvailable(
            versionCode = latestCode,
            versionName = versionName,
            title = title,
            changelog = changelog,
            downloadUrl = downloadUrl,
            mandatory = mandatory,
        )
    }

    private fun parseGitHubRelease(
        json: JSONObject,
        currentCode: Long,
    ): AppUpdateUiState.RemoteUpdateAvailable? {
        val tagName = json.optString("tag_name", "")
        val numericDigits = Regex("\\d+").findAll(tagName).mapNotNull { it.value.toLongOrNull() }.toList()
        val inferredCode = when {
            numericDigits.size == 1 -> numericDigits.first()
            numericDigits.size >= 2 -> numericDigits[0] * 100L + numericDigits[1]
            else -> currentCode
        }
        if (inferredCode <= currentCode) return null
        val assets = json.optJSONArray("assets")
        var apkUrl = json.optString("html_url")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name")
                val dl = asset.optString("browser_download_url")
                if (name.endsWith(".apk", ignoreCase = true) && dl.isNotBlank()) {
                    apkUrl = dl
                    break
                }
            }
        }
        return AppUpdateUiState.RemoteUpdateAvailable(
            versionCode = inferredCode,
            versionName = tagName.ifBlank { "v$inferredCode" },
            title = json.optString("name").ifBlank { "Nueva versión $tagName" },
            changelog = json.optString("body").ifBlank { "Nueva versión lista para descargar." },
            downloadUrl = apkUrl,
            mandatory = false,
        )
    }

    fun cleanup() {
        runCatching { playUpdateManager?.unregisterListener(installListener) }
    }
}

private suspend fun <T> suspendPlayTask(task: com.google.android.gms.tasks.Task<T>): T? {
    return kotlinx.coroutines.suspendCancellableCoroutine { cont ->
        task.addOnSuccessListener { result ->
            if (cont.isActive) cont.resumeWith(Result.success(result))
        }.addOnFailureListener { exc ->
            if (cont.isActive) cont.resumeWith(Result.failure(exc))
        }
    }
}

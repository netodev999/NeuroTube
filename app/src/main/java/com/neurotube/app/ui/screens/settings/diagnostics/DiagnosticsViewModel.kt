package com.neurotube.app.ui.screens.settings.diagnostics

import android.content.Context
import android.net.Uri
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.neurotube.app.data.local.PlayerPreferences
import com.neurotube.app.data.recommendation.snapshot.HomeSnapshotStore
import com.neurotube.app.player.stream.ClientGateTracker
import com.neurotube.app.ui.screens.settings.SettingsViewModel
import com.neurotube.app.utils.DeviceInfo
import com.neurotube.app.utils.NeuroTubeDiagnostics
import com.neurotube.app.utils.cipher.CipherDeobfuscator
import com.neurotube.app.utils.cipher.PlayerJsFetcher
import com.neurotube.app.utils.potoken.WebPoTokenSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class DiagnosticsViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val preferences: PlayerPreferences,
        private val snapshots: HomeSnapshotStore,
    ) : SettingsViewModel() {
        val device: DeviceInfo by lazy { NeuroTubeDiagnostics.deviceInfo(context) }

        private val _session = MutableStateFlow<LogState>(LogState.Loading)
        private val _crashes = MutableStateFlow<LogState>(LogState.Loading)
        val session: StateFlow<LogState> = _session.asStateFlow()
        val crashes: StateFlow<LogState> = _crashes.asStateFlow()

        private var sessionText = ""

        val recordingSnapshots: StateFlow<Boolean> = preferences.homeSnapshotRecording.asState(false)

        private val _snapshotCount = MutableStateFlow(0)
        val snapshotCount: StateFlow<Int> = _snapshotCount.asStateFlow()

        init {
            viewModelScope.launch { _snapshotCount.value = snapshots.count() }
            viewModelScope.launch(Dispatchers.IO) {
                sessionText = NeuroTubeDiagnostics.readSessionLogs()
                _session.value = parseLog(sessionText, ::logcatLevel)
                _crashes.value = parseLog(NeuroTubeDiagnostics.crashLogsOrNull(context), ::crashLevel)
            }
        }

        /** Switching recording off deletes the snapshots already kept. */
        fun setRecordingSnapshots(enabled: Boolean) =
            write {
                preferences.setHomeSnapshotRecording(enabled)
                if (!enabled) {
                    snapshots.clear()
                    _snapshotCount.value = 0
                }
            }

        suspend fun exportSnapshot(uri: Uri): Boolean =
            withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri)?.use { snapshots.exportLatest(it) } ?: false }
                    .getOrDefault(false)
            }

        suspend fun report(): String = withContext(Dispatchers.IO) { NeuroTubeDiagnostics.buildFullReport(context, sessionText) }

        fun clearCrashes() =
            write {
                withContext(Dispatchers.IO) { NeuroTubeDiagnostics.clearCrashLogs(context) }
                _crashes.value = LogState.Empty
            }

        /**
         * Re-attesting alone cannot lift a verdict the stream servers already reached about this
         * visitor, so the identity itself is discarded: the supported form of the "clear app data"
         * workaround for videos that stall a minute in.
         */
        suspend fun resetSession() {
            WebPoTokenSession.resetIdentity()
            ClientGateTracker.clear()
            CipherDeobfuscator.invalidateSignatureTimestamp()
            withContext(Dispatchers.IO) { PlayerJsFetcher.invalidateCache() }
        }
    }

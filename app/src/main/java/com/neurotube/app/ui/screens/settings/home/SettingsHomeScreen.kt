package com.neurotube.app.ui.screens.settings.home

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.neurotube.app.R
import com.neurotube.app.ui.components.settings.SettingEntry
import com.neurotube.app.ui.components.settings.SettingsDestination
import com.neurotube.app.ui.components.settings.SettingsPage
import com.neurotube.app.ui.components.settings.SettingsTarget
import com.neurotube.app.ui.components.shared.NeuroTubeAlertDialog
import com.neurotube.app.ui.components.shared.NeuroTubeChoice
import com.neurotube.app.ui.components.shared.FlowChoiceDialog
import com.neurotube.app.ui.components.shared.NeuroTubeSearchField
import com.neurotube.app.ui.screens.settings.index.DestinationIndex
import com.neurotube.app.ui.screens.settings.index.HomeIndex
import com.neurotube.app.ui.screens.settings.index.SettingsSearch

private val SearchFieldBottomPadding = 8.dp

/**
 * The settings list: search, the persona card, Deep Focus, and one row per settings page grouped
 * the way people look for them. Beside a detail pane, [selected] marks the page open next to it.
 */
@Composable
internal fun SettingsHomeScreen(
    selected: SettingsDestination?,
    onOpen: (SettingsTarget) -> Unit,
    onOpenUpdate: () -> Unit,
    onBack: () -> Unit,
    viewModel: SettingsHomeViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val deepFocus by viewModel.deepFocus.collectAsStateWithLifecycle()
    val persona by viewModel.persona.collectAsStateWithLifecycle()
    val updateCheck by viewModel.updateCheck.collectAsStateWithLifecycle()
    val accountName by viewModel.signedInAccountName.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var query by rememberSaveable { mutableStateOf("") }
    var highlight by remember { mutableStateOf<String?>(null) }
    var showDurationDialog by rememberSaveable { mutableStateOf(false) }

    val checkingLabel = stringResource(R.string.checking_for_updates)
    val searchable = rememberSearchableSettings()
    LifecycleResumeEffect(selected) {
        viewModel.refreshPersona()
        onPauseOrDispose {}
    }
    val results = remember(query, searchable) { SettingsSearch.search(query, searchable) }

    UpdateCheckFeedback(
        state = updateCheck,
        snackbarHostState = snackbarHostState,
        onConsumed = viewModel::consumeUpdateCheck,
    )

    val onResultClick: (SettingEntry) -> Unit = { entry ->
        query = ""
        val page = DestinationIndex.destinationOf(entry)
        when {
            entry.key == HomeIndex.checkForUpdates.key -> viewModel.checkForUpdates()
            entry.key == HomeIndex.account.key -> onOpen(SettingsTarget(SettingsDestination.ACCOUNT))
            page != null -> onOpen(SettingsTarget(page))
            entry.destination == SettingsDestination.HOME -> highlight = entry.key
            else -> onOpen(entry.target)
        }
    }

    SettingsPage(
        title = stringResource(R.string.settings_title),
        onBack = onBack,
        highlight = highlight,
        snackbarHostState = snackbarHostState,
        header = {
            NeuroTubeSearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = stringResource(R.string.ui_search_settings),
                onClear = { query = "" },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = SearchFieldBottomPadding),
            )
        },
    ) {
        if (query.isNotBlank()) {
            searchResults(query = query, results = results, onResultClick = onResultClick)
        } else {
            homeContent(
                state =
                    SettingsHomeState(
                        selected = selected,
                        persona = persona,
                        deepFocus = deepFocus,
                        accountName = accountName,
                        updateCheckingLabel = checkingLabel.takeIf { updateCheck == UpdateCheckState.Checking },
                    ),
                actions =
                    SettingsHomeActions(
                        onOpen = onOpen,
                        onDeepFocusChange = viewModel::setDeepFocusEnabled,
                        onDurationClick = { showDurationDialog = true },
                        onSaveHistoryChange = viewModel::setDeepFocusSaveToHistory,
                        onScrobbleChange = viewModel::setDeepFocusScrobble,
                        onCheckForUpdates = viewModel::checkForUpdates,
                        onAccountClick = { onOpen(SettingsTarget(SettingsDestination.ACCOUNT)) },
                    ),
            )
        }
    }

    if (showDurationDialog) {
        FlowChoiceDialog(
            title = stringResource(R.string.deep_focus_dialog_title),
            description = stringResource(R.string.deep_focus_dialog_body),
            icon = Icons.Outlined.Timer,
            options = DeepFocusDurations.map { NeuroTubeChoice(it, deepFocusDurationLabel(it)) },
            selected = deepFocus.expireHours,
            onSelect = viewModel::setDeepFocusExpireHours,
            onDismiss = { showDurationDialog = false },
        )
    }

    LaunchedEffect(updateCheck) {
        if (updateCheck is UpdateCheckState.Available) {
            viewModel.consumeUpdateCheck()
            onOpenUpdate()
        }
    }
}

@Composable
private fun UpdateCheckFeedback(
    state: UpdateCheckState,
    snackbarHostState: SnackbarHostState,
    onConsumed: () -> Unit,
) {
    val upToDate = stringResource(R.string.neurotube_is_up_to_date)
    val failed = stringResource(R.string.update_check_failed)
    LaunchedEffect(state) {
        val message =
            when (state) {
                UpdateCheckState.UpToDate -> upToDate
                UpdateCheckState.Failed -> failed
                else -> return@LaunchedEffect
            }
        // Consuming first would change this effect's key and cancel it before the snackbar shows.
        try {
            snackbarHostState.showSnackbar(message)
        } finally {
            onConsumed()
        }
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.ArchitectScreen
import com.example.ui.screens.InspectorScreen
import com.example.ui.screens.PrefixManagerScreen
import com.example.ui.screens.SecurityScreen
import com.example.ui.screens.TestingGuideScreen
import com.example.ui.theme.WinRunnerTheme
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val darkTheme by vm.darkTheme.collectAsStateWithLifecycle()
            WinRunnerTheme(darkTheme = darkTheme) {
                WinRunnerApp(viewModel = vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WinRunnerApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedDest by viewModel.selectedDestination.collectAsStateWithLifecycle()
    val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()
    val prefixes by viewModel.prefixes.collectAsStateWithLifecycle()
    val snapshots by viewModel.snapshots.collectAsStateWithLifecycle()
    val inspections by viewModel.inspections.collectAsStateWithLifecycle()
    val activeInspection by viewModel.activeInspection.collectAsStateWithLifecycle()
    val isAnalyzing by viewModel.isAnalyzing.collectAsStateWithLifecycle()
    val prefillInspection by viewModel.prefillPrefixFromInspection.collectAsStateWithLifecycle()
    val securityChecks by viewModel.securityChecks.collectAsStateWithLifecycle()
    val testSteps by viewModel.testSteps.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back press on secondary tabs returns to Arsitek home
    BackHandler(enabled = selectedDest != AppDestination.ARCHITECT) {
        viewModel.navigateTo(AppDestination.ARCHITECT)
    }

    val secDone = securityChecks.count { it.isChecked }
    val secTotal = securityChecks.size.coerceAtLeast(1)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = when (selectedDest) {
                                AppDestination.ARCHITECT -> "WinRunner Lab"
                                AppDestination.INSPECTOR -> "Inspektor PE"
                                AppDestination.PREFIXES -> "Prefix & Skrip"
                                AppDestination.SECURITY -> "Keamanan Linux"
                                AppDestination.TESTING -> "Panduan Uji"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.toggleTheme() },
                            modifier = Modifier.testTag("toggle_theme_button")
                        ) {
                            Icon(
                                imageVector = if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = stringResource(R.string.cd_toggle_theme),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = selectedDest == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = destIcon(dest, selected),
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = selectedDest == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = destIcon(dest, selected),
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_${dest.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (selectedDest) {
                        AppDestination.ARCHITECT -> ArchitectScreen(
                            prefixCount = prefixes.size,
                            securityProgressText = "$secDone/$secTotal",
                            onNavigate = viewModel::navigateTo,
                            onShowMessage = viewModel::showMessage
                        )
                        AppDestination.INSPECTOR -> InspectorScreen(
                            isAnalyzing = isAnalyzing,
                            activeInspection = activeInspection,
                            history = inspections,
                            onPickExeUri = { uri -> viewModel.inspectUri(context, uri) },
                            onLoadDemoSample = viewModel::inspectDemoSample,
                            onSelectHistory = viewModel::selectInspection,
                            onDeleteHistory = viewModel::deleteInspection,
                            onCreatePrefixFromInspection = viewModel::sendInspectionToNewPrefix,
                            onShowMessage = viewModel::showMessage
                        )
                        AppDestination.PREFIXES -> PrefixManagerScreen(
                            prefixes = prefixes,
                            snapshots = snapshots,
                            prefillInspection = prefillInspection,
                            onConsumePrefill = viewModel::clearPrefillInspection,
                            onCreatePrefix = viewModel::createPrefix,
                            onDeletePrefix = viewModel::deletePrefix,
                            onCreateSnapshot = viewModel::createSnapshot,
                            onRollbackSnapshot = viewModel::rollbackToSnapshot,
                            onDeleteSnapshot = viewModel::deleteSnapshot,
                            onShowMessage = viewModel::showMessage
                        )
                        AppDestination.SECURITY -> SecurityScreen(
                            checks = securityChecks,
                            onToggleCheck = viewModel::toggleSecurityCheck,
                            onReset = viewModel::resetSecurityChecks,
                            onShowMessage = viewModel::showMessage
                        )
                        AppDestination.TESTING -> TestingGuideScreen(
                            steps = testSteps,
                            onToggleStep = viewModel::toggleTestStep,
                            onResetSteps = viewModel::resetTestSteps,
                            onShowMessage = viewModel::showMessage
                        )
                    }
                }
            }
        }
    }
}

private fun destIcon(dest: AppDestination, selected: Boolean) = when (dest) {
    AppDestination.ARCHITECT -> if (selected) Icons.Filled.Architecture else Icons.Outlined.Architecture
    AppDestination.INSPECTOR -> if (selected) Icons.Filled.Memory else Icons.Outlined.Memory
    AppDestination.PREFIXES -> if (selected) Icons.Filled.FolderCopy else Icons.Outlined.FolderCopy
    AppDestination.SECURITY -> if (selected) Icons.Filled.Security else Icons.Outlined.Security
    AppDestination.TESTING -> if (selected) Icons.Filled.Terminal else Icons.Outlined.Terminal
}

package com.augrb.timetracking.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.augrb.timetracking.ui.components.SettingsDialog
import com.augrb.timetracking.ui.viewmodel.TimeTrackerViewModel
import kotlinx.coroutines.launch

enum class PeriodViewMode {
    MONTHLY, WEEKLY
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: TimeTrackerViewModel) {
    val tabs = listOf("Zeiterfassung", "Übersicht")
    val pagerState = rememberPagerState { 3 }
    val coroutineScope = rememberCoroutineScope()

    var selectedPeriodMode by remember { mutableStateOf(PeriodViewMode.MONTHLY) }
    var showPeriodDropdown by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Surface(
                modifier = Modifier.statusBarsPadding(),
                color = MaterialTheme.colorScheme.surface
            ) {
                PrimaryTabRow(selectedTabIndex = pagerState.currentPage) {
                    // Tab 0: Zeiterfassung
                    Tab(
                        selected = pagerState.currentPage == 0,
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(0)
                            }
                        },
                        text = { Text(tabs[0]) }
                    )

                    // Tab 1: Übersicht
                    Tab(
                        selected = pagerState.currentPage == 1,
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(1)
                            }
                        },
                        text = { Text(tabs[1]) }
                    )

                    // Tab 2: Monats-/Wochenübersicht Dropdown Tab
                    Tab(
                        selected = pagerState.currentPage == 2,
                        onClick = {
                            if (pagerState.currentPage == 2) {
                                showPeriodDropdown = !showPeriodDropdown
                            } else {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(2)
                                }
                            }
                        },
                        text = {
                            Box {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (selectedPeriodMode == PeriodViewMode.MONTHLY) "Monat" else "Woche",
                                        maxLines = 1,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "Auswahl wechseln",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showPeriodDropdown,
                                    onDismissRequest = { showPeriodDropdown = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Monatsübersicht") },
                                        onClick = {
                                            selectedPeriodMode = PeriodViewMode.MONTHLY
                                            showPeriodDropdown = false
                                            if (pagerState.currentPage != 2) {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(2)
                                                }
                                            }
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Wochenübersicht") },
                                        onClick = {
                                            selectedPeriodMode = PeriodViewMode.WEEKLY
                                            showPeriodDropdown = false
                                            if (pagerState.currentPage != 2) {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(2)
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    )
                }
            }
        },
        floatingActionButton = {
            SmallFloatingActionButton(
                onClick = { showSettingsDialog = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Einstellungen"
                )
            }
        }
    ) { paddingValues ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) { page ->
            when (page) {
                0 -> EntryScreen(
                    viewModel = viewModel,
                    onEntrySaved = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(1)
                        }
                    }
                )
                1 -> OverviewScreen(viewModel = viewModel)
                2 -> {
                    if (selectedPeriodMode == PeriodViewMode.MONTHLY) {
                        MonthlyViewScreen(viewModel = viewModel)
                    } else {
                        WeeklyViewScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            viewModel = viewModel,
            onDismiss = { showSettingsDialog = false }
        )
    }
}
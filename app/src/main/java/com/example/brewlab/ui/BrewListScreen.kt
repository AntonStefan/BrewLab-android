package com.example.brewlab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.brewlab.model.BrewLog
import com.example.brewlab.model.sampleBrewLogs
import com.example.brewlab.ui.theme.BrewLabTheme

// ─────────────────────────────────────────────────────────────────────────────
// Screen
// ─────────────────────────────────────────────────────────────────────────────

private val filterOptions = listOf("All", "Moka Pot", "Espresso", "V60")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrewListScreen(
    state: BrewUiState,
    onFilterSelect: (String) -> Unit,
    onRefresh: () -> Unit,
    onDismissError: () -> Unit,
    onAddClick: () -> Unit,
    onBrewClick: (Int) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("BrewLab Journal", fontWeight = FontWeight.Bold)
                        if (state.pendingSyncCount > 0) {
                            Text(
                                text = "${state.pendingSyncCount} pending sync",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                },
                actions = {
                    TextButton(
                        onClick = onRefresh,
                        enabled = !state.isLoading,
                    ) {
                        Text("↻ Sync")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Text("+", style = MaterialTheme.typography.titleLarge)
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (state.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Offline / sync error banner (cached brews stay visible below)
            state.errorMessage?.let { message ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onRefresh) { Text("Retry") }
                        TextButton(onClick = onDismissError) { Text("✕") }
                    }
                }
            }

            NotificationPermissionBanner()
            // ── Filter chips ──────────────────────────────────────────────────
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filterOptions) { option ->
                    FilterChip(
                        selected = state.selectedMethodFilter == option,
                        onClick = { onFilterSelect(option) },
                        label = { Text(option) },
                    )
                }
            }

            // ── Brew log list ─────────────────────────────────────────────────
            if (state.visibleBrews.isEmpty()) {
                Text(
                    text = "No brews logged for ${state.selectedMethodFilter} yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.visibleBrews, key = { it.id }) { log ->
                        BrewLogCard(log = log, onClick = {onBrewClick(log.id)})
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Card
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun BrewLogCard(log: BrewLog, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        onClick = onClick,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // Header row: bean name + rating stars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = log.beanName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "★".repeat(log.rating) + "☆".repeat(5 - log.rating),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(Modifier.height(6.dp))

            // Method badges row
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LabelBadge(log.brewMethod)
                LabelBadge(log.roastLevel)
                LabelBadge(log.tasteProfile)
            }

            Spacer(Modifier.height(8.dp))

            // Brew details
            BrewDetailRow("Grinder", log.grinderModel)
            BrewDetailRow("Grind", "${log.grindClicks} clicks (${log.grindMicrons} µm)")
            BrewDetailRow("Dose", "${log.doseGrams} g")
            BrewDetailRow("Brew time", "${log.brewTimeSeconds} s")

            Spacer(Modifier.height(8.dp))

            // Sync status
            val (syncText, syncColor) = if (log.isSynced) {
                "✓ Synced" to MaterialTheme.colorScheme.tertiary
            } else {
                "⏳ Offline (Pending)" to MaterialTheme.colorScheme.error
            }
            Text(
                text = syncText,
                style = MaterialTheme.typography.labelSmall,
                color = syncColor,
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Small helpers
// ─────────────────────────────────────────────────────────────────────────────

/** A pill-shaped tonal label. */
@Composable
private fun LabelBadge(text: String) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

/** A single key → value detail row. */
@Composable
private fun BrewDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Preview
// ─────────────────────────────────────────────────────────────────────────────

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun BrewListScreenPreview() {
    BrewLabTheme {
        BrewListScreen(
            state = BrewUiState(brews = sampleBrewLogs),
            onFilterSelect = {},
            onRefresh = {},
            onDismissError = {},
            onAddClick = {},
            onBrewClick = {},
        )
    }
}

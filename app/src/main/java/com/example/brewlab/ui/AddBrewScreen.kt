package com.example.brewlab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.brewlab.data.sampleBeans
import com.example.brewlab.data.sampleGrinders
import com.example.brewlab.model.BrewLog
import com.example.brewlab.model.CoffeeBean
import com.example.brewlab.model.GrinderProfile
import com.example.brewlab.model.recommendGrindAdjustment
import com.example.brewlab.ui.theme.BrewLabTheme
import kotlinx.coroutines.delay

private val roastLevels = listOf("Light", "Medium", "Dark")
private val brewMethods = listOf("Moka Pot", "Espresso", "V60")
private val tasteOptions = listOf("Sour", "Balanced", "Bitter")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBrewScreen(
    beans: List<CoffeeBean>,
    grinders: List<GrinderProfile>,
    lastDoseForMethod: (String) -> Double?,
    onSaveBrew: (BrewLog) -> Unit,
    onCancel: () -> Unit,
    onSaveGrinder: (GrinderProfile) -> Unit,
) {
    // Process-death-safe form state
    var beanName by rememberSaveable { mutableStateOf("") }
    var roastLevel by rememberSaveable { mutableStateOf(roastLevels[1]) }
    var brewMethod by rememberSaveable { mutableStateOf(brewMethods[0]) }
    var selectedGrinderId by rememberSaveable { mutableIntStateOf(grinders.firstOrNull()?.id ?: 0) }
    var grindClicks by rememberSaveable { mutableIntStateOf(15) }
    var doseGramsText by rememberSaveable { mutableStateOf("") }
    var brewTimeText by rememberSaveable { mutableStateOf("") }
    var tasteProfile by rememberSaveable { mutableStateOf(tasteOptions[1]) }
    var rating by rememberSaveable { mutableIntStateOf(3) }

    // Dropdown open/closed state (ephemeral UI state)
    var beanMenuExpanded by remember { mutableStateOf(false) }
    var grinderMenuExpanded by remember { mutableStateOf(false) }
    var showAddGrinderDialog by rememberSaveable { mutableStateOf(false) }

    // Extraction stopwatch state
    var isTimerRunning by rememberSaveable { mutableStateOf(false) }
    var elapsedSeconds by rememberSaveable { mutableIntStateOf(0) }

    // Auto-fill dose on first open from the last brew of the default method
    LaunchedEffect(Unit) {
        if (doseGramsText.isEmpty()) {
            lastDoseForMethod(brewMethod)?.let { doseGramsText = it.toString() }
        }
    }

    // Tick stopwatch once per second while running
    LaunchedEffect(isTimerRunning) {
        while (isTimerRunning) {
            delay(1_000L)
            elapsedSeconds++
        }
    }

    val selectedGrinder = grinders.firstOrNull { it.id == selectedGrinderId } ?: grinders.firstOrNull()
    val micronsPerClick = selectedGrinder?.micronsPerClick ?: 33
    val grinderModelName = selectedGrinder?.modelName ?: "KINGrinder P2"
    val grindMicrons = grindClicks * micronsPerClick
    val matchingBeans = beans.filter { it.name.contains(beanName.trim(), ignoreCase = true) }

    val beanMenuOpen = beanMenuExpanded && matchingBeans.isNotEmpty()

    val canSave = beanName.isNotBlank() &&
            doseGramsText.toDoubleOrNull() != null &&
            brewTimeText.toIntOrNull() != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New Brew", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ── Searchable Coffee Bean Dropdown ───────────────────────────────
            SectionLabel("Coffee Bean")
            ExposedDropdownMenuBox(
                expanded = beanMenuExpanded,
                onExpandedChange = { beanMenuExpanded = it },
            ) {
                OutlinedTextField(
                    value = beanName,
                    onValueChange = {
                        beanName = it
                        beanMenuExpanded = true
                    },
                    placeholder = { Text("Search catalog or type a new bean") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = beanMenuOpen)
                    },
                    singleLine = true,
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = beanMenuOpen,
                    onDismissRequest = { beanMenuExpanded = false },
                ) {
                    matchingBeans.forEach { bean ->
                        DropdownMenuItem(
                            text = { Text("${bean.name} (${bean.roastLevel})") },
                            onClick = {
                                beanName = bean.name
                                roastLevel = bean.roastLevel
                                grindClicks = (bean.baselineMicrons / micronsPerClick).coerceAtLeast(1)
                                beanMenuExpanded = false
                            },
                        )
                    }
                }
            }

            // ── Roast level ───────────────────────────────────────────────────
            SectionLabel("Roast Level")
            ChipRow(options = roastLevels, selected = roastLevel) { roastLevel = it }

            // ── Brew method (auto-fills last dose for that method) ────────────
            SectionLabel("Brew Method")
            ChipRow(options = brewMethods, selected = brewMethod) { method ->
                brewMethod = method
                lastDoseForMethod(method)?.let { doseGramsText = it.toString() }
            }

            // ── Grinder Profile Dropdown ──────────────────────────────────────
            SectionLabel("Grinder Profile")
            ExposedDropdownMenuBox(
                expanded = grinderMenuExpanded,
                onExpandedChange = { grinderMenuExpanded = it },
            ) {
                OutlinedTextField(
                    value = "$grinderModelName ($micronsPerClick µm/click)",
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = grinderMenuExpanded)
                    },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = grinderMenuExpanded,
                    onDismissRequest = { grinderMenuExpanded = false },
                ) {
                    grinders.forEach { grinder ->
                        DropdownMenuItem(
                            text = { Text("${grinder.modelName} (${grinder.micronsPerClick} µm/click)") },
                            onClick = {
                                selectedGrinderId = grinder.id
                                grinderMenuExpanded = false
                            },
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("+ Add custom grinder") },
                        onClick = {
                            grinderMenuExpanded = false
                            showAddGrinderDialog = true
                        },
                    )
                }
            }

            // ── Grind clicks + normalized microns ─────────────────────────────
            SectionLabel("Grind Setting")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(onClick = { if (grindClicks > 1) grindClicks-- }) {
                    Text("−", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    text = "$grindClicks clicks ($grindMicrons µm)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                TextButton(onClick = { grindClicks++ }) {
                    Text("+", style = MaterialTheme.typography.titleLarge)
                }
            }

            // ── Dose ──────────────────────────────────────────────────────────
            SectionLabel("Dose (grams)")
            OutlinedTextField(
                value = doseGramsText,
                onValueChange = { doseGramsText = it },
                placeholder = { Text("e.g. 18.0") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )

            // ── Extraction Stopwatch + Brew Time ──────────────────────────────
            SectionLabel("Extraction Timer & Brew Time (seconds)")
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (isTimerRunning) {
                                    isTimerRunning = false
                                    brewTimeText = elapsedSeconds.toString()
                                } else {
                                    isTimerRunning = true
                                }
                            },
                        ) {
                            Text(if (isTimerRunning) "Stop" else "Start")
                        }
                        OutlinedButton(
                            onClick = {
                                isTimerRunning = false
                                elapsedSeconds = 0
                            },
                        ) {
                            Text("Reset")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = brewTimeText,
                onValueChange = { brewTimeText = it },
                placeholder = { Text("Populated when timer stops, or type seconds") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )

            // ── Taste profile ─────────────────────────────────────────────────
            SectionLabel("Taste Profile")
            ChipRow(options = tasteOptions, selected = tasteProfile) { tasteProfile = it }

            // ── Rating ────────────────────────────────────────────────────────
            SectionLabel("Rating")
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..5).forEach { star ->
                    TextButton(onClick = { rating = star }) {
                        Text(
                            text = if (star <= rating) "★" else "☆",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (star <= rating) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            // ── Live grind-adjustment card ────────────────────────────────────
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "☕ Grind Tip ($grinderModelName · $grindMicrons µm)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = recommendGrindAdjustment(grindClicks, tasteProfile),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }

            // ── Action buttons ────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onSaveBrew(
                            BrewLog(
                                id = 0,
                                beanName = beanName.trim(),
                                roastLevel = roastLevel,
                                brewMethod = brewMethod,
                                grindClicks = grindClicks,
                                doseGrams = doseGramsText.toDouble(),
                                brewTimeSeconds = brewTimeText.toInt(),
                                tasteProfile = tasteProfile,
                                rating = rating,
                                isSynced = false,
                                grinderModel = grinderModelName,
                                grindMicrons = grindMicrons,
                            )
                        )
                    },
                    enabled = canSave,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Save Brew")
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
    if (showAddGrinderDialog) {
        AddGrinderDialog(
            onDismiss = { showAddGrinderDialog = false },
            onConfirm = { newGrinder ->
                onSaveGrinder(newGrinder)
                showAddGrinderDialog = false
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ChipRow(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(option) },
                label = { Text(option) },
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AddBrewScreenPreview() {
    BrewLabTheme {
        AddBrewScreen(
            beans = sampleBeans,
            grinders = sampleGrinders,
            lastDoseForMethod = { 18.0 },
            onSaveBrew = {},
            onCancel = {},
            onSaveGrinder = {}
        )
    }
}
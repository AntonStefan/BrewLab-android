package com.example.brewlab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.brewlab.model.GrinderProfile

@Composable
fun AddGrinderDialog(
    onDismiss: () -> Unit,
    onConfirm: (GrinderProfile) -> Unit,
) {
    var modelName by rememberSaveable { mutableStateOf("") }
    var micronsPerClickText by rememberSaveable { mutableStateOf("") }

    val stepMicrons = micronsPerClickText.toIntOrNull()
    val canSave = modelName.isNotBlank() && stepMicrons != null && stepMicrons > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Grinder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text("Grinder Model") },
                    placeholder = { Text("e.g. 1Zpresso J-Ultra") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = micronsPerClickText,
                    onValueChange = { micronsPerClickText = it },
                    label = { Text("Microns per Click") },
                    placeholder = { Text("e.g. 8") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        GrinderProfile(
                            id = 0,
                            modelName = modelName.trim(),
                            micronsPerClick = stepMicrons ?: return@Button,
                            isSynced = false,
                        )
                    )
                },
                enabled = canSave,
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
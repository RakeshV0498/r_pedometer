package com.rpedometer.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Dialog with a numeric keyboard, so exact values can be typed. */
@Composable
fun NumberInputDialog(
    title: String, unit: String, initial: Int, range: IntRange,
    onDismiss: () -> Unit, onSave: (Int) -> Unit,
) {
    var text by remember { mutableStateOf(initial.toString()) }
    val value = text.toIntOrNull()
    val valid = value != null && value in range
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.ExtraBold) },
        text = {
            OutlinedTextField(
                text, { if (it.length <= 6 && it.all(Char::isDigit)) text = it },
                Modifier.fillMaxWidth().focusRequester(focus),
                singleLine = true, shape = RoundedCornerShape(16.dp),
                suffix = { Text(unit) },
                isError = !valid,
                supportingText = { Text(if (valid) " " else "Enter a value between ${range.first} and ${range.last}") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (valid) onSave(value!!) }),
            )
        },
        confirmButton = { TextButton({ onSave(value!!) }, enabled = valid) { Text("Save") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

/** Row with − / + shortcuts and a tappable value that opens a typing dialog. */
@Composable
fun NumberStepper(label: String, value: Int, unit: String, range: IntRange, onChange: (Int) -> Unit, step: Int = 1) {
    var editing by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
        StepButton("−") { onChange((value - step).coerceIn(range)) }
        Spacer(Modifier.width(6.dp))
        Row(
            Modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable { editing = true }.padding(horizontal = 14.dp, vertical = 9.dp).widthIn(min = 92.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("%,d".format(value), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Text(" $unit", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("  ✎", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.width(6.dp))
        StepButton("+") { onChange((value + step).coerceIn(range)) }
    }
    if (editing) NumberInputDialog(label, unit, value, range, { editing = false }) { onChange(it); editing = false }
}

@Composable
private fun StepButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClick = onClick),
        Alignment.Center,
    ) { Text(text, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
}

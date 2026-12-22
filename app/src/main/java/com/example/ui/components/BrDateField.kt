package com.example.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.util.BrazilianFormatters
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private object DateBrVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val trimmed = text.text.take(8)
        val out = buildString {
            for (i in trimmed.indices) {
                append(trimmed[i])
                if (i == 1 || i == 3) {
                    if (i < trimmed.lastIndex) append('/')
                }
            }
        }

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, trimmed.length)
                if (trimmed.length <= 2) return clamped
                if (trimmed.length <= 4) {
                    return if (clamped <= 2) clamped else clamped + 1
                }
                return when {
                    clamped <= 2 -> clamped
                    clamped <= 4 -> clamped + 1
                    else -> clamped + 2
                }
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, out.length)
                if (trimmed.length <= 2) return clamped
                if (trimmed.length <= 4) {
                    return when {
                        clamped <= 2 -> clamped
                        else -> (clamped - 1).coerceIn(0, trimmed.length)
                    }
                }
                return when {
                    clamped <= 2 -> clamped
                    clamped <= 5 -> (clamped - 1).coerceIn(0, trimmed.length)
                    else -> (clamped - 2).coerceIn(0, trimmed.length)
                }
            }
        }

        return TransformedText(AnnotatedString(out), offsetMapping)
    }
}

private fun formatDigitsToDateValue(digits: String): String {
    return if (digits.length == 8) {
        "${digits.substring(0, 2)}/${digits.substring(2, 4)}/${digits.substring(4, 8)}"
    } else {
        digits
    }
}

/**
 * Campo de data brasileiro com máscara automática DD/MM/AAAA (sem precisar digitar '/')
 * e botão de calendário Material 3 nativo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrDateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "DD/MM/AAAA",
    allowEmpty: Boolean = false,
    shapeRadiusDp: Int = 14,
    calendarButtonTestTag: String? = null
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val digits = remember(value) { value.filter(Char::isDigit).take(8) }

    OutlinedTextField(
        value = digits,
        onValueChange = { raw ->
            val clean = raw.filter(Char::isDigit).take(8)
            onValueChange(formatDigitsToDateValue(clean))
        },
        label = { Text(label, maxLines = 1) },
        placeholder = { Text(placeholder) },
        visualTransformation = DateBrVisualTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        shape = RoundedCornerShape(shapeRadiusDp.dp),
        trailingIcon = {
            IconButton(
                onClick = { showDatePicker = true },
                modifier = if (calendarButtonTestTag != null) Modifier.testTag(calendarButtonTestTag) else Modifier
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = "Abrir calendário para $label",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        modifier = modifier
    )

    if (showDatePicker) {
        val currentEpochDay = remember(value) {
            BrazilianFormatters.parseDateBrToEpochDay(value) ?: BrazilianFormatters.currentEpochDay()
        }
        val initialUtcMillis = remember(currentEpochDay) {
            LocalDate.ofEpochDay(currentEpochDay)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val pickedEpochDay = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                            onValueChange(BrazilianFormatters.formatDateBr(pickedEpochDay))
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("date_picker_confirm")
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                if (allowEmpty && value.isNotBlank()) {
                    TextButton(
                        onClick = {
                            onValueChange("")
                            showDatePicker = false
                        }
                    ) {
                        Text("Limpar")
                    }
                }
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

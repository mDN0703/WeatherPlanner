package com.example.weathertripplanner.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.logic.PackingChecklist
import com.example.weathertripplanner.domain.logic.PackingEntry
import com.example.weathertripplanner.ui.format.visuals

/** Жинау тізіміндегі пайдаланушының әрекеттері. */
class PackingActions(
    val onPackedChange: (entry: PackingEntry, isPacked: Boolean) -> Unit,
    val onAddItem: (name: String) -> Unit,
    val onRemoveItem: (itemId: Long) -> Unit,
)

/**
 * Сөмкеге салынатын заттар: жолды басса, белгі қойылады.
 * [hasForecast] false болса, ауа райы туралы кеңес әлі жоқ, бірақ өз заттарын қосуға болады.
 */
@Composable
fun PackingSection(checklist: PackingChecklist, hasForecast: Boolean, actions: PackingActions) {
    val entries = checklist.entries
    GroupedSection(
        title = stringResource(R.string.trip_packing_title),
        footer = when {
            entries.isEmpty() -> null
            checklist.isComplete -> stringResource(R.string.packing_complete)
            else -> stringResource(
                R.string.packing_progress,
                checklist.packedCount,
                entries.size,
            )
        },
    ) {
        if (hasForecast && entries.none { it is PackingEntry.Suggested }) {
            GroupedRow(title = stringResource(R.string.trip_packing_empty))
            RowDivider()
        }
        entries.forEach { entry ->
            PackingRow(entry, actions)
            // Сызық белгінің емес, мәтіннің тұсынан басталады.
            RowDivider(startIndent = 54.dp)
        }
        AddItemField(checklist, actions.onAddItem)
    }
}

@Composable
private fun PackingRow(entry: PackingEntry, actions: PackingActions) {
    val modifier = Modifier.toggleable(
        value = entry.isPacked,
        role = Role.Checkbox,
        onValueChange = { actions.onPackedChange(entry, it) },
    )
    val titleColor = if (entry.isPacked) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    when (entry) {
        is PackingEntry.Suggested -> GroupedRow(
            title = stringResource(entry.item.visuals.titleRes),
            subtitle = stringResource(entry.item.visuals.reasonRes),
            modifier = modifier,
            titleColor = titleColor,
            leading = { CheckCircle(entry.isPacked) },
            trailing = {
                Icon(
                    painter = painterResource(entry.item.visuals.iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
        )

        is PackingEntry.Own -> GroupedRow(
            title = entry.name,
            modifier = modifier,
            titleColor = titleColor,
            leading = { CheckCircle(entry.isPacked) },
            trailing = {
                IconButton(onClick = { actions.onRemoveItem(entry.id) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_clear),
                        contentDescription = stringResource(R.string.packing_remove, entry.name),
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }
}

/** Дөңгелек белгі. Күйін экран оқу құралына жолдың өзі айтады. */
@Composable
private fun CheckCircle(isChecked: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(24.dp)
            .then(
                if (isChecked) {
                    Modifier.background(colors.primary, CircleShape)
                } else {
                    Modifier.border(2.dp, colors.outline, CircleShape)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isChecked) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = colors.onPrimary,
            )
        }
    }
}

@Composable
private fun AddItemField(checklist: PackingChecklist, onAdd: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val isRepeated = checklist.hasOwn(text)
    val canAdd = text.isNotBlank() && !isRepeated
    val add = {
        if (canAdd) {
            onAdd(text)
            text = ""
        }
    }
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_add),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = colors.primary,
        )
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { add() }),
            decorationBox = { innerTextField ->
                Box {
                    if (text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.packing_add_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    innerTextField()
                }
            },
        )
        if (text.isNotBlank()) {
            TextButton(onClick = add, enabled = canAdd) {
                Text(stringResource(R.string.action_add))
            }
        }
    }
    if (isRepeated) {
        Text(
            text = stringResource(R.string.packing_repeated),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 54.dp, end = 16.dp, bottom = 10.dp),
        )
    }
}

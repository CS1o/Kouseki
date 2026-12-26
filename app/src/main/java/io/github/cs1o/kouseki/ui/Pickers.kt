package io.github.cs1o.kouseki.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.cs1o.kouseki.R
import io.github.cs1o.kouseki.settings.AccentColor
import io.github.cs1o.kouseki.settings.Language

/** Knopf mit der aktuellen Sprache, öffnet die Liste. null = Sprache des Systems. */
@Composable
fun LanguagePicker(selected: Language?, onSelect: (Language?) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val system = stringResource(R.string.language_system)

    OutlinedButton(onClick = { open = true }) { Text(selected?.label ?: system) }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = Color(0xFF15181D),
            title = { Text(stringResource(R.string.section_language)) },
            text = {
                LazyColumn {
                    items(listOf<Language?>(null) + Language.entries) { language ->
                        LanguageRow(language?.label ?: system, language == selected) {
                            open = false
                            if (language != selected) onSelect(language)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun LanguageRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(12.dp))
        Text(label, color = Color.White)
    }
}

/** Farbpunkte zum Antippen. */
@Composable
fun ColorPicker(selected: AccentColor, onSelect: (AccentColor) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (accent in AccentColor.entries) {
            val name = stringResource(accent.label)
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .selectable(selected = accent == selected, role = Role.RadioButton) { onSelect(accent) }
                    .semantics { contentDescription = name }
                    .then(if (accent == selected) Modifier.border(3.dp, Color.White, CircleShape) else Modifier)
                    .padding(8.dp)
                    .background(accent.color, CircleShape),
            )
        }
    }
}

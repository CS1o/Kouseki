package io.github.cs1o.kouseki.ui

import androidx.annotation.RawRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cs1o.kouseki.R

/** Lizenztexte der App und der mitgelieferten Bibliotheken. */
@Composable
fun LicensesScreen(onClose: () -> Unit) {
    val own = rememberParagraphs(R.raw.license_kouseki)
    val apache = rememberParagraphs(R.raw.license_apache)

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.licenses),
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = onClose) { Text(stringResource(R.string.back)) }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Heading(stringResource(R.string.app_name)) }
            items(own) { Paragraph(it) }
            item { Heading(stringResource(R.string.licenses_libraries)) }
            items(apache) { Paragraph(it) }
        }
    }
}

/** Absätze einzeln, damit nicht der ganze Text auf einmal gesetzt werden muss. */
@Composable
private fun rememberParagraphs(@RawRes id: Int): List<String> {
    val resources = LocalContext.current.resources
    return remember(id) {
        resources.openRawResource(id).bufferedReader().use { it.readText() }
            .split(Regex("\\n\\s*\\n"))
            .map { paragraph -> paragraph.lines().joinToString(" ") { it.trim() }.trim() }
            .filter { it.isNotEmpty() }
    }
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 12.dp),
    )
}

@Composable
private fun Paragraph(text: String) {
    Text(text, color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
}

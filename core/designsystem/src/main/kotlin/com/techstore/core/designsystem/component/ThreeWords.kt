package com.techstore.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreTheme

// Se dictan por teléfono: lo más grande que entre, sin partir la palabra
private val WordSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 42.sp)
private val WordLine = 1.25.em

/** Las palabras que comparan la tienda y el administrador (CU-08, FR-005). TalkBack las lee juntas. */
@Composable
fun ThreeWords(
    words: List<String>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .scrollIntoView(words)
            .semantics(mergeDescendants = true) {}
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.large)
            .padding(horizontal = Spacing.Xl, vertical = Spacing.Xl),
    ) {
        words.forEach { word ->
            Text(
                text = word,
                autoSize = WordSize,
                maxLines = 1,
                style = MaterialTheme.typography.displayLarge.copy(lineHeight = WordLine),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ThreeWordsPreview() {
    TechstoreTheme { ThreeWords(listOf("lluvia", "mesa", "faro")) }
}

package com.example.presentation.components

import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.grounding.DalilShareCardRenderer

@Composable
fun ShareDalilCardButton(
    badgeLabel: String,
    title: String,
    bodyText: String,
    reference: String,
    arabicQuote: String? = null,
    studyNote: String = "",
    testTag: String = "share_dalil_card_button",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    IconButton(
        onClick = {
            val ok = DalilShareCardRenderer.shareCard(
                context = context,
                badgeLabel = badgeLabel,
                title = title,
                bodyText = bodyText,
                reference = reference,
                arabicQuote = arabicQuote,
                studyNote = studyNote
            )
            if (!ok) {
                Toast.makeText(context, "Tidak dapat menyiapkan kartu untuk dibagikan.", Toast.LENGTH_SHORT).show()
            }
        },
        modifier = modifier.testTag(testTag)
    ) {
        Icon(
            imageVector = Icons.Default.Share,
            contentDescription = "Bagikan kartu dalil $title",
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

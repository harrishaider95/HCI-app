package com.examready.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.examready.app.ui.theme.ExamReadyColors
import java.net.URLEncoder

/**
 * "Still confused?" row: opens YouTube / Urdu lectures / Khan Academy / Google
 * searches for a topic. No API, no cost, works for every topic.
 */
@Composable
fun HelpLinks(topic: String, subject: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    fun open(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
    fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    Column(modifier = modifier.fillMaxWidth()) {
        Text("Still confused? Get help:", style = MaterialTheme.typography.labelMedium, color = ExamReadyColors.OnSurfaceVariant)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = { open("https://www.youtube.com/results?search_query=" + enc("$topic $subject FSc lecture")) },
                label = { Text("YouTube lecture") }
            )
            AssistChip(
                onClick = { open("https://www.youtube.com/results?search_query=" + enc("$topic $subject urdu lecture")) },
                label = { Text("Urdu lecture") }
            )
            AssistChip(
                onClick = { open("https://www.khanacademy.org/search?page_search_query=" + enc(topic)) },
                label = { Text("Khan Academy") }
            )
            AssistChip(
                onClick = { open("https://www.google.com/search?q=" + enc("$topic $subject explained notes")) },
                label = { Text("Read notes") }
            )
        }
    }
}

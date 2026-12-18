package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CreatorProfile
import com.example.ui.strings.AppStrings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CollaborateSheet(
    creator: CreatorProfile,
    strings: AppStrings,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSendPitch: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val defaultPitch = if (strings.isHindi) {
        "नमस्ते ${creator.name}! आपका कंटेंट बहुत पसंद आया — क्या हम ${creator.city} में एक कोलैब वीडियो बना सकते हैं?"
    } else {
        "Hi ${creator.name}! Loved your work in ${creator.city} — would love to collaborate on a reel or vlog!"
    }
    var pitchText by remember(creator.id) { mutableStateOf(defaultPitch) }

    val quickTemplates = remember(creator.city, strings.isHindi) {
        if (strings.isHindi) {
            listOf(
                "रील कोलैब आइडिया 🎬",
                "ब्रांड स्पॉन्सरशिप पूछताछ 💼",
                "${creator.city} क्रिएटर मीटअप 🤝"
            )
        } else {
            listOf(
                "Collab Reel Idea 🎬",
                "Local Brand Inquiry 💼",
                "${creator.city} Creator Meetup 🤝"
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CreatorAvatar(name = creator.name, photoData = creator.photoData, size = 52.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = creator.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${creator.areaName}, ${creator.city} (${creator.pinCode})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { shareCreatorProfile(context, creator) },
                    modifier = Modifier.testTag("share_creator_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share profile"
                    )
                }
            }

            if (!creator.contactHandle.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (strings.isHindi) {
                                "कोलैब हैंडल: ${creator.contactHandle}"
                            } else {
                                "Collab Handle: ${creator.contactHandle}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                copyToClipboard(context, creator.contactHandle)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy collab handle",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!creator.youtubeUrl.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { openExternalUrl(context, creator.youtubeUrl) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("YouTube")
                    }
                }
                if (!creator.instagramUrl.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { openExternalUrl(context, creator.instagramUrl) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Instagram")
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = if (strings.isHindi) "कोलैब संदेश लिखें" else "Send a Collaboration Pitch",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickTemplates.forEach { template ->
                    AssistChip(
                        onClick = {
                            pitchText = if (strings.isHindi) {
                                "नमस्ते ${creator.name}, $template के लिए संपर्क करना चाहता/चाहती हूँ! (${creator.city})"
                            } else {
                                "Hi ${creator.name}, reaching out regarding $template in ${creator.city}!"
                            }
                        },
                        label = { Text(template, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            OutlinedTextField(
                value = pitchText,
                onValueChange = { if (it.length <= 500) pitchText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("collab_pitch_input"),
                minLines = 3,
                maxLines = 5,
                label = {
                    Text(if (strings.isHindi) "आपका संदेश" else "Your Pitch Message")
                }
            )

            Button(
                onClick = {
                    copyToClipboard(context, pitchText, showToast = false)
                    onSendPitch(pitchText)
                },
                enabled = pitchText.trim().length >= 2 && !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("send_collab_pitch_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (strings.isHindi) "कॉपी करें और सेव करें" else "Copy & Save Collab Pitch",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}

fun openExternalUrl(context: Context, rawUrl: String?) {
    val clean = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return
    val normalized = if (clean.startsWith("http://") || clean.startsWith("https://")) {
        clean
    } else {
        "https://$clean"
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
    }.onFailure {
        Toast.makeText(context, "Could not open link", Toast.LENGTH_SHORT).show()
    }
}

fun copyToClipboard(context: Context, text: String, showToast: Boolean = true) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("CreatorKhoj", text))
    if (showToast) {
        Toast.makeText(context, "Copied: $text", Toast.LENGTH_SHORT).show()
    }
}

fun shareCreatorProfile(context: Context, creator: CreatorProfile) {
    val text = buildString {
        append("Check out ${creator.name} (${creator.category}) in ${creator.areaName}, ${creator.city} on CreatorKhoj!\n")
        creator.youtubeUrl?.let { append("YouTube: $it\n") }
        creator.instagramUrl?.let { append("Instagram: $it\n") }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text.trim())
    }
    context.startActivity(Intent.createChooser(intent, "Share Creator"))
}

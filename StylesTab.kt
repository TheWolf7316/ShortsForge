package com.shortsforge.app.ui

import android.app.Activity
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shortsforge.app.billing.SubscriptionManager
import com.shortsforge.app.model.AppSettings
import com.shortsforge.app.model.CaptionTextStyle
import com.shortsforge.app.model.ShortVisualStyle
import com.shortsforge.app.model.StyleCatalog
import com.shortsforge.app.model.TextAnimation

@Composable
fun StylesTab(
    settings: AppSettings,
    onSelectTextStyle: (String) -> Unit,
    onSelectShortStyle: (String) -> Unit,
    onSetProUnlocked: (Boolean) -> Unit,
    onToggleAutoSync: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var section by remember { mutableIntStateOf(0) } // 0 = Text Styles (20), 1 = Shorts Styles (30)
    var showPaywall by remember { mutableStateOf(false) }

    val billingManager = remember {
        SubscriptionManager(context) { unlocked ->
            onSetProUnlocked(unlocked)
        }
    }
    DisposableEffect(Unit) {
        billingManager.startConnection()
        onDispose { billingManager.endConnection() }
    }

    val selectedTextStyle = StyleCatalog.textStyles.firstOrNull { it.id == settings.selectedTextStyleId }
        ?: StyleCatalog.textStyles.first()

    Column(modifier = Modifier.fillMaxSize()) {
        // Subscription header banner
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (settings.isProUnlocked) {
                    Color(0xFF14532D).copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                }
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (settings.isProUnlocked) "ShortsForge Pro Active" else "Unlock All Pro Styles",
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (settings.isProUnlocked) {
                            "20 animated text styles & 30 Shorts styles unlocked"
                        } else {
                            "10 Free + 10 Pro Text • 10 Free + 20 Pro Shorts (${StyleCatalog.PRO_MONTHLY_PRICE_LABEL})"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!settings.isProUnlocked) {
                    Button(onClick = { showPaywall = true }) {
                        Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("$10/mo")
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Section switcher
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = section == 0,
                onClick = { section = 0 },
                label = { Text("Text Styles (20)") }
            )
            FilterChip(
                selected = section == 1,
                onClick = { section = 1 },
                label = { Text("Shorts Styles (30)") }
            )
        }

        Spacer(Modifier.height(10.dp))

        if (section == 0) {
            Card(
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Sync Fonts to Speech", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Highlights & animates each word synced to Speaker 1 / Speaker 2",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.autoSyncCaptions,
                        onCheckedChange = onToggleAutoSync
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            LiveAnimatedCaptionPreview(style = selectedTextStyle, autoSync = settings.autoSyncCaptions)
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(StyleCatalog.textStyles, key = { it.id }) { style ->
                    val locked = style.isPro && !settings.isProUnlocked
                    val selected = style.id == settings.selectedTextStyleId
                    TextStyleRow(
                        style = style,
                        selected = selected,
                        locked = locked,
                        onClick = {
                            if (locked) showPaywall = true else onSelectTextStyle(style.id)
                        }
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(StyleCatalog.shortStyles, key = { it.id }) { style ->
                    val locked = style.isPro && !settings.isProUnlocked
                    val selected = style.id == settings.selectedShortStyleId
                    ShortStyleRow(
                        style = style,
                        selected = selected,
                        locked = locked,
                        onClick = {
                            if (locked) showPaywall = true else onSelectShortStyle(style.id)
                        }
                    )
                }
            }
        }
    }

    if (showPaywall) {
        AlertDialog(
            onDismissRequest = { showPaywall = false },
            title = { Text("ShortsForge Pro — $10/month", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Upgrade to unlock our best viral retention styles:")
                    Text("• All 10 Pro animated caption styles (Hormozi Slam, Viral Impact Shake, Cyber Glitch, Neon Pulse & more)")
                    Text("• All 20 Pro Shorts visual styles (Viral Podcast Pro, Teal & Orange, Split-Screen Reaction, Esports Frame & more)")
                    Text("• Cancel anytime via Google Play Subscriptions")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val activity = context as? Activity
                        if (activity != null) {
                            billingManager.launchMonthlyProPurchase(activity)
                        }
                        showPaywall = false
                    }
                ) {
                    Text("Subscribe $10/mo")
                }
            },
            dismissButton = {
                Row {
                    OutlinedButton(
                        onClick = {
                            // Local preview unlock for testing before Play Store launch
                            onSetProUnlocked(true)
                            showPaywall = false
                        }
                    ) {
                        Text("Test Unlock")
                    }
                    TextButton(onClick = { showPaywall = false }) {
                        Text("Later")
                    }
                }
            }
        )
    }
}

@Composable
private fun LiveAnimatedCaptionPreview(style: CaptionTextStyle, autoSync: Boolean) {
    val transition = rememberInfiniteTransition(label = "caption_preview")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "phase"
    )

    val displayText = if (style.animation == TextAnimation.TYPEWRITER) {
        val len = ((style.previewSample.length * phase).toInt()).coerceIn(1, style.previewSample.length)
        style.previewSample.take(len)
    } else {
        style.previewSample
    }

    val scale = when (style.animation) {
        TextAnimation.POP_BOUNCE, TextAnimation.ZOOM_PUNCH, TextAnimation.WORD_SLAM, TextAnimation.BEAT_BOUNCE ->
            0.9f + phase * 0.24f
        TextAnimation.RUBBER_BAND -> 0.94f + phase * 0.16f
        else -> 1f
    }

    val offsetY = when (style.animation) {
        TextAnimation.SLIDE_UP, TextAnimation.ELASTIC_RISE -> (1f - phase) * 18f
        TextAnimation.SPRING_DROP -> -(1f - phase) * 18f
        TextAnimation.WAVE_FLOAT, TextAnimation.CINEMA_DRIFT -> (phase - 0.5f) * 10f
        else -> 0f
    }

    val offsetX = when (style.animation) {
        TextAnimation.SHAKE_IMPACT -> ((phase - 0.5f) * 14f)
        TextAnimation.WHIP_PAN -> (1f - phase) * 28f
        TextAnimation.GLITCH_FLICKER -> if (phase > 0.75f) 5f else -3f
        else -> 0f
    }

    val alphaVal = when (style.animation) {
        TextAnimation.FADE_SCALE, TextAnimation.STROBE_HIGHLIGHT, TextAnimation.NEON_PULSE -> 0.55f + phase * 0.45f
        else -> 1f
    }

    val rotationY = if (style.animation == TextAnimation.FLIP_REVEAL) (phase - 0.5f) * 35f else 0f

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0A0D14))
            .border(1.dp, Color(style.accentColorHex).copy(alpha = 0.6f), RoundedCornerShape(16.dp))
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (autoSync) {
                val words = remember(style.previewSample) {
                    style.previewSample.split(" ").filter { it.isNotBlank() }.ifEmpty { listOf("WATCH", "THIS") }
                }
                val activeIndex = ((phase * words.size).toInt()).coerceIn(0, words.lastIndex)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    words.forEachIndexed { idx, word ->
                        val isSpeaking = idx == activeIndex
                        Text(
                            text = word,
                            fontSize = if (isSpeaking) 26.sp else 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isSpeaking) Color(style.accentColorHex) else Color(style.primaryColorHex).copy(alpha = 0.55f),
                            modifier = Modifier
                                .alpha(if (isSpeaking) alphaVal else 0.7f)
                                .graphicsLayer {
                                    scaleX = if (isSpeaking) scale else 0.95f
                                    scaleY = if (isSpeaking) scale else 0.95f
                                    translationX = if (isSpeaking) offsetX else 0f
                                    translationY = if (isSpeaking) offsetY else 0f
                                    this.rotationY = if (isSpeaking) rotationY else 0f
                                }
                        )
                    }
                }
            } else {
                Text(
                    text = displayText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(style.primaryColorHex),
                    modifier = Modifier
                        .alpha(alphaVal)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX
                            translationY = offsetY
                            this.rotationY = rotationY
                        }
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "LIVE PREVIEW • ${style.name} (${style.animation.name})",
                style = MaterialTheme.typography.labelSmall,
                color = Color(style.accentColorHex)
            )
        }
    }
}

@Composable
private fun TextStyleRow(
    style: CaptionTextStyle,
    selected: Boolean,
    locked: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(
                if (selected) Modifier.border(
                    1.5.dp,
                    MaterialTheme.colorScheme.secondary,
                    RoundedCornerShape(12.dp)
                ) else Modifier
            ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(style.accentColorHex))
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(style.name, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Animation: ${style.animation.name.replace('_', ' ')}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            TierBadge(isPro = style.isPro, locked = locked, selected = selected)
        }
    }
}

@Composable
private fun ShortStyleRow(
    style: ShortVisualStyle,
    selected: Boolean,
    locked: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(
                if (selected) Modifier.border(
                    1.5.dp,
                    MaterialTheme.colorScheme.secondary,
                    RoundedCornerShape(12.dp)
                ) else Modifier
            ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(style.badgeColorHex))
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("${style.name} • ${style.category}", fontWeight = FontWeight.SemiBold)
                    Text(
                        style.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            TierBadge(isPro = style.isPro, locked = locked, selected = selected)
        }
    }
}

@Composable
private fun TierBadge(isPro: Boolean, locked: Boolean, selected: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (selected) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        if (locked) {
            Icon(
                Icons.Default.Lock,
                contentDescription = "Pro",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = if (isPro) "PRO" else "FREE",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (isPro) MaterialTheme.colorScheme.primary else Color(0xFF4ADE80)
        )
    }
}

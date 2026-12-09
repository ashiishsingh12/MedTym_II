package com.example.ui.screens

import android.text.format.DateFormat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.formatTime12h
import com.example.notifications.ActiveMedicineAlarm
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun GoogleMedicineAlarmScreen(
    alarm: ActiveMedicineAlarm,
    onMarkTaken: () -> Unit,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val liveClockText = remember(nowMillis, context) {
        DateFormat.getTimeFormat(context).format(Date(nowMillis))
    }
    val dateSubtitle = remember(nowMillis) {
        SimpleDateFormat("EEEE, d MMM", Locale.getDefault()).format(Date(nowMillis))
    }
    val scheduledTimeLabel = remember(alarm.hour, alarm.minute) {
        formatTime12h(alarm.hour, alarm.minute)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "alarm_pulse")
    val outerScale by infiniteTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.38f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_ring_scale"
    )
    val outerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_ring_alpha"
    )
    val iconBeatScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alarm_icon_beat"
    )

    val bgDarkTop = Color(0xFF09141A)
    val bgDarkBottom = Color(0xFF102A33)
    val accentTeal = Color(0xFF5EEAD4)
    val softTeal = Color(0xFF2DD4BF)
    val cardBg = Color(0xFF13262F)

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {}
            .background(
                Brush.verticalGradient(
                    colors = listOf(bgDarkTop, bgDarkBottom, bgDarkTop)
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .testTag("google_medicine_alarm_screen")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Top Alarm Badge & Big Digital Clock (Google Clock Style)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentTeal.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accentTeal.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Alarm,
                                contentDescription = null,
                                tint = accentTeal,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = when {
                                    alarm.isTestPreview -> "TEST ALARM • ${alarm.slot.displayName.uppercase()}"
                                    alarm.isSnooze -> "SNOOZED ALARM • ${alarm.slot.displayName.uppercase()}"
                                    else -> "MEDICINE ALARM • ${alarm.slot.displayName.uppercase()}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentTeal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = liveClockText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 54.sp,
                        letterSpacing = (-1).sp
                    ),
                    fontWeight = FontWeight.Light,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "$dateSubtitle • Scheduled $scheduledTimeLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
            }

            // 2. Pulsing Center Emblem + Medicine Card
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(118.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .scale(outerScale)
                            .alpha(outerAlpha)
                            .clip(CircleShape)
                            .background(softTeal)
                    )
                    Surface(
                        shape = CircleShape,
                        color = accentTeal.copy(alpha = 0.18f),
                        border = BorderStroke(2.dp, accentTeal.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .size(84.dp)
                            .scale(iconBeatScale)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Medication,
                                contentDescription = "Medicine Alarm",
                                tint = accentTeal,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, accentTeal.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = alarm.medicineName,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("alarm_medicine_name")
                        )

                        val detailText = listOfNotNull(
                            alarm.power.trim().takeIf { it.isNotEmpty() },
                            alarm.dosage.trim().takeIf { it.isNotEmpty() },
                            alarm.formLabel.trim().takeIf { it.isNotEmpty() }
                        ).joinToString(" • ")

                        if (detailText.isNotBlank()) {
                            Text(
                                text = detailText,
                                style = MaterialTheme.typography.titleMedium,
                                color = accentTeal,
                                textAlign = TextAlign.Center
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.08f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Restaurant,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = alarm.mealRelation.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }

                            if (!alarm.memberName.equals("Self", ignoreCase = true)) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accentTeal.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Person,
                                            contentDescription = null,
                                            tint = accentTeal,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "For ${alarm.memberName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = accentTeal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Google Clock–Style Swipe Pill + 1-Tap Controls
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                GoogleClockSwipePill(
                    accentTeal = accentTeal,
                    onSwipeLeftSnooze = onSnooze,
                    onSwipeRightTake = onMarkTaken
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onSnooze,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("alarm_snooze_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Snooze,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Snooze 10m", fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = onMarkTaken,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentTeal,
                            contentColor = Color(0xFF04221F)
                        ),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("alarm_take_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Take Dose", fontWeight = FontWeight.Bold)
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = Color.White.copy(alpha = 0.72f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("alarm_dismiss_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Dismiss")
                }
            }
        }
    }
}

@Composable
private fun GoogleClockSwipePill(
    accentTeal: Color,
    onSwipeLeftSnooze: () -> Unit,
    onSwipeRightTake: () -> Unit
) {
    val thumbSizeDp = 58.dp
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(70.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        val thumbSizePx = with(density) { thumbSizeDp.toPx() }
        val maxOffsetPx = ((constraints.maxWidth - thumbSizePx) / 2f).coerceAtLeast(1f)
        var rawOffsetX by remember { mutableFloatStateOf(0f) }
        val animatedOffsetX by animateFloatAsState(
            targetValue = rawOffsetX,
            animationSpec = spring(),
            label = "alarm_slider_thumb"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "‹ Snooze",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.75f)
            )
            Text(
                text = "Take ›",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = accentTeal.copy(alpha = 0.92f)
            )
        }

        Surface(
            shape = CircleShape,
            color = when {
                rawOffsetX > maxOffsetPx * 0.45f -> accentTeal
                rawOffsetX < -maxOffsetPx * 0.45f -> Color(0xFFFDE68A)
                else -> Color.White
            },
            shadowElevation = 6.dp,
            modifier = Modifier
                .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
                .size(thumbSizeDp)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        rawOffsetX = (rawOffsetX + delta).coerceIn(-maxOffsetPx, maxOffsetPx)
                    },
                    onDragStopped = {
                        when {
                            rawOffsetX >= maxOffsetPx * 0.65f -> onSwipeRightTake()
                            rawOffsetX <= -maxOffsetPx * 0.65f -> onSwipeLeftSnooze()
                        }
                        rawOffsetX = 0f
                    }
                )
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Alarm,
                    contentDescription = "Slide left to Snooze or right to Take Medicine",
                    tint = Color(0xFF0A191E),
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

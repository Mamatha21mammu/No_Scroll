package com.mamatha.noscrollai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.mamatha.noscrollai.ui.theme.NoScrollAITheme

class InterventionActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val distractedApp = intent.getStringExtra("distracted_app") ?: "App"

        setContent {
            NoScrollAITheme {
                InterventionScreen(
                    distractedApp = distractedApp,
                    onReturnToFocus = { finish() },
                    onTakeBreak = {
                        // Stop the monitoring service temporarily
                        finish()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterventionScreen(
    distractedApp: String,
    onReturnToFocus: () -> Unit,
    onTakeBreak: () -> Unit
) {
    var currentQuoteIndex by remember { mutableIntStateOf(0) }
    var breathingPhase by remember { mutableStateOf(BreathingPhase.INHALE) }
    var showBreathingExercise by remember { mutableStateOf(false) }

    // FIRE motivational quotes that hit the heart!
    val motivationalQuotes = listOf(
        "Your dreams are calling. Will you answer or keep scrolling?",
        "Champions are built in moments like this. Be a CHAMPION!",
        "Every second you waste is a gift to your competition. STOP GIVING!",
        "Your future millionaire self is watching. Don't disappoint them!",
        "Pressure makes diamonds. Scrolling makes... nothing. Choose diamonds!",
        "Winners do what losers won't. Losers scroll. Winners FOCUS!",
        "Stop the scroll, start the goal. Your time is NOW!",
        "Pain of discipline weighs ounces. Pain of regret weighs TONS!",
        "You didn't come this far to only come this far. PUSH THROUGH!",
        "Comfort zone is where dreams die. Break free and DOMINATE!",
        "Every scroll is a vote for mediocrity. Vote for GREATNESS instead!",
        "Your goals are tired of waiting. Give them the attention they deserve!",
        "Beast mode isn't activated by scrolling. Turn on the BEAST within!",
        "Stop consuming other people's success. Start creating YOUR empire!",
        "The world needs your greatness, not your scroll count. DELIVER!"
    )

    // Auto-cycle quotes every 4 seconds for more engagement
    LaunchedEffect(Unit) {
        while (true) {
            delay(4000)
            currentQuoteIndex = (currentQuoteIndex + 1) % motivationalQuotes.size
        }
    }

    // Breathing animation
    LaunchedEffect(showBreathingExercise) {
        if (showBreathingExercise) {
            while (showBreathingExercise) {
                breathingPhase = BreathingPhase.INHALE
                delay(4000) // 4 seconds inhale
                breathingPhase = BreathingPhase.HOLD
                delay(2000) // 2 seconds hold
                breathingPhase = BreathingPhase.EXHALE
                delay(4000) // 4 seconds exhale
                delay(1000) // 1 second pause
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "background")
    val animatedGradient by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "gradient"
    )

    // More vibrant gradient background
    val backgroundBrush = Brush.radialGradient(
        colors = listOf(
            Color(0xFF667eea).copy(alpha = 0.9f + animatedGradient * 0.1f),
            Color(0xFF764ba2).copy(alpha = 0.8f + animatedGradient * 0.2f),
            Color(0xFFf093fb).copy(alpha = 0.7f + animatedGradient * 0.2f),
            Color(0xFF2D3748)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            // Pulsing Alert Icon with better animation
            val scale by animateFloatAsState(
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1000, easing = EaseInOutCubic),
                    repeatMode = RepeatMode.Reverse
                ), label = "icon_scale"
            )

            Box(
                modifier = Modifier
                    .size(140.dp)
                    .background(
                        Color.White.copy(alpha = 0.25f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Psychology,
                    contentDescription = "Focus",
                    tint = Color.White,
                    modifier = Modifier
                        .size(70.dp)
                        .scale(0.8f + scale * 0.2f)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Main Message with NoScroll AI branding
            Text(
                text = "NoScroll AI",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center
            )

            Text(
                text = "Stop the Scroll, Start the Goal",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Focus Break Needed!",
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "You've been using $distractedApp for over 3 minutes during your focus session.",
                fontSize = 18.sp,
                color = Color.White.copy(alpha = 0.95f),
                textAlign = TextAlign.Center,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Enhanced Motivational Quote Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Filled.FormatQuote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(36.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    AnimatedContent(
                        targetState = motivationalQuotes[currentQuoteIndex],
                        transitionSpec = {
                            slideInVertically { height -> height } + fadeIn() togetherWith
                                    slideOutVertically { height -> -height } + fadeOut()
                        }, label = "quote_animation"
                    ) { quote ->
                        Text(
                            text = quote,
                            fontSize = 18.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 26.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Enhanced Breathing Exercise Toggle
            if (!showBreathingExercise) {
                Button(
                    onClick = { showBreathingExercise = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.2f)
                    ),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(2.dp, Color.White.copy(alpha = 0.8f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Filled.Air,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = Color.White
                        )
                        Text(
                            "Start Breathing Exercise",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            } else {
                BreathingExerciseComponent(
                    breathingPhase = breathingPhase,
                    onStop = { showBreathingExercise = false }
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Enhanced Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Take a Break Button
                Button(
                    onClick = onTakeBreak,
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.15f)
                    ),
                    border = BorderStroke(2.dp, Color.White.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Filled.Coffee,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Take a Break",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }

                // Return to Focus Button (Primary CTA)
                Button(
                    onClick = onReturnToFocus,
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF2D3748)
                    ),
                    shape = RoundedCornerShape(20.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Filled.Adjust,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = Color(0xFF667eea)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Return to Focus",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2D3748)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Small motivation text
            Text(
                text = "Your future self will thank you for this choice!",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
        }
    }
}

enum class BreathingPhase {
    INHALE, HOLD, EXHALE
}

@Composable
fun BreathingExerciseComponent(
    breathingPhase: BreathingPhase,
    onStop: () -> Unit
) {
    val circleSize by animateFloatAsState(
        targetValue = when (breathingPhase) {
            BreathingPhase.INHALE -> 1.3f
            BreathingPhase.HOLD -> 1.3f
            BreathingPhase.EXHALE -> 0.7f
        },
        animationSpec = tween(
            durationMillis = when (breathingPhase) {
                BreathingPhase.INHALE -> 4000
                BreathingPhase.HOLD -> 2000
                BreathingPhase.EXHALE -> 4000
            },
            easing = LinearEasing
        ), label = "breathing_animation"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .background(
                    Color.White.copy(alpha = 0.3f),
                    CircleShape
                )
                .graphicsLayer(
                    scaleX = circleSize,
                    scaleY = circleSize
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = when (breathingPhase) {
                    BreathingPhase.INHALE -> "Breathe In"
                    BreathingPhase.HOLD -> "Hold"
                    BreathingPhase.EXHALE -> "Breathe Out"
                },
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        TextButton(
            onClick = onStop,
            colors = ButtonDefaults.textButtonColors(
                contentColor = Color.White.copy(alpha = 0.9f)
            )
        ) {
            Text(
                "Stop Exercise",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
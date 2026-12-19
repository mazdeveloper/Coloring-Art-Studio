package com.aistudio.mazcoloringworld.kxmpzq.features.store

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aistudio.mazcoloringworld.kxmpzq.R
import com.aistudio.mazcoloringworld.kxmpzq.core.theme.SkyBlue
import kotlin.random.Random

data class ParentGateChallenge(
    val firstFactor: Int,
    val secondFactor: Int
) {
    val expectedAnswer: Int
        get() = firstFactor * secondFactor
}

fun generateParentGateChallenge(random: Random = Random.Default): ParentGateChallenge {
    val first = random.nextInt(11, 20)   // 11..19
    val second = random.nextInt(4, 10)   // 4..9
    return ParentGateChallenge(firstFactor = first, secondFactor = second)
}

@Composable
fun ParentalGateDialog(
    onPassed: () -> Unit,
    onDismiss: () -> Unit,
    challengeKey: Any = remember { Any() },
    challengeOverride: ParentGateChallenge? = null
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false)
    ) {
        ParentalGateContent(
            onPassed = onPassed,
            onDismiss = onDismiss,
            challengeKey = challengeKey,
            challengeOverride = challengeOverride
        )
    }
}

/**
 * Full-screen scrim modal overlay hosted directly inside the parent Box tree so it works
 * identically across compact landscape phones, large tablets, and Compose/Robolectric UI tests.
 */
@Composable
fun ParentalGateModalOverlay(
    onPassed: () -> Unit,
    onDismiss: () -> Unit,
    challengeKey: Any = remember { Any() },
    challengeOverride: ParentGateChallenge? = null
) {
    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .pointerInput(Unit) { detectTapGestures {} }
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        ParentalGateContent(
            onPassed = onPassed,
            onDismiss = onDismiss,
            challengeKey = challengeKey,
            challengeOverride = challengeOverride,
            modifier = Modifier.widthIn(max = 460.dp)
        )
    }
}

@Composable
fun ParentalGateContent(
    onPassed: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    challengeKey: Any = Unit,
    challengeOverride: ParentGateChallenge? = null
) {
    val challenge = remember(challengeKey, challengeOverride) {
        challengeOverride ?: generateParentGateChallenge()
    }
    var answerText by remember(challengeKey, challenge) { mutableStateOf("") }
    var showError by remember(challengeKey, challenge) { mutableStateOf(false) }

    Surface(
        modifier = modifier.testTag("parent_gate_dialog"),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 12.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = SkyBlue,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.parent_gate_title),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.parent_gate_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(
                    R.string.parent_gate_question,
                    challenge.firstFactor,
                    challenge.secondFactor
                ),
                style = MaterialTheme.typography.headlineLarge,
                color = SkyBlue,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("parent_gate_question")
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = answerText,
                onValueChange = {
                    answerText = it.filter { ch -> ch.isDigit() }.take(4)
                    showError = false
                },
                label = { Text(stringResource(R.string.parent_gate_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = showError,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("parent_gate_input")
            )
            if (showError) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.parent_gate_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("parent_gate_error_text")
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("parent_gate_cancel")
                ) {
                    Text(stringResource(R.string.parent_gate_cancel))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                    onClick = {
                        if (answerText.trim().toIntOrNull() == challenge.expectedAnswer) {
                            onPassed()
                        } else {
                            showError = true
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("parent_gate_submit")
                ) {
                    Text(stringResource(R.string.parent_gate_continue))
                }
            }
        }
    }
}

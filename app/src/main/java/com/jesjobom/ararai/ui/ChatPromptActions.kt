package com.jesjobom.ararai.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.jesjobom.ararai.R

internal enum class PromptTarget(val label: Int, val reference: Int) {
    Text(R.string.chat_prompt_target_text, R.string.chat_prompt_reference_text),
    Image(R.string.chat_attachment_image, R.string.chat_prompt_reference_image),
    Audio(R.string.chat_attachment_audio, R.string.chat_prompt_reference_audio),
}

internal enum class PromptAction(val label: Int, val instruction: Int) {
    Summarize(R.string.chat_prompt_summarize, R.string.chat_prompt_summarize_instruction),
    Explain(R.string.chat_prompt_explain, R.string.chat_prompt_explain_instruction),
    Translate(R.string.chat_prompt_translate, R.string.chat_prompt_translate_instruction),
    Describe(R.string.chat_prompt_describe_image, R.string.chat_prompt_describe_instruction),
    Transcribe(R.string.chat_prompt_transcribe_audio, R.string.chat_prompt_transcribe_instruction),
}

internal fun promptTargets(text: String, hasImage: Boolean, hasAudio: Boolean): List<PromptTarget> = buildList {
    if (text.isNotBlank()) add(PromptTarget.Text)
    if (hasImage) add(PromptTarget.Image)
    if (hasAudio) add(PromptTarget.Audio)
}

internal fun PromptTarget.actions(): List<PromptAction> = buildList {
    addAll(listOf(PromptAction.Summarize, PromptAction.Explain, PromptAction.Translate))
    when (this@actions) {
        PromptTarget.Text -> Unit
        PromptTarget.Image -> add(PromptAction.Describe)
        PromptTarget.Audio -> add(PromptAction.Transcribe)
    }
}

internal fun preparePrompt(instruction: String, draft: String): String {
    val original = draft.takeUnless(String::isBlank) ?: return instruction
    return "$instruction\n\n$original"
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun ChatSendButton(
    prompt: String,
    targets: List<PromptTarget>,
    enabled: Boolean,
    onSubmit: () -> Unit,
    onPromptChanged: (String) -> Unit,
) {
    var expanded by remember(targets, enabled) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val menuLabel = stringResource(R.string.chat_prompt_actions)
    Box {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (enabled) colors.primary else colors.onSurface.copy(alpha = 0.12f))
                .combinedClickable(
                    enabled = enabled,
                    role = Role.Button,
                    onLongClickLabel = menuLabel,
                    onLongClick = if (targets.isEmpty()) null else ({ expanded = true }),
                    onClick = onSubmit,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = stringResource(R.string.action_send),
                tint = if (enabled) colors.onPrimary else colors.onSurface.copy(alpha = 0.38f),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            targets.forEach { target ->
                target.actions().forEach { action ->
                    PromptActionItem(action, target, disambiguate = targets.size > 1) { instruction ->
                        expanded = false
                        onPromptChanged(preparePrompt(instruction, prompt))
                    }
                }
            }
        }
    }
}

@Composable
private fun PromptActionItem(
    action: PromptAction,
    target: PromptTarget,
    disambiguate: Boolean,
    onSelect: (String) -> Unit,
) {
    val label = stringResource(action.label)
    val targetLabel = stringResource(target.label)
    val reference = stringResource(target.reference)
    val instruction = stringResource(action.instruction, reference)
    val displayLabel = if (disambiguate) {
        stringResource(R.string.chat_prompt_action_with_target, label, targetLabel)
    } else {
        label
    }
    DropdownMenuItem(text = { Text(displayLabel) }, onClick = { onSelect(instruction) })
}

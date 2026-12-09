package com.example.ime.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StayCurrentPortrait
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiToneStyle
import com.example.data.AppLanguage
import com.example.data.ClipboardEntry
import com.example.data.OneHandedMode
import com.example.ime.AiGrammarUiState
import com.example.ime.AiToneUiState
import com.example.ime.AiTranslationUiState
import com.example.ime.EmojiCatalog
import com.example.ime.KeyboardMode
import com.example.ime.KeyboardUiState
import com.example.ime.VoiceState
import com.example.ime.nlp.SuggestionItem
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.KeyboardThemePalette
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RowScope.LetterKey(
  label: String,
  hint: String?,
  hasAccents: Boolean,
  palette: KeyboardThemePalette,
  keyHeight: Dp,
  showBorders: Boolean,
  weight: Float = 1f,
  onTap: () -> Unit,
  onLongPress: (() -> Unit)? = null,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val shape = RoundedCornerShape(8.dp)
  val scope = rememberCoroutineScope()

  Box(
    modifier = Modifier
      .weight(weight)
      .height(keyHeight)
      .padding(horizontal = 2.5.dp, vertical = 3.5.dp)
      .clip(shape)
      .background(if (isPressed) Color.Transparent else palette.keyBottomShadow)
      .padding(bottom = if (isPressed) 0.dp else 1.5.dp)
      .clip(shape)
      .background(if (isPressed) palette.keyPressedBackground else palette.keyBackground)
      .then(
        if (showBorders) Modifier.border(0.65.dp, palette.keyBorder, shape) else Modifier
      )
      .pointerTapAndLongPress(
        interactionSource = interactionSource,
        scope = scope,
        onTap = onTap,
        onLongPress = onLongPress,
      )
      .testTag("key_$label"),
    contentAlignment = Alignment.Center,
  ) {
    if (hint != null) {
      Text(
        text = hint,
        color = palette.keyHintText,
        fontSize = 9.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = BodyFontFamily,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(top = 2.dp, end = 4.dp),
      )
    } else if (hasAccents) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(top = 4.dp, end = 4.dp)
          .size(3.dp)
          .clip(CircleShape)
          .background(palette.keyHintText.copy(alpha = 0.55f))
      )
    }
    Text(
      text = label,
      color = palette.keyText,
      fontSize = 19.sp,
      fontWeight = FontWeight.Medium,
      fontFamily = BodyFontFamily,
    )
  }
}

@Composable
fun RowScope.ActionKey(
  palette: KeyboardThemePalette,
  keyHeight: Dp,
  showBorders: Boolean,
  weight: Float = 1.3f,
  isHighlighted: Boolean = false,
  useAccentFill: Boolean = false,
  testTag: String,
  onClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
  content: @Composable () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val shape = RoundedCornerShape(8.dp)
  val scope = rememberCoroutineScope()

  val faceColor = when {
    useAccentFill -> if (isPressed) palette.accentColor.copy(alpha = 0.85f) else palette.accentColor
    isHighlighted -> palette.suggestionHighlightBg
    isPressed -> palette.specialKeyPressedBackground
    else -> palette.specialKeyBackground
  }

  Box(
    modifier = Modifier
      .weight(weight)
      .height(keyHeight)
      .padding(horizontal = 2.5.dp, vertical = 3.5.dp)
      .clip(shape)
      .background(if (isPressed || useAccentFill) Color.Transparent else palette.keyBottomShadow)
      .padding(bottom = if (isPressed) 0.dp else 1.5.dp)
      .clip(shape)
      .background(faceColor)
      .then(
        if (showBorders && !useAccentFill) Modifier.border(0.65.dp, palette.keyBorder, shape) else Modifier
      )
      .pointerTapAndLongPress(
        interactionSource = interactionSource,
        scope = scope,
        onTap = onClick,
        onLongPress = onLongClick,
      )
      .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    content()
  }
}

@Composable
fun RowScope.SpacebarKey(
  palette: KeyboardThemePalette,
  keyHeight: Dp,
  showBorders: Boolean,
  weight: Float = 4.2f,
  spaceLabel: String,
  cursorControlHint: String,
  cursorControlEnabled: Boolean,
  onTap: () -> Unit,
  onLongClick: () -> Unit,
  onCursorStep: (Int) -> Unit,
  onCursorDragChanged: (Boolean) -> Unit,
) {
  var isPressed by remember { mutableStateOf(false) }
  var isDraggingCursor by remember { mutableStateOf(false) }
  val shape = RoundedCornerShape(8.dp)
  val scope = rememberCoroutineScope()

  val faceColor = when {
    isDraggingCursor -> palette.suggestionHighlightBg
    isPressed -> palette.specialKeyPressedBackground
    else -> palette.keyBackground
  }

  Box(
    modifier = Modifier
      .weight(weight)
      .height(keyHeight)
      .padding(horizontal = 2.5.dp, vertical = 3.5.dp)
      .clip(shape)
      .background(if (isPressed) Color.Transparent else palette.keyBottomShadow)
      .padding(bottom = if (isPressed) 0.dp else 1.5.dp)
      .clip(shape)
      .background(faceColor)
      .then(
        if (showBorders) {
          Modifier.border(
            width = if (isDraggingCursor) 1.dp else 0.65.dp,
            color = if (isDraggingCursor) palette.accentColor else palette.keyBorder,
            shape = shape,
          )
        } else Modifier
      )
      .pointerInput(cursorControlEnabled, onTap, onLongClick, onCursorStep) {
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          isPressed = true
          var longPressed = false
          var dragActivated = false
          var anchorX = down.position.x
          val stepPx = 16.dp.toPx().coerceAtLeast(12f)
          val touchSlop = viewConfiguration.touchSlop

          val longPressJob = scope.launch {
            delay(420)
            if (!dragActivated) {
              longPressed = true
              onLongClick()
            }
          }

          var releasedNormally = false
          while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id }
              ?: event.changes.firstOrNull()
              ?: break

            if (!change.pressed) {
              releasedNormally = !change.isConsumed
              break
            }

            if (cursorControlEnabled) {
              val dxFromDown = change.position.x - down.position.x
              if (!dragActivated && abs(dxFromDown) > touchSlop) {
                dragActivated = true
                longPressJob.cancel()
                anchorX = change.position.x
                isDraggingCursor = true
                onCursorDragChanged(true)
              }
              if (dragActivated) {
                var delta = change.position.x - anchorX
                while (delta >= stepPx) {
                  onCursorStep(1)
                  anchorX += stepPx
                  delta = change.position.x - anchorX
                }
                while (delta <= -stepPx) {
                  onCursorStep(-1)
                  anchorX -= stepPx
                  delta = change.position.x - anchorX
                }
                change.consume()
              }
            }
          }

          longPressJob.cancel()
          isPressed = false
          if (dragActivated) {
            isDraggingCursor = false
            onCursorDragChanged(false)
          } else if (releasedNormally && !longPressed) {
            onTap()
          }
          down.consume()
        }
      }
      .testTag("key_space"),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = if (isDraggingCursor) cursorControlHint else spaceLabel,
      color = if (isDraggingCursor) palette.accentColor else palette.keyHintText,
      fontSize = if (isDraggingCursor) 12.sp else 11.sp,
      fontWeight = if (isDraggingCursor) FontWeight.SemiBold else FontWeight.Normal,
      fontFamily = BodyFontFamily,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun RowScope.RepeatableBackspaceKey(
  palette: KeyboardThemePalette,
  keyHeight: Dp,
  showBorders: Boolean,
  weight: Float = 1.45f,
  onBackspace: () -> Unit,
  onSwipeDeleteWord: (() -> Unit)? = null,
) {
  var isPressed by remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()
  val shape = RoundedCornerShape(8.dp)

  Box(
    modifier = Modifier
      .weight(weight)
      .height(keyHeight)
      .padding(horizontal = 2.5.dp, vertical = 3.5.dp)
      .clip(shape)
      .background(if (isPressed) Color.Transparent else palette.keyBottomShadow)
      .padding(bottom = if (isPressed) 0.dp else 1.5.dp)
      .clip(shape)
      .background(if (isPressed) palette.specialKeyPressedBackground else palette.specialKeyBackground)
      .then(
        if (showBorders) Modifier.border(0.65.dp, palette.keyBorder, shape) else Modifier
      )
      .pointerInputRepeat(
        onPressChanged = { isPressed = it },
        onTrigger = onBackspace,
        onSwipeLeft = onSwipeDeleteWord,
        scope = scope,
      )
      .testTag("key_backspace"),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = Icons.AutoMirrored.Filled.Backspace,
      contentDescription = "Apagar",
      tint = palette.keyText,
      modifier = Modifier.size(19.dp),
    )
  }
}

private fun Modifier.pointerTapAndLongPress(
  interactionSource: MutableInteractionSource,
  scope: kotlinx.coroutines.CoroutineScope,
  onTap: () -> Unit,
  onLongPress: (() -> Unit)?,
): Modifier = this.pointerInput(onTap, onLongPress) {
  awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)
    val press = PressInteraction.Press(down.position)
    scope.launch { interactionSource.emit(press) }
    var longPressed = false
    val job = scope.launch {
      if (onLongPress != null) {
        delay(380)
        longPressed = true
        onLongPress()
      }
    }
    val up = waitForUpOrCancellation()
    job.cancel()
    if (up != null) {
      scope.launch { interactionSource.emit(PressInteraction.Release(press)) }
      if (!longPressed) {
        onTap()
      }
    } else {
      scope.launch { interactionSource.emit(PressInteraction.Cancel(press)) }
    }
    down.consume()
  }
}

private fun Modifier.pointerInputRepeat(
  onPressChanged: (Boolean) -> Unit,
  onTrigger: () -> Unit,
  onSwipeLeft: (() -> Unit)? = null,
  scope: kotlinx.coroutines.CoroutineScope,
): Modifier = this.pointerInput(onTrigger, onSwipeLeft) {
  awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)
    onPressChanged(true)
    onTrigger()
    var swipedWord = false
    val repeatJob = scope.launch {
      delay(360)
      while (!swipedWord) {
        onTrigger()
        delay(65)
      }
    }
    val swipeThresholdPx = 38.dp.toPx()
    while (true) {
      val event = awaitPointerEvent()
      val change = event.changes.firstOrNull { it.id == down.id } ?: break
      if (!change.pressed) break
      if (!swipedWord && onSwipeLeft != null && (change.position.x - down.position.x) < -swipeThresholdPx) {
        swipedWord = true
        repeatJob.cancel()
        onSwipeLeft()
        change.consume()
      }
    }
    repeatJob.cancel()
    onPressChanged(false)
  }
}

@Composable
fun IntelligenceToolbar(
  uiState: KeyboardUiState,
  palette: KeyboardThemePalette,
  voiceEnabled: Boolean,
  aiGrammarEnabled: Boolean,
  aiToneRewriteEnabled: Boolean,
  translationEnabled: Boolean,
  clipboardEnabled: Boolean,
  oneHandedMode: OneHandedMode,
  translationTargetLanguage: AppLanguage,
  appLanguage: AppLanguage,
  wordSuggestionsEnabled: Boolean,
  onSuggestionTap: (SuggestionItem) -> Unit,
  onApplyGrammar: () -> Unit,
  onDismissGrammar: () -> Unit,
  onAiFixTap: () -> Unit,
  onApplyAiCorrection: () -> Unit,
  onDismissAiCorrection: () -> Unit,
  onToneTap: () -> Unit,
  onSelectToneStyle: (AiToneStyle) -> Unit,
  onApplyToneRewrite: () -> Unit,
  onDismissToneRewrite: () -> Unit,
  onTranslateTap: () -> Unit,
  onSelectTranslationTarget: (AppLanguage) -> Unit,
  onApplyTranslation: () -> Unit,
  onDismissTranslation: () -> Unit,
  onClipboardTap: () -> Unit,
  onToggleOneHandedTap: () -> Unit,
  onUndoAutoCorrect: () -> Unit,
  onMicTap: () -> Unit,
  onStopVoiceTap: () -> Unit,
  onCancelVoiceTap: () -> Unit,
  onGrantMicPermissionTap: () -> Unit,
  onDismissVoiceError: () -> Unit,
  onOpenSettingsTap: () -> Unit,
  onSwitchKeyboardTap: () -> Unit,
) {
  val strings = remember(appLanguage) { stringsFor(appLanguage) }
  var showMoreTools by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(palette.toolbarBackground)
  ) {
    when (val voice = uiState.voiceState) {
      is VoiceState.Listening -> {
        VoiceListeningBar(
          voice = voice,
          palette = palette,
          strings = strings,
          onStop = onStopVoiceTap,
          onCancel = onCancelVoiceTap,
        )
      }
      is VoiceState.NeedsPermission -> {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = strings.imeMicPermissionBanner,
            color = palette.keyText,
            fontSize = 12.sp,
            fontFamily = BodyFontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Spacer(Modifier.width(8.dp))
          Surface(
            color = palette.accentColor,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .clickable(onClick = onGrantMicPermissionTap)
              .testTag("grant_mic_button"),
          ) {
            Text(
              text = strings.imeAllowBtn,
              color = palette.onAccentColor,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
          IconButton(onClick = onDismissVoiceError, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = palette.keyHintText, modifier = Modifier.size(16.dp))
          }
        }
      }
      is VoiceState.Error -> {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = voice.message,
            color = palette.keyHintText,
            fontSize = 12.sp,
            fontFamily = BodyFontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = onDismissVoiceError, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = palette.keyHintText, modifier = Modifier.size(16.dp))
          }
        }
      }
      VoiceState.Idle -> {
        // AI Tone Rewrite bar
        AnimatedVisibility(
          visible = uiState.aiToneState !is AiToneUiState.Idle,
          enter = fadeIn(tween(150)),
          exit = fadeOut(tween(120)),
        ) {
          ToneRewriteBar(
            state = uiState.aiToneState,
            palette = palette,
            strings = strings,
            onSelectTone = onSelectToneStyle,
            onApply = onApplyToneRewrite,
            onDismiss = onDismissToneRewrite,
          )
        }

        // AI Translation bar
        AnimatedVisibility(
          visible = uiState.translationState !is AiTranslationUiState.Idle && uiState.aiToneState is AiToneUiState.Idle,
          enter = fadeIn(tween(150)),
          exit = fadeOut(tween(120)),
        ) {
          TranslationBar(
            state = uiState.translationState,
            selectedTarget = translationTargetLanguage,
            palette = palette,
            strings = strings,
            onSelectTarget = onSelectTranslationTarget,
            onApply = onApplyTranslation,
            onDismiss = onDismissTranslation,
          )
        }

        // AI Grammar correction bar (Loading / Ready / Error)
        AnimatedVisibility(
          visible = uiState.aiGrammarState !is AiGrammarUiState.Idle &&
            uiState.translationState is AiTranslationUiState.Idle &&
            uiState.aiToneState is AiToneUiState.Idle,
          enter = fadeIn(tween(150)),
          exit = fadeOut(tween(120)),
        ) {
          AiGrammarBar(
            state = uiState.aiGrammarState,
            palette = palette,
            strings = strings,
            onApply = onApplyAiCorrection,
            onRetry = onAiFixTap,
            onDismiss = onDismissAiCorrection,
          )
        }

        // Local Grammar banner if active (and AI/Translation/Tone bars aren't open)
        AnimatedVisibility(
          visible = uiState.grammarIssue != null &&
            uiState.aiGrammarState is AiGrammarUiState.Idle &&
            uiState.translationState is AiTranslationUiState.Idle &&
            uiState.aiToneState is AiToneUiState.Idle,
          enter = fadeIn(tween(150)),
          exit = fadeOut(tween(120)),
        ) {
          val issue = uiState.grammarIssue
          if (issue != null) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .background(palette.grammarBannerBg)
                .clickable(onClick = onApplyGrammar)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("grammar_banner"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Correção gramatical",
                tint = palette.grammarAccent,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = issue.replacementPhrase,
                  color = palette.keyText,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = issue.reason,
                  color = palette.keyHintText,
                  fontSize = 10.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              IconButton(
                onClick = onDismissGrammar,
                modifier = Modifier.size(28.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Ignorar sugestão gramatical",
                  tint = palette.keyHintText,
                  modifier = Modifier.size(14.dp),
                )
              }
            }
          }
        }

        val hasVisibleSuggestions = wordSuggestionsEnabled &&
          uiState.allowSuggestionsInField &&
          uiState.suggestions.isNotEmpty()

        // Optional expanded Quick Tools strip when suggestions occupy the primary row
        AnimatedVisibility(
          visible = showMoreTools && hasVisibleSuggestions,
          enter = fadeIn(tween(140)),
          exit = fadeOut(tween(100)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(palette.grammarBannerBg.copy(alpha = 0.7f))
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (aiToneRewriteEnabled) {
              ToolbarPill(
                label = strings.imeToneBtn,
                icon = Icons.Filled.EditNote,
                selected = uiState.aiToneState !is AiToneUiState.Idle,
                palette = palette,
                testTag = "ime_tone_button",
                onClick = {
                  showMoreTools = false
                  onToneTap()
                },
              )
            }
            if (translationEnabled) {
              ToolbarPill(
                label = "${strings.imeTranslateBtn} ${translationTargetLanguage.flag}",
                icon = Icons.Filled.Translate,
                selected = uiState.translationState !is AiTranslationUiState.Idle,
                palette = palette,
                testTag = "ime_translate_button",
                onClick = {
                  showMoreTools = false
                  onTranslateTap()
                },
              )
            }
            ToolbarPill(
              label = strings.imeOneHandedBtn,
              icon = Icons.Filled.StayCurrentPortrait,
              selected = oneHandedMode != OneHandedMode.OFF,
              palette = palette,
              testTag = "ime_one_handed_button",
              onClick = {
                showMoreTools = false
                onToggleOneHandedTap()
              },
            )
            ToolbarPill(
              label = strings.tabSettings,
              icon = Icons.Filled.Settings,
              selected = false,
              palette = palette,
              testTag = "ime_settings_button",
              onClick = onOpenSettingsTap,
            )
            ToolbarPill(
              label = appLanguage.flag,
              icon = Icons.Filled.Language,
              selected = false,
              palette = palette,
              testTag = "ime_switch_button",
              onClick = onSwitchKeyboardTap,
            )
          }
        }

        // Main suggestion + quick actions row
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (uiState.canUndoAutoCorrect) {
            Box(
              modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(palette.suggestionHighlightBg)
                .clickable(onClick = onUndoAutoCorrect)
                .testTag("undo_autocorrect_button"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Undo,
                contentDescription = "Desfazer correção",
                tint = palette.accentColor,
                modifier = Modifier.size(17.dp),
              )
            }
            Spacer(Modifier.width(4.dp))
          }

          if (hasVisibleSuggestions) {
            Row(
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              uiState.suggestions.take(3).forEachIndexed { idx, item ->
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (item.isCorrection) palette.suggestionHighlightBg else palette.suggestionChipBg)
                    .clickable { onSuggestionTap(item) }
                    .padding(horizontal = 6.dp)
                    .testTag("suggestion_chip_$idx"),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = item.text,
                    color = if (item.isCorrection) palette.accentColor else palette.keyText,
                    fontSize = 13.sp,
                    fontWeight = if (item.isCorrection) FontWeight.Bold else FontWeight.Medium,
                    fontFamily = BodyFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }

            if (aiGrammarEnabled) {
              Surface(
                color = palette.suggestionHighlightBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .padding(start = 2.dp, end = 2.dp)
                  .height(30.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .border(0.75.dp, palette.accentColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                  .clickable(onClick = onAiFixTap)
                  .testTag("ai_fix_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = strings.fixWithAi,
                    tint = palette.accentColor,
                    modifier = Modifier.size(13.dp),
                  )
                  Text(
                    text = strings.imeAiBtn,
                    color = palette.accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = BodyFontFamily,
                  )
                }
              }
            }

            if (clipboardEnabled) {
              val isClipOpen = uiState.mode == KeyboardMode.CLIPBOARD
              IconButton(
                onClick = onClipboardTap,
                modifier = Modifier
                  .size(30.dp)
                  .testTag("ime_clipboard_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.ContentPaste,
                  contentDescription = strings.clipboardTitle,
                  tint = if (isClipOpen) palette.accentColor else palette.keyHintText,
                  modifier = Modifier.size(17.dp),
                )
              }
            }

            if (voiceEnabled) {
              IconButton(
                onClick = onMicTap,
                modifier = Modifier
                  .size(30.dp)
                  .testTag("voice_mic_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Mic,
                  contentDescription = strings.voiceTypingTitle,
                  tint = palette.accentColor,
                  modifier = Modifier.size(18.dp),
                )
              }
            }

            IconButton(
              onClick = { showMoreTools = !showMoreTools },
              modifier = Modifier
                .size(28.dp)
                .testTag("ime_more_tools_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.MoreHoriz,
                contentDescription = "Mais ferramentas",
                tint = if (showMoreTools) palette.accentColor else palette.keyHintText,
                modifier = Modifier.size(17.dp),
              )
            }
          } else {
            // No suggestions active: show spacious scrollable quick-action bar with all 1-tap tools
            Row(
              modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              if (clipboardEnabled) {
                ToolbarPill(
                  label = strings.imeClipboardBtn,
                  icon = Icons.Filled.ContentPaste,
                  selected = uiState.mode == KeyboardMode.CLIPBOARD,
                  palette = palette,
                  testTag = "ime_clipboard_button",
                  onClick = onClipboardTap,
                )
              }
              if (aiGrammarEnabled && uiState.allowSuggestionsInField) {
                ToolbarPill(
                  label = strings.imeAiBtn,
                  icon = Icons.Filled.AutoAwesome,
                  selected = uiState.aiGrammarState !is AiGrammarUiState.Idle,
                  palette = palette,
                  testTag = "ai_fix_button",
                  onClick = onAiFixTap,
                )
              }
              if (aiToneRewriteEnabled && uiState.allowSuggestionsInField) {
                ToolbarPill(
                  label = strings.imeToneBtn,
                  icon = Icons.Filled.EditNote,
                  selected = uiState.aiToneState !is AiToneUiState.Idle,
                  palette = palette,
                  testTag = "ime_tone_button",
                  onClick = onToneTap,
                )
              }
              if (translationEnabled && uiState.allowSuggestionsInField) {
                ToolbarPill(
                  label = translationTargetLanguage.flag,
                  icon = Icons.Filled.Translate,
                  selected = uiState.translationState !is AiTranslationUiState.Idle,
                  palette = palette,
                  testTag = "ime_translate_button",
                  onClick = onTranslateTap,
                )
              }
              ToolbarPill(
                label = strings.imeOneHandedBtn,
                icon = Icons.Filled.StayCurrentPortrait,
                selected = oneHandedMode != OneHandedMode.OFF,
                palette = palette,
                testTag = "ime_one_handed_button",
                onClick = onToggleOneHandedTap,
              )
            }

            if (voiceEnabled) {
              IconButton(
                onClick = onMicTap,
                modifier = Modifier
                  .size(32.dp)
                  .testTag("voice_mic_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Mic,
                  contentDescription = strings.voiceTypingTitle,
                  tint = palette.accentColor,
                  modifier = Modifier.size(18.dp),
                )
              }
            }

            IconButton(
              onClick = onOpenSettingsTap,
              modifier = Modifier
                .size(30.dp)
                .testTag("ime_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = strings.tabSettings,
                tint = palette.keyHintText,
                modifier = Modifier.size(17.dp),
              )
            }

            IconButton(
              onClick = onSwitchKeyboardTap,
              modifier = Modifier
                .size(30.dp)
                .testTag("ime_switch_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Language,
                contentDescription = strings.step2Action,
                tint = palette.keyHintText,
                modifier = Modifier.size(17.dp),
              )
            }
          }
        }
      }
    }
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(0.8.dp)
        .background(palette.toolbarDivider)
    )
  }
}

@Composable
private fun ToolbarPill(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  palette: KeyboardThemePalette,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    color = if (selected) palette.accentColor else palette.suggestionChipBg,
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier
      .height(30.dp)
      .clip(RoundedCornerShape(10.dp))
      .then(
        if (selected) Modifier
        else Modifier.border(0.65.dp, palette.keyBorder, RoundedCornerShape(10.dp))
      )
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (selected) palette.onAccentColor else palette.accentColor,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = label,
        color = if (selected) palette.onAccentColor else palette.keyText,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = BodyFontFamily,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun ToneRewriteBar(
  state: AiToneUiState,
  palette: KeyboardThemePalette,
  strings: AppStrings,
  onSelectTone: (AiToneStyle) -> Unit,
  onApply: () -> Unit,
  onDismiss: () -> Unit,
) {
  val activeStyle = when (state) {
    is AiToneUiState.Loading -> state.style
    is AiToneUiState.Ready -> state.style
    is AiToneUiState.Error -> state.style
    else -> null
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(palette.grammarBannerBg)
      .padding(horizontal = 8.dp, vertical = 6.dp)
      .testTag("ai_tone_bar"),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AiToneStyle.entries.forEach { style ->
        val isSelected = style == activeStyle
        val styleLabel = when (style) {
          AiToneStyle.FORMAL -> strings.toneFormal
          AiToneStyle.FRIENDLY -> strings.toneFriendly
          AiToneStyle.CONCISE -> strings.toneConcise
          AiToneStyle.EXPANDED -> strings.toneExpanded
        }
        Surface(
          color = if (isSelected) palette.accentColor else palette.suggestionChipBg,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onSelectTone(style) }
            .testTag("ime_tone_chip_${style.storageKey}"),
        ) {
          Text(
            text = styleLabel,
            color = if (isSelected) palette.onAccentColor else palette.keyText,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontFamily = BodyFontFamily,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      when (state) {
        AiToneUiState.Idle, AiToneUiState.SelectingTone -> {
          Text(
            text = strings.toneSelectPrompt,
            color = palette.keyHintText,
            fontSize = 12.sp,
            fontFamily = BodyFontFamily,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = palette.keyHintText, modifier = Modifier.size(14.dp))
          }
        }
        is AiToneUiState.Loading -> {
          CircularProgressIndicator(
            color = palette.accentColor,
            strokeWidth = 2.dp,
            modifier = Modifier.size(15.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = strings.toneRewriting,
            color = palette.keyText,
            fontSize = 12.sp,
            fontFamily = BodyFontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Cancelar", tint = palette.keyHintText, modifier = Modifier.size(14.dp))
          }
        }
        is AiToneUiState.Ready -> {
          Icon(
            imageVector = Icons.Filled.EditNote,
            contentDescription = strings.imeToneBtn,
            tint = palette.accentColor,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = state.rewrittenText,
            color = palette.keyText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Spacer(Modifier.width(6.dp))
          Surface(
            color = palette.accentColor,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .clickable(onClick = onApply)
              .testTag("ime_apply_tone_button"),
          ) {
            Text(
              text = strings.imeApplyBtn,
              color = palette.onAccentColor,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = palette.keyHintText, modifier = Modifier.size(14.dp))
          }
        }
        is AiToneUiState.Error -> {
          Text(
            text = state.message,
            color = palette.keyHintText,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Spacer(Modifier.width(6.dp))
          Surface(
            color = palette.suggestionHighlightBg,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .clickable { onSelectTone(state.style) }
              .testTag("ime_retry_tone_button"),
          ) {
            Text(
              text = strings.imeRetryBtn,
              color = palette.accentColor,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = palette.keyHintText, modifier = Modifier.size(14.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun TranslationBar(
  state: AiTranslationUiState,
  selectedTarget: AppLanguage,
  palette: KeyboardThemePalette,
  strings: AppStrings,
  onSelectTarget: (AppLanguage) -> Unit,
  onApply: () -> Unit,
  onDismiss: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(palette.grammarBannerBg)
      .padding(horizontal = 8.dp, vertical = 6.dp)
      .testTag("ai_translation_bar"),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AppLanguage.entries.forEach { lang ->
        val isSelected = lang == selectedTarget
        Surface(
          color = if (isSelected) palette.accentColor else palette.suggestionChipBg,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onSelectTarget(lang) }
            .testTag("ime_translate_lang_${lang.code}"),
        ) {
          Text(
            text = "${lang.flag} ${lang.nativeName.substringBefore(" ")}",
            color = if (isSelected) palette.onAccentColor else palette.keyText,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontFamily = BodyFontFamily,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      when (state) {
        AiTranslationUiState.Idle, AiTranslationUiState.SelectingLanguage -> {
          Text(
            text = strings.translateToLabel,
            color = palette.keyHintText,
            fontSize = 12.sp,
            fontFamily = BodyFontFamily,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = palette.keyHintText, modifier = Modifier.size(14.dp))
          }
        }
        is AiTranslationUiState.Loading -> {
          CircularProgressIndicator(
            color = palette.accentColor,
            strokeWidth = 2.dp,
            modifier = Modifier.size(15.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = strings.imeTranslatingTo("${state.targetLanguage.flag} ${state.targetLanguage.nativeName}"),
            color = palette.keyText,
            fontSize = 12.sp,
            fontFamily = BodyFontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Cancelar", tint = palette.keyHintText, modifier = Modifier.size(14.dp))
          }
        }
        is AiTranslationUiState.Ready -> {
          Icon(
            imageVector = Icons.Filled.Translate,
            contentDescription = strings.imeTranslateBtn,
            tint = palette.accentColor,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(8.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.imeTranslatedTo("${state.targetLanguage.flag} ${state.targetLanguage.nativeName}"),
              color = palette.keyHintText,
              fontSize = 10.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = state.translatedText,
              color = palette.keyText,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(Modifier.width(6.dp))
          Surface(
            color = palette.accentColor,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .clickable(onClick = onApply)
              .testTag("ime_apply_translation_button"),
          ) {
            Text(
              text = strings.imeApplyBtn,
              color = palette.onAccentColor,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = palette.keyHintText, modifier = Modifier.size(14.dp))
          }
        }
        is AiTranslationUiState.Error -> {
          Text(
            text = state.message,
            color = palette.keyHintText,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Spacer(Modifier.width(6.dp))
          Surface(
            color = palette.suggestionHighlightBg,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .clickable { onSelectTarget(state.targetLanguage) }
              .testTag("ime_retry_translation_button"),
          ) {
            Text(
              text = strings.imeRetryBtn,
              color = palette.accentColor,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = palette.keyHintText, modifier = Modifier.size(14.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun AiGrammarBar(
  state: AiGrammarUiState,
  palette: KeyboardThemePalette,
  strings: AppStrings,
  onApply: () -> Unit,
  onRetry: () -> Unit,
  onDismiss: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(palette.grammarBannerBg)
      .padding(horizontal = 10.dp, vertical = 7.dp)
      .testTag("ai_grammar_bar"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    when (state) {
      AiGrammarUiState.Idle -> {}
      AiGrammarUiState.Loading -> {
        CircularProgressIndicator(
          color = palette.accentColor,
          strokeWidth = 2.dp,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = strings.imeAnalyzingText,
          color = palette.keyText,
          fontSize = 12.sp,
          fontFamily = BodyFontFamily,
          modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Cancelar", tint = palette.keyHintText, modifier = Modifier.size(14.dp))
        }
      }
      is AiGrammarUiState.Ready -> {
        Icon(
          imageVector = Icons.Filled.AutoAwesome,
          contentDescription = "Sugestão da IA",
          tint = palette.grammarAccent,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (state.hasChanges) state.correctedText else "${strings.textAlreadyCorrect} ${state.correctedText}",
            color = palette.keyText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = state.explanation,
            color = palette.keyHintText,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (state.hasChanges) {
          Spacer(Modifier.width(6.dp))
          Surface(
            color = palette.accentColor,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .clickable(onClick = onApply)
              .testTag("ai_apply_button"),
          ) {
            Text(
              text = strings.imeApplyBtn,
              color = palette.onAccentColor,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = palette.keyHintText, modifier = Modifier.size(14.dp))
        }
      }
      is AiGrammarUiState.Error -> {
        Text(
          text = state.message,
          color = palette.keyHintText,
          fontSize = 11.sp,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        Surface(
          color = palette.suggestionHighlightBg,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.clickable(onClick = onRetry),
        ) {
          Text(
            text = strings.imeRetryBtn,
            color = palette.accentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = palette.keyHintText, modifier = Modifier.size(14.dp))
        }
      }
    }
  }
}

@Composable
private fun VoiceListeningBar(
  voice: VoiceState.Listening,
  palette: KeyboardThemePalette,
  strings: AppStrings,
  onStop: () -> Unit,
  onCancel: () -> Unit,
) {
  val transition = rememberInfiniteTransition(label = "voicePulse")
  val pulse by transition.animateFloat(
    initialValue = 0.75f,
    targetValue = 1.2f,
    animationSpec = infiniteRepeatable(
      animation = tween(550),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulseScale",
  )

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(48.dp)
      .background(palette.suggestionHighlightBg)
      .padding(horizontal = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size((28 * (0.85f + voice.rmsLevel * 0.25f) * pulse).coerceIn(26f, 34f).dp)
        .clip(CircleShape)
        .background(palette.accentColor),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Filled.GraphicEq,
        contentDescription = strings.imeVoicePrompt,
        tint = palette.onAccentColor,
        modifier = Modifier.size(18.dp),
      )
    }
    Spacer(Modifier.width(10.dp))
    Text(
      text = voice.partialText.ifBlank { strings.imeVoicePrompt },
      color = palette.keyText,
      fontSize = 13.sp,
      fontWeight = FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    IconButton(onClick = onStop, modifier = Modifier.size(36.dp)) {
      Icon(Icons.Filled.Stop, contentDescription = "Finalizar ditado", tint = palette.accentColor)
    }
    IconButton(onClick = onCancel, modifier = Modifier.size(36.dp)) {
      Icon(Icons.Filled.Close, contentDescription = "Cancelar ditado", tint = palette.keyHintText)
    }
  }
}

@Composable
fun AccentPopupOverlay(
  options: List<String>,
  uppercase: Boolean,
  palette: KeyboardThemePalette,
  onSelect: (String) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .background(Color.Black.copy(alpha = 0.35f))
      .clickable(onClick = onDismiss),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = palette.popupBackground,
      shape = RoundedCornerShape(14.dp),
      shadowElevation = 10.dp,
      modifier = Modifier
        .padding(horizontal = 16.dp)
        .border(1.dp, palette.accentColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
    ) {
      Row(
        modifier = Modifier
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        options.forEach { rawChar ->
          val display = if (uppercase) rawChar.uppercase() else rawChar
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(palette.keyBackground)
              .clickable { onSelect(display) }
              .testTag("accent_option_$display"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = display,
              color = palette.keyText,
              fontSize = 20.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }
}

@Composable
fun EmojiPickerPanel(
  recentEmojis: List<String>,
  palette: KeyboardThemePalette,
  totalHeight: Dp,
  onEmojiTap: (String) -> Unit,
  onBackspace: () -> Unit,
  onReturnToLetters: () -> Unit,
) {
  var selectedTab by remember { mutableStateOf("recentes") }

  val displayedEmojis = remember(selectedTab, recentEmojis) {
    if (selectedTab == "recentes") recentEmojis
    else EmojiCatalog.categories.firstOrNull { it.id == selectedTab }?.emojis.orEmpty()
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .height(totalHeight)
      .background(palette.boardBackground)
  ) {
    // Category tabs
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(40.dp)
        .background(palette.toolbarBackground)
        .padding(horizontal = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
      EmojiTabChip(
        label = "🕒",
        selected = selectedTab == "recentes",
        palette = palette,
        onClick = { selectedTab = "recentes" },
      )
      EmojiCatalog.categories.forEach { cat ->
        EmojiTabChip(
          label = cat.icon,
          selected = selectedTab == cat.id,
          palette = palette,
          onClick = { selectedTab = cat.id },
        )
      }
    }

    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 44.dp),
      contentPadding = PaddingValues(8.dp),
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
    ) {
      items(displayedEmojis) { emoji ->
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onEmojiTap(emoji) }
            .testTag("emoji_$emoji"),
          contentAlignment = Alignment.Center,
        ) {
          Text(text = emoji, fontSize = 24.sp)
        }
      }
    }

    // Bottom footer: ABC | Hint | Backspace
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(46.dp)
        .padding(horizontal = 6.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Surface(
        color = palette.specialKeyBackground,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
          .height(38.dp)
          .clickable(onClick = onReturnToLetters)
          .testTag("emoji_back_to_abc"),
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 16.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "ABC",
            color = palette.keyText,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Text(
        text = if (selectedTab == "recentes") "Recentes" else EmojiCatalog.categories.firstOrNull { it.id == selectedTab }?.label.orEmpty(),
        color = palette.keyHintText,
        fontSize = 12.sp,
      )

      Surface(
        color = palette.specialKeyBackground,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
          .height(38.dp)
          .clickable(onClick = onBackspace)
          .testTag("emoji_backspace"),
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 16.dp),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Backspace,
            contentDescription = "Apagar",
            tint = palette.keyText,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun EmojiTabChip(
  label: String,
  selected: Boolean,
  palette: KeyboardThemePalette,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .size(34.dp)
      .clip(RoundedCornerShape(8.dp))
      .background(if (selected) palette.suggestionHighlightBg else Color.Transparent)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(text = label, fontSize = 18.sp)
  }
}

@Composable
fun ClipboardHistoryPanel(
  entries: List<ClipboardEntry>,
  clipboardEnabled: Boolean,
  palette: KeyboardThemePalette,
  strings: AppStrings,
  totalHeight: Dp,
  onPasteEntry: (ClipboardEntry) -> Unit,
  onTogglePin: (String) -> Unit,
  onDeleteEntry: (String) -> Unit,
  onClearUnpinned: () -> Unit,
  onBackspace: () -> Unit,
  onReturnToLetters: () -> Unit,
) {
  val hasUnpinned = entries.any { !it.isPinned }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .height(totalHeight)
      .background(palette.boardBackground)
      .testTag("clipboard_history_panel"),
  ) {
    // Header row
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(40.dp)
        .background(palette.toolbarBackground)
        .padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.ContentPaste,
          contentDescription = strings.clipboardTitle,
          tint = palette.accentColor,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = strings.clipboardTitle,
          color = palette.keyText,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          fontFamily = BodyFontFamily,
        )
      }

      if (hasUnpinned) {
        Surface(
          color = palette.suggestionChipBg,
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClearUnpinned)
            .testTag("ime_clipboard_clear_button"),
        ) {
          Text(
            text = strings.clipboardClearUnpinned,
            color = palette.keyHintText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }
      }
    }

    if (!clipboardEnabled || entries.isEmpty()) {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.ContentPaste,
            contentDescription = null,
            tint = palette.keyHintText.copy(alpha = 0.65f),
            modifier = Modifier.size(28.dp),
          )
          Text(
            text = if (clipboardEnabled) strings.clipboardEmptyTitle else strings.clipboardDisabledHint,
            color = palette.keyText,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = BodyFontFamily,
          )
          if (clipboardEnabled) {
            Text(
              text = strings.clipboardEmptyHint,
              color = palette.keyHintText,
              fontSize = 11.sp,
              fontFamily = BodyFontFamily,
            )
          }
        }
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
      ) {
        itemsIndexed(entries, key = { _, item -> item.id }) { idx, entry ->
          Surface(
            color = if (entry.isPinned) palette.suggestionHighlightBg else palette.keyBackground,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .border(
                width = 0.75.dp,
                color = if (entry.isPinned) palette.accentColor.copy(alpha = 0.55f) else palette.keyBorder,
                shape = RoundedCornerShape(10.dp),
              )
              .clickable { onPasteEntry(entry) }
              .testTag("clipboard_item_$idx"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                if (entry.isPinned) {
                  Text(
                    text = strings.clipboardPinnedLabel,
                    color = palette.accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Text(
                  text = entry.text,
                  color = palette.keyText,
                  fontSize = 13.sp,
                  fontFamily = BodyFontFamily,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              IconButton(
                onClick = { onTogglePin(entry.id) },
                modifier = Modifier
                  .size(34.dp)
                  .testTag("clipboard_pin_$idx"),
              ) {
                Icon(
                  imageVector = if (entry.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                  contentDescription = strings.clipboardPinnedLabel,
                  tint = if (entry.isPinned) palette.accentColor else palette.keyHintText,
                  modifier = Modifier.size(16.dp),
                )
              }

              IconButton(
                onClick = { onDeleteEntry(entry.id) },
                modifier = Modifier
                  .size(34.dp)
                  .testTag("clipboard_delete_$idx"),
              ) {
                Icon(
                  imageVector = Icons.Filled.DeleteOutline,
                  contentDescription = "Excluir",
                  tint = palette.keyHintText,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      }
    }

    // Bottom footer: ABC | Hint | Backspace
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(46.dp)
        .padding(horizontal = 6.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Surface(
        color = palette.specialKeyBackground,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
          .height(38.dp)
          .clickable(onClick = onReturnToLetters)
          .testTag("clipboard_back_to_abc"),
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 16.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "ABC",
            color = palette.keyText,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Text(
        text = "${entries.size}",
        color = palette.keyHintText,
        fontSize = 12.sp,
      )

      Surface(
        color = palette.specialKeyBackground,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
          .height(38.dp)
          .clickable(onClick = onBackspace)
          .testTag("clipboard_backspace"),
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 16.dp),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Backspace,
            contentDescription = "Apagar",
            tint = palette.keyText,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

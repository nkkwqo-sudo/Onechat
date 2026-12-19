package com.example.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import com.example.ui.theme.JetBrainsMonoFamily

enum class RichTextTokenKind {
  PLAIN,
  BOLD,
  ITALIC,
  STRIKETHROUGH,
  CODE,
  SPOILER,
}

data class RichTextSegment(
  val text: String,
  val kind: RichTextTokenKind,
  val spoilerId: Int = -1,
  val rawStart: Int = 0,
  val rawEnd: Int = 0,
  val markerLen: Int = 0,
)

object NovaRichTextParser {
  fun hasRichFormatting(text: String): Boolean {
    if (text.length < 3) return false
    return text.contains("||") ||
      text.contains("**") ||
      text.contains("~~") ||
      text.contains('`') ||
      text.contains('_') ||
      text.contains('*')
  }

  private fun isBoundaryBefore(text: String, idx: Int): Boolean {
    if (idx == 0) return true
    val ch = text[idx - 1]
    return ch.isWhitespace() || ch in "([{\"'«.,!?:;"
  }

  private fun isBoundaryAfter(text: String, endIdx: Int): Boolean {
    if (endIdx + 1 >= text.length) return true
    val ch = text[endIdx + 1]
    return ch.isWhitespace() || ch in ".,!?:;)]}\"'»"
  }

  private fun looksLikeUrlBefore(text: String, idx: Int): Boolean {
    val schemeIdx = text.lastIndexOf("://", startIndex = idx)
    return schemeIdx >= 0 && !text.substring(schemeIdx, idx).any { it.isWhitespace() }
  }

  fun parse(text: String): List<RichTextSegment> {
    if (text.isEmpty()) return emptyList()
    if (!hasRichFormatting(text)) {
      return listOf(RichTextSegment(text, RichTextTokenKind.PLAIN, rawStart = 0, rawEnd = text.length))
    }

    val out = mutableListOf<RichTextSegment>()
    val plainBuffer = StringBuilder()
    var plainStart = 0
    var spoilerSeq = 0
    var i = 0
    val n = text.length

    fun flushPlain(upTo: Int) {
      if (plainBuffer.isNotEmpty()) {
        out += RichTextSegment(
          text = plainBuffer.toString(),
          kind = RichTextTokenKind.PLAIN,
          rawStart = plainStart,
          rawEnd = upTo,
        )
        plainBuffer.setLength(0)
      }
    }

    while (i < n) {
      // 1. Spoiler: ||hidden||
      if (i + 4 <= n && text[i] == '|' && text[i + 1] == '|') {
        val end = text.indexOf("||", startIndex = i + 2)
        if (end > i + 2 && !text.substring(i + 2, end).contains('\n')) {
          flushPlain(i)
          out += RichTextSegment(
            text = text.substring(i + 2, end),
            kind = RichTextTokenKind.SPOILER,
            spoilerId = spoilerSeq++,
            rawStart = i,
            rawEnd = end + 2,
            markerLen = 2,
          )
          i = end + 2
          plainStart = i
          continue
        }
      }

      // 2. Inline code: `code`
      if (text[i] == '`') {
        val end = text.indexOf('`', startIndex = i + 1)
        if (end > i + 1 && !text.substring(i + 1, end).contains('\n')) {
          flushPlain(i)
          out += RichTextSegment(
            text = text.substring(i + 1, end),
            kind = RichTextTokenKind.CODE,
            rawStart = i,
            rawEnd = end + 1,
            markerLen = 1,
          )
          i = end + 1
          plainStart = i
          continue
        }
      }

      // 3. Strikethrough: ~~strike~~
      if (i + 4 <= n && text[i] == '~' && text[i + 1] == '~') {
        val end = text.indexOf("~~", startIndex = i + 2)
        if (end > i + 2 && !text.substring(i + 2, end).contains('\n')) {
          flushPlain(i)
          out += RichTextSegment(
            text = text.substring(i + 2, end),
            kind = RichTextTokenKind.STRIKETHROUGH,
            rawStart = i,
            rawEnd = end + 2,
            markerLen = 2,
          )
          i = end + 2
          plainStart = i
          continue
        }
      }

      // 4. Bold: **bold**
      if (i + 4 <= n && text[i] == '*' && text[i + 1] == '*') {
        val end = text.indexOf("**", startIndex = i + 2)
        if (end > i + 2 && !text.substring(i + 2, end).contains('\n')) {
          flushPlain(i)
          out += RichTextSegment(
            text = text.substring(i + 2, end),
            kind = RichTextTokenKind.BOLD,
            rawStart = i,
            rawEnd = end + 2,
            markerLen = 2,
          )
          i = end + 2
          plainStart = i
          continue
        }
      }

      // 5. Italic: *italic* (single asterisk, non-adjacent to another *)
      if (text[i] == '*' && (i + 1 >= n || text[i + 1] != '*')) {
        if (isBoundaryBefore(text, i) && !looksLikeUrlBefore(text, i)) {
          val end = text.indexOf('*', startIndex = i + 1)
          if (end > i + 1 && (end + 1 >= n || text[end + 1] != '*')) {
            val inner = text.substring(i + 1, end)
            if (isBoundaryAfter(text, end) && !inner.contains('\n') && inner.isNotBlank() && !inner.startsWith(' ') && !inner.endsWith(' ')) {
              flushPlain(i)
              out += RichTextSegment(
                text = inner,
                kind = RichTextTokenKind.ITALIC,
                rawStart = i,
                rawEnd = end + 1,
                markerLen = 1,
              )
              i = end + 1
              plainStart = i
              continue
            }
          }
        }
      }

      // 6. Italic: _italic_ only on clean word/punctuation boundaries (never inside URLs/handles like user_123)
      if (text[i] == '_') {
        if (isBoundaryBefore(text, i) && !looksLikeUrlBefore(text, i)) {
          val end = text.indexOf('_', startIndex = i + 1)
          if (end > i + 1) {
            val inner = text.substring(i + 1, end)
            if (isBoundaryAfter(text, end) && !inner.contains('\n') && inner.isNotBlank()) {
              flushPlain(i)
              out += RichTextSegment(
                text = inner,
                kind = RichTextTokenKind.ITALIC,
                rawStart = i,
                rawEnd = end + 1,
                markerLen = 1,
              )
              i = end + 1
              plainStart = i
              continue
            }
          }
        }
      }

      if (plainBuffer.isEmpty()) plainStart = i
      plainBuffer.append(text[i])
      i++
    }
    flushPlain(n)
    return out
  }

  fun insertFormattingToken(
    current: TextFieldValue,
    prefix: String,
    suffix: String = prefix,
    placeholder: String,
  ): TextFieldValue {
    val text = current.text
    val start = current.selection.min.coerceIn(0, text.length)
    val end = current.selection.max.coerceIn(start, text.length)

    if (end > start) {
      val selected = text.substring(start, end)
      val head = text.substring(0, start)
      val tail = text.substring(end)
      return if (selected.startsWith(prefix) && selected.endsWith(suffix) && selected.length > prefix.length + suffix.length) {
        val unwrapped = selected.removePrefix(prefix).removeSuffix(suffix)
        val nextText = head + unwrapped + tail
        TextFieldValue(
          text = nextText,
          selection = TextRange(start, start + unwrapped.length),
        )
      } else {
        val wrapped = "$prefix$selected$suffix"
        val nextText = head + wrapped + tail
        TextFieldValue(
          text = nextText,
          selection = TextRange(start + prefix.length, start + prefix.length + selected.length),
        )
      }
    }

    val updatedText = insertFormattingToken(text, prefix, suffix, placeholder)
    val cursor = if (updatedText.endsWith(suffix)) {
      val innerStart = (updatedText.length - placeholder.length - suffix.length).coerceAtLeast(0)
      if (updatedText.substring(innerStart).startsWith(placeholder)) {
        TextRange(innerStart, innerStart + placeholder.length)
      } else {
        TextRange(updatedText.length)
      }
    } else {
      TextRange(updatedText.length)
    }
    return TextFieldValue(text = updatedText, selection = cursor)
  }

  fun insertFormattingToken(
    currentText: String,
    prefix: String,
    suffix: String = prefix,
    placeholder: String,
  ): String {
    val trimmed = currentText.trimEnd()
    if (trimmed.isEmpty()) return "$prefix$placeholder$suffix"
    val lastSpace = trimmed.lastIndexOfAny(charArrayOf(' ', '\n'))
    return if (lastSpace >= 0 && lastSpace < trimmed.lastIndex) {
      val head = trimmed.substring(0, lastSpace + 1)
      val tailWord = trimmed.substring(lastSpace + 1)
      if (tailWord.startsWith(prefix) && tailWord.endsWith(suffix) && tailWord.length > prefix.length + suffix.length) {
        head + tailWord.removePrefix(prefix).removeSuffix(suffix)
      } else {
        "$head$prefix$tailWord$suffix"
      }
    } else if (!trimmed.contains(' ') && !trimmed.contains('\n')) {
      if (trimmed.startsWith(prefix) && trimmed.endsWith(suffix) && trimmed.length > prefix.length + suffix.length) {
        trimmed.removePrefix(prefix).removeSuffix(suffix)
      } else {
        "$prefix$trimmed$suffix"
      }
    } else {
      "$currentText $prefix$placeholder$suffix"
    }
  }
}

/**
 * Live markdown preview inside the chat input box with 1:1 character offsets (`OffsetMapping.Identity`)
 * so Android IME cursor, selection, and backspace stay completely accurate.
 */
class NovaMarkdownVisualTransformation(
  private val markerColor: Color,
  private val codeBackground: Color,
  private val spoilerBackground: Color,
) : VisualTransformation {
  override fun filter(text: AnnotatedString): TransformedText {
    val raw = text.text
    if (!NovaRichTextParser.hasRichFormatting(raw)) {
      return TransformedText(text, OffsetMapping.Identity)
    }
    val segments = NovaRichTextParser.parse(raw)
    val styled = buildAnnotatedString {
      append(raw)
      segments.forEach { seg ->
        if (seg.kind == RichTextTokenKind.PLAIN || seg.markerLen <= 0) return@forEach
        val openEnd = (seg.rawStart + seg.markerLen).coerceAtMost(raw.length)
        val closeStart = (seg.rawEnd - seg.markerLen).coerceAtLeast(openEnd)
        val markerStyle = SpanStyle(color = markerColor, fontWeight = FontWeight.Normal)
        addStyle(markerStyle, seg.rawStart, openEnd)
        addStyle(markerStyle, closeStart, seg.rawEnd)

        val contentStyle = when (seg.kind) {
          RichTextTokenKind.PLAIN -> SpanStyle()
          RichTextTokenKind.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
          RichTextTokenKind.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
          RichTextTokenKind.STRIKETHROUGH -> SpanStyle(textDecoration = TextDecoration.LineThrough)
          RichTextTokenKind.CODE -> SpanStyle(
            fontFamily = JetBrainsMonoFamily,
            background = codeBackground,
          )
          RichTextTokenKind.SPOILER -> SpanStyle(
            background = spoilerBackground,
          )
        }
        if (closeStart > openEnd) {
          addStyle(contentStyle, openEnd, closeStart)
        }
      }
    }
    return TransformedText(styled, OffsetMapping.Identity)
  }
}

private const val TAG_SPOILER = "NOVA_SPOILER"

@Composable
fun NovaFormattedMessageText(
  text: String,
  searchQuery: String,
  style: TextStyle,
  color: Color,
  isMine: Boolean,
  highlightBackground: Color,
  highlightTextColor: Color,
  modifier: Modifier = Modifier,
) {
  val segments = remember(text) { NovaRichTextParser.parse(text) }
  val hasRichTokens = remember(segments) {
    segments.any { it.kind != RichTextTokenKind.PLAIN }
  }

  if (!hasRichTokens) {
    Text(
      text = buildHighlightedText(text, searchQuery, highlightBackground, highlightTextColor),
      style = style,
      color = color,
      modifier = modifier,
    )
    return
  }

  val revealedSpoilers = remember(text) { mutableStateMapOf<Int, Boolean>() }
  var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
  val codeBg = if (isMine) Color.Black.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.08f)
  val spoilerHiddenBg = if (isMine) Color.White.copy(alpha = 0.36f) else Color(0xFF64748B).copy(alpha = 0.42f)
  val spoilerRevealedBg = if (isMine) Color.White.copy(alpha = 0.14f) else Color(0xFF0EA5E9).copy(alpha = 0.14f)
  val cleanQuery = searchQuery.trim()

  val annotated: AnnotatedString = buildAnnotatedString {
    segments.forEach { seg ->
      val startOffset = length
      val segStyle = when (seg.kind) {
        RichTextTokenKind.PLAIN -> SpanStyle()
        RichTextTokenKind.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
        RichTextTokenKind.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
        RichTextTokenKind.STRIKETHROUGH -> SpanStyle(textDecoration = TextDecoration.LineThrough)
        RichTextTokenKind.CODE -> SpanStyle(
          fontFamily = JetBrainsMonoFamily,
          background = codeBg,
        )
        RichTextTokenKind.SPOILER -> {
          val isRevealed = revealedSpoilers[seg.spoilerId] == true
          SpanStyle(
            color = if (isRevealed) color else Color.Transparent,
            background = if (isRevealed) spoilerRevealedBg else spoilerHiddenBg,
          )
        }
      }

      if (seg.kind == RichTextTokenKind.SPOILER) {
        pushStringAnnotation(tag = TAG_SPOILER, annotation = seg.spoilerId.toString())
      }
      withStyle(segStyle) {
        append(seg.text)
      }
      if (seg.kind == RichTextTokenKind.SPOILER) {
        pop()
      }

      // Overlay search query highlight when visible (either not a spoiler or revealed)
      val allowSearchHighlight = cleanQuery.isNotEmpty() &&
        (seg.kind != RichTextTokenKind.SPOILER || revealedSpoilers[seg.spoilerId] == true)
      if (allowSearchHighlight) {
        var cursor = 0
        while (cursor < seg.text.length) {
          val matchIdx = seg.text.indexOf(cleanQuery, startIndex = cursor, ignoreCase = true)
          if (matchIdx < 0) break
          addStyle(
            style = SpanStyle(
              background = highlightBackground,
              color = highlightTextColor,
              fontWeight = FontWeight.Bold,
            ),
            start = startOffset + matchIdx,
            end = startOffset + matchIdx + cleanQuery.length,
          )
          cursor = matchIdx + cleanQuery.length
        }
      }
    }
  }

  val hasSpoilers = remember(segments) { segments.any { it.kind == RichTextTokenKind.SPOILER } }
  val tapModifier = if (hasSpoilers) {
    modifier.pointerInput(annotated) {
      detectTapGestures { offset ->
        val layout = layoutResult ?: return@detectTapGestures
        val charIdx = layout.getOffsetForPosition(offset)
        val probeIdx = if (charIdx >= annotated.length && annotated.isNotEmpty()) annotated.length - 1 else charIdx
        annotated.getStringAnnotations(tag = TAG_SPOILER, start = probeIdx, end = probeIdx)
          .firstOrNull()
          ?.item
          ?.toIntOrNull()
          ?.let { spoilerId ->
            revealedSpoilers[spoilerId] = !(revealedSpoilers[spoilerId] ?: false)
          }
      }
    }
  } else {
    modifier
  }

  Text(
    text = annotated,
    style = style,
    color = color,
    onTextLayout = { layoutResult = it },
    modifier = tapModifier,
  )
}

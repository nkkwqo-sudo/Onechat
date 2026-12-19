package com.example.ui.viewmodel

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.model.ChatRoom
import com.example.data.model.DecryptedMessage
import com.example.data.model.MessageDeliveryStatus
import com.example.data.model.MessageType
import com.example.data.model.NovaPollMetadataCodec
import com.example.data.model.NovaStickerPackShareCodec
import com.example.data.model.SenderType
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object NotechatPdfExporter {
  private const val PAGE_WIDTH = 595
  private const val PAGE_HEIGHT = 842
  private const val MARGIN_H = 36f
  private const val MARGIN_TOP = 38f
  private const val FOOTER_Y = 816f
  private const val PAGE_BOTTOM = 792f
  private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_H * 2f

  fun exportPdfBytes(
    room: ChatRoom,
    messages: List<DecryptedMessage>,
    currentUserId: String = "",
  ): ByteArray {
    val ordered = messages.sortedBy { it.raw.createdAt?.toDate()?.time ?: 0L }
    val nativePdf = runCatching {
      renderWithAndroidPdfDocument(room, ordered, currentUserId)
    }.getOrNull()
    if (nativePdf != null && nativePdf.isNotEmpty()) {
      return nativePdf
    }
    return buildFallbackPdfBytes(room, ordered)
  }

  private fun renderWithAndroidPdfDocument(
    room: ChatRoom,
    ordered: List<DecryptedMessage>,
    currentUserId: String,
  ): ByteArray {
    val pdf = PdfDocument()
    try {
    val dateFmt = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ru"))
    val headerDateFmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
    val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())

    val cardFillMine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFEFF6FF.toInt() }
    val cardFillOther = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF8FAFC.toInt() }
    val cardFillAi = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF5F3FF.toInt() }
    val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFFE2E8F0.toInt()
      style = Paint.Style.STROKE
      strokeWidth = 1f
    }
    val accentCyanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF06B6D4.toInt() }
    val accentIndigoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4F46E5.toInt() }
    val accentAiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8B5CF6.toInt() }
    val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0F172A.toInt() }
    val datePillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE2E8F0.toInt() }
    val quoteBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0EA5E9.toInt() }

    val brandTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFF38BDF8.toInt()
      textSize = 10f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFFFFFFFF.toInt()
      textSize = 17f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val headerSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFFCBD5E1.toInt()
      textSize = 9.5f
    }
    val dateTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFF334155.toInt()
      textSize = 9.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val senderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFF0369A1.toInt()
      textSize = 10f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val senderOtherPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFF3730A3.toInt()
      textSize = 10f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFF64748B.toInt()
      textSize = 8.5f
    }
    val quoteTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFF475569.toInt()
      textSize = 9f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
    }
    val bodyTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFF0F172A.toInt()
      textSize = 10f
    }
    val reactionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFF334155.toInt()
      textSize = 8.5f
    }
    val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFF94A3B8.toInt()
      textSize = 8.5f
    }

    val chatTitle = room.title.ifBlank { "Чат Notechat" }
    var pageNumber = 1
    var currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
    var canvas: Canvas = currentPage.canvas
    var cursorY = MARGIN_TOP

    fun finishCurrentPage() {
      val footerText = "Notechat • $chatTitle • Стр. $pageNumber"
      canvas.drawText(footerText, MARGIN_H, FOOTER_Y, footerPaint)
      val rightNote = "AES-256-GCM Экспорт"
      val rightW = footerPaint.measureText(rightNote)
      canvas.drawText(rightNote, PAGE_WIDTH - MARGIN_H - rightW, FOOTER_Y, footerPaint)
      pdf.finishPage(currentPage)
    }

    fun ensureSpace(neededHeight: Float) {
      if (cursorY + neededHeight > PAGE_BOTTOM && cursorY > MARGIN_TOP + 12f) {
        finishCurrentPage()
        pageNumber += 1
        currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        canvas = currentPage.canvas
        cursorY = MARGIN_TOP
      }
    }

    // Draw Page 1 Header Card
    val titleLayout = buildStaticLayout(chatTitle, headerTitlePaint, (CONTENT_WIDTH - 28f).toInt())
    val metaLine1 = buildString {
      append("Тип: ${room.parsedType.labelRu}")
      if (room.displayUsername.isNotBlank()) append("  •  ${room.displayUsername}")
      append("  •  Сообщений: ${ordered.size}")
    }
    val metaLine2 = "Экспортировано: ${headerDateFmt.format(Date())}  •  Защита: ${room.encryptionAlgorithm.ifBlank { "AES-256-GCM" }}"
    val headerHeight = 14f + 14f + titleLayout.height + 6f + 13f + 13f + 12f
    val headerRect = RectF(MARGIN_H, cursorY, PAGE_WIDTH - MARGIN_H, cursorY + headerHeight)
    canvas.drawRoundRect(headerRect, 12f, 12f, headerBgPaint)
    canvas.drawRoundRect(
      RectF(MARGIN_H, cursorY, MARGIN_H + 5f, cursorY + headerHeight),
      4f,
      4f,
      accentCyanPaint,
    )
    var hy = cursorY + 18f
    canvas.drawText("NOTECHAT • ИСТОРИЯ ПЕРЕПИСКИ", MARGIN_H + 16f, hy, brandTextPaint)
    hy += 8f
    drawLayoutAt(canvas, titleLayout, MARGIN_H + 16f, hy)
    hy += titleLayout.height + 8f
    canvas.drawText(metaLine1, MARGIN_H + 16f, hy + 8f, headerSubPaint)
    hy += 14f
    canvas.drawText(metaLine2, MARGIN_H + 16f, hy + 8f, headerSubPaint)
    cursorY += headerHeight + 14f

    if (ordered.isEmpty()) {
      val emptyLayout = buildStaticLayout("История сообщений пуста.", bodyTextPaint, CONTENT_WIDTH.toInt())
      drawLayoutAt(canvas, emptyLayout, MARGIN_H, cursorY)
    }

    var lastDayKey: String? = null
    val cal = Calendar.getInstance()

    ordered.forEach { dec ->
      val m = dec.raw
      val createdDate = m.createdAt?.toDate()
      if (createdDate != null) {
        cal.time = createdDate
        val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
        if (dayKey != lastDayKey) {
          lastDayKey = dayKey
          val dayStr = dateFmt.format(createdDate)
          val pillW = dateTextPaint.measureText(dayStr) + 22f
          ensureSpace(28f)
          val px = MARGIN_H + (CONTENT_WIDTH - pillW) / 2f
          canvas.drawRoundRect(RectF(px, cursorY, px + pillW, cursorY + 20f), 10f, 10f, datePillPaint)
          canvas.drawText(dayStr, px + 11f, cursorY + 13.5f, dateTextPaint)
          cursorY += 26f
        }
      }

      val isMine = currentUserId.isNotBlank() && m.senderId == currentUserId && m.senderType == SenderType.USER.name
      val isAi = m.senderType == SenderType.AI.name
      val senderName = m.senderName.ifBlank { "Участник" }
      val senderHeader = buildString {
        append(senderName)
        if (m.forwardedFromName.isNotBlank()) {
          append("  •  переслано от ${m.forwardedFromName}")
        }
      }
      val timeLabel = buildString {
        append(createdDate?.let { timeFmt.format(it) } ?: "—")
        if (m.edited) append(" (ред.)")
        if (isMine) {
          when (m.resolveDeliveryStatus(currentUserId, dec.isPendingWrite)) {
            MessageDeliveryStatus.READ -> append(" ✓✓")
            MessageDeliveryStatus.DELIVERED -> append(" ✓✓")
            MessageDeliveryStatus.SENT -> append(" ✓")
          }
        }
      }

      val bodyString = formatMessageBodyForPdf(dec)
      val innerTextWidth = (CONTENT_WIDTH - 24f).toInt().coerceAtLeast(120)
      val bodyLayout = buildStaticLayout(bodyString, bodyTextPaint, innerTextWidth)

      val quoteText = if (m.replyToPreview.isNotBlank() || m.replyToMessageId.isNotBlank()) {
        val qAuthor = m.replyToSenderName.ifBlank { "Сообщение" }
        val qBody = m.replyToPreview.ifBlank { "..." }
        "Ответ на $qAuthor: $qBody"
      } else {
        ""
      }
      val quoteLayout = if (quoteText.isNotBlank()) {
        buildStaticLayout(quoteText, quoteTextPaint, (innerTextWidth - 10).coerceAtLeast(100))
      } else {
        null
      }

      val reactionsLine = if (m.reactions.isNotEmpty()) {
        m.reactions.entries.joinToString("  ") { (em, users) -> "$em ${users.size}" }
      } else {
        ""
      }
      val reactionsLayout = if (reactionsLine.isNotBlank()) {
        buildStaticLayout("Реакции: $reactionsLine", reactionPaint, innerTextWidth)
      } else {
        null
      }

      val senderRowH = 14f
      val quoteBlockH = quoteLayout?.let { it.height + 6f } ?: 0f
      val reactionsH = reactionsLayout?.let { it.height + 5f } ?: 0f
      val totalCardH = (10f + senderRowH + 4f + quoteBlockH + bodyLayout.height + reactionsH + 9f)
        .coerceAtMost(PAGE_BOTTOM - MARGIN_TOP - 8f)

      ensureSpace(totalCardH + 7f)

      val cardTop = cursorY
      val cardBottom = (cardTop + totalCardH).coerceAtMost(PAGE_BOTTOM)
      val cardRect = RectF(MARGIN_H, cardTop, PAGE_WIDTH - MARGIN_H, cardBottom)
      val fillPaint = when {
        isAi -> cardFillAi
        isMine -> cardFillMine
        else -> cardFillOther
      }
      val stripePaint = when {
        isAi -> accentAiPaint
        isMine -> accentCyanPaint
        else -> accentIndigoPaint
      }
      canvas.drawRoundRect(cardRect, 8f, 8f, fillPaint)
      canvas.drawRoundRect(cardRect, 8f, 8f, cardBorderPaint)
      canvas.drawRoundRect(RectF(MARGIN_H, cardTop, MARGIN_H + 4f, cardBottom), 3f, 3f, stripePaint)

      var y = cardTop + 10f
      val sPaint = if (isMine) senderPaint else senderOtherPaint
      canvas.drawText(senderHeader.take(62), MARGIN_H + 12f, y + 9f, sPaint)
      val timeW = metaPaint.measureText(timeLabel)
      canvas.drawText(timeLabel, PAGE_WIDTH - MARGIN_H - 10f - timeW, y + 9f, metaPaint)
      y += senderRowH + 4f

      if (quoteLayout != null) {
        canvas.drawRect(MARGIN_H + 12f, y, MARGIN_H + 14.5f, y + quoteLayout.height, quoteBarPaint)
        drawLayoutAt(canvas, quoteLayout, MARGIN_H + 20f, y)
        y += quoteLayout.height + 6f
      }

      canvas.save()
      canvas.clipRect(MARGIN_H + 10f, cardTop, PAGE_WIDTH - MARGIN_H - 8f, cardBottom - 4f)
      drawLayoutAt(canvas, bodyLayout, MARGIN_H + 12f, y)
      y += bodyLayout.height + 5f
      if (reactionsLayout != null) {
        drawLayoutAt(canvas, reactionsLayout, MARGIN_H + 12f, y)
      }
      canvas.restore()

      cursorY = cardBottom + 7f
    }

    finishCurrentPage()
    val out = ByteArrayOutputStream()
    pdf.writeTo(out)
    return out.toByteArray()
    } finally {
      runCatching { pdf.close() }
    }
  }

  private fun buildFallbackPdfBytes(
    room: ChatRoom,
    ordered: List<DecryptedMessage>,
  ): ByteArray {
    fun escapePdfAscii(input: String): String =
      input.map { ch ->
        when (ch) {
          '\\' -> "\\\\"
          '(' -> "\\("
          ')' -> "\\)"
          in '\u0020'..'\u007E' -> ch.toString()
          else -> "?"
        }
      }.joinToString("")

    val streamText = buildString {
      append("BT\n/F1 12 Tf\n36 792 Td\n16 TL\n")
      append("(${escapePdfAscii("Notechat PDF Export - ${room.id} (${ordered.size} messages)")}) Tj\n")
      ordered.take(40).forEach { dec ->
        val line = "${dec.raw.senderName.ifBlank { "User" }}: ${formatMessageBodyForPdf(dec)}".take(96)
        append("T* (${escapePdfAscii(line)}) Tj\n")
      }
      append("ET\n")
    }
    val streamBytes = streamText.toByteArray(Charsets.US_ASCII)
    val objects = listOf(
      "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
      "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
      "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
      "4 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n${String(streamBytes, Charsets.US_ASCII)}endstream\nendobj\n",
      "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
    )
    val out = ByteArrayOutputStream()
    out.write("%PDF-1.4\n".toByteArray(Charsets.US_ASCII))
    val offsets = mutableListOf<Int>()
    objects.forEach { obj ->
      offsets += out.size()
      out.write(obj.toByteArray(Charsets.US_ASCII))
    }
    val xrefStart = out.size()
    out.write("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n".toByteArray(Charsets.US_ASCII))
    offsets.forEach { offset ->
      out.write("${offset.toString().padStart(10, '0')} 00000 n \n".toByteArray(Charsets.US_ASCII))
    }
    out.write("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF\n".toByteArray(Charsets.US_ASCII))
    return out.toByteArray()
  }

  private fun formatMessageBodyForPdf(dec: DecryptedMessage): String {
    val m = dec.raw
    if (m.isGifMessage) {
      return "[GIF] ${dec.text.ifBlank { m.mediaFileName }}"
    }
    return when (MessageType.fromRaw(m.messageType)) {
      MessageType.POLL -> buildString {
        val meta = NovaPollMetadataCodec.decode(dec.text)
        val q = NovaPollMetadataCodec.displayQuestion(dec.text, m.pollQuestion)
        val tags = buildList {
          if (meta.isAnonymous) add("Анонимный")
          if (meta.isQuiz) add("Викторина")
          else if (m.pollMultipleChoice) add("Несколько ответов")
          if (meta.isClosed) add("Завершён")
        }.joinToString(" • ")
        append("📊 Опрос: $q")
        if (tags.isNotBlank()) append(" ($tags)")
        val total = m.totalPollVotes()
        m.pollOptions.forEachIndexed { idx, opt ->
          val count = m.optionVoteCount(idx)
          val pct = if (total > 0) (count * 100) / total else 0
          val correctMark = if (meta.isQuiz && meta.quizCorrectIndex == idx) " ✅" else ""
          append("\n  • $opt$correctMark — $pct% ($count)")
        }
        append("\nВсего голосов: $total")
        if (meta.isQuiz && meta.quizExplanation.isNotBlank()) {
          append("\nПояснение: ${meta.quizExplanation}")
        }
      }
      MessageType.VOICE -> {
        val sec = (m.mediaDurationMs / 1000L).coerceAtLeast(0L)
        "[Голосовое сообщение • ${sec / 60}:${(sec % 60).toString().padStart(2, '0')}] ${dec.text}".trim()
      }
      MessageType.VIDEO_NOTE -> "[Видеокружок] ${dec.text}".trim()
      MessageType.IMAGE -> "[Фото${m.mediaFileName.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()}] ${dec.text}".trim()
      MessageType.VIDEO -> "[Видео${m.mediaFileName.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()}] ${dec.text}".trim()
      MessageType.FILE -> "[Файл: ${m.mediaFileName.ifBlank { "вложение" }}] ${dec.text}".trim()
      MessageType.STICKER -> NovaStickerPackShareCodec.formatPreview(m.stickerId, dec.text)
      else -> dec.text.ifBlank { "—" }
    }
  }

  private fun buildStaticLayout(
    text: String,
    paint: TextPaint,
    widthPx: Int,
  ): StaticLayout = StaticLayout.Builder
    .obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(40))
    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
    .setLineSpacing(2f, 1.15f)
    .setIncludePad(false)
    .build()

  private fun drawLayoutAt(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
  }
}

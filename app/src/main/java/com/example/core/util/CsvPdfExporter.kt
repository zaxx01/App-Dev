package com.example.core.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.domain.model.FinancialHealthResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter

object CsvPdfExporter {

    suspend fun writeCsvToUri(
        context: Context,
        uri: Uri,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        wallets: List<WalletEntity>
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val catMap = categories.associateBy { it.id }
            val walletMap = wallets.associateBy { it.id }

            val output = context.contentResolver.openOutputStream(uri)
                ?: error("Tidak dapat membuka lokasi file CSV")

            output.use { stream ->
                OutputStreamWriter(stream, Charsets.UTF_8).use { writer ->
                    // UTF-8 BOM for proper Excel compatibility in Indonesian locale
                    writer.write("\uFEFF")
                    writer.write("Tanggal,Jenis,Judul,Kategori,Dompet,Dompet Tujuan,Nominal (IDR),Deskripsi,Catatan\n")
                    transactions.sortedByDescending { it.timestamp }.forEach { tx ->
                        val dateStr = DateUtils.formatDateTime(tx.timestamp)
                        val typeStr = when (tx.type) {
                            "INCOME" -> "Pemasukan"
                            "EXPENSE" -> "Pengeluaran"
                            else -> "Transfer"
                        }
                        val catName = tx.categoryId?.let { catMap[it]?.name } ?: "-"
                        val walletName = walletMap[tx.walletId]?.name ?: "-"
                        val destName = tx.destinationWalletId?.let { walletMap[it]?.name } ?: "-"
                        writer.write(
                            listOf(
                                csvEscape(dateStr),
                                csvEscape(typeStr),
                                csvEscape(tx.title),
                                csvEscape(catName),
                                csvEscape(walletName),
                                csvEscape(destName),
                                tx.amount.toString(),
                                csvEscape(tx.description),
                                csvEscape(tx.notes)
                            ).joinToString(",") + "\n"
                        )
                    }
                }
            }
            transactions.size
        }
    }

    suspend fun writePdfToUri(
        context: Context,
        uri: Uri,
        periodLabel: String,
        totalBalance: Long,
        totalIncome: Long,
        totalExpense: Long,
        health: FinancialHealthResult,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        wallets: List<WalletEntity>
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val catMap = categories.associateBy { it.id }
            val walletMap = wallets.associateBy { it.id }

            val doc = PdfDocument()
            val pageWidth = 595 // A4 pt
            val pageHeight = 842
            var pageNumber = 1

            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas: Canvas = page.canvas

            val headerPaint = Paint().apply {
                color = Color.rgb(6, 78, 59)
                style = Paint.Style.FILL
            }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 22f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val subHeaderPaint = Paint().apply {
                color = Color.rgb(209, 250, 229)
                textSize = 11f
                isAntiAlias = true
            }
            val sectionPaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 13f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(51, 65, 85)
                textSize = 10f
                isAntiAlias = true
            }
            val boldBodyPaint = Paint(bodyPaint).apply {
                isFakeBoldText = true
                color = Color.rgb(15, 23, 42)
            }
            val dividerPaint = Paint().apply {
                color = Color.rgb(226, 232, 240)
                strokeWidth = 1f
            }

            // Header Banner
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 96f, headerPaint)
            canvas.drawText("PennyTrack", 36f, 44f, titlePaint)
            canvas.drawText("Laporan Keuangan Pribadi • Periode: $periodLabel", 36f, 68f, subHeaderPaint)
            canvas.drawText("Dicetak: ${DateUtils.formatDateTime(System.currentTimeMillis())}", 36f, 84f, subHeaderPaint)

            var y = 124f

            // Summary section
            canvas.drawText("Ringkasan Keuangan", 36f, y, sectionPaint)
            y += 18f
            canvas.drawText("Total Saldo Dompet: ${CurrencyFormatter.formatIdr(totalBalance)}", 36f, y, boldBodyPaint)
            y += 15f
            canvas.drawText("Total Pemasukan: ${CurrencyFormatter.formatIdr(totalIncome)}", 36f, y, bodyPaint)
            canvas.drawText("Total Pengeluaran: ${CurrencyFormatter.formatIdr(totalExpense)}", 260f, y, bodyPaint)
            y += 15f
            canvas.drawText("Selisih Arus Kas: ${CurrencyFormatter.formatIdr(totalIncome - totalExpense, showSign = true)}", 36f, y, boldBodyPaint)
            y += 22f
            canvas.drawLine(36f, y, (pageWidth - 36).toFloat(), y, dividerPaint)
            y += 20f

            // Health Analysis
            canvas.drawText("Analisis Kesehatan Keuangan", 36f, y, sectionPaint)
            y += 18f
            canvas.drawText("Status: ${health.status.label}   •   Skor: ${health.score}/100", 36f, y, boldBodyPaint)
            y += 16f
            wrapText(health.summary, 86).forEach { line ->
                canvas.drawText(line, 36f, y, bodyPaint)
                y += 14f
            }
            y += 10f
            canvas.drawLine(36f, y, (pageWidth - 36).toFloat(), y, dividerPaint)
            y += 20f

            // Transactions table header
            canvas.drawText("Daftar Transaksi (${transactions.size} catatan)", 36f, y, sectionPaint)
            y += 18f
            canvas.drawText("Tanggal", 36f, y, boldBodyPaint)
            canvas.drawText("Keterangan", 118f, y, boldBodyPaint)
            canvas.drawText("Kategori", 300f, y, boldBodyPaint)
            canvas.drawText("Dompet", 390f, y, boldBodyPaint)
            canvas.drawText("Nominal", 475f, y, boldBodyPaint)
            y += 6f
            canvas.drawLine(36f, y, (pageWidth - 36).toFloat(), y, dividerPaint)
            y += 14f

            transactions.sortedByDescending { it.timestamp }.take(250).forEach { tx ->
                if (y > pageHeight - 48) {
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 48f
                    canvas.drawText("Daftar Transaksi (Lanjutan - Hal $pageNumber)", 36f, y, sectionPaint)
                    y += 20f
                }

                val prefix = when (tx.type) {
                    "INCOME" -> "+"
                    "EXPENSE" -> "-"
                    else -> "⇄ "
                }
                val colorPaint = Paint(bodyPaint).apply {
                    color = when (tx.type) {
                        "INCOME" -> Color.rgb(5, 150, 105)
                        "EXPENSE" -> Color.rgb(220, 38, 38)
                        else -> Color.rgb(37, 99, 235)
                    }
                    isFakeBoldText = true
                }

                canvas.drawText(DateUtils.formatShortDate(tx.timestamp), 36f, y, bodyPaint)
                canvas.drawText(tx.title.take(28), 118f, y, bodyPaint)
                canvas.drawText((tx.categoryId?.let { catMap[it]?.name } ?: "-").take(14), 300f, y, bodyPaint)
                canvas.drawText((walletMap[tx.walletId]?.name ?: "-").take(14), 390f, y, bodyPaint)
                canvas.drawText("$prefix${CurrencyFormatter.formatIdr(tx.amount)}", 470f, y, colorPaint)
                y += 16f
            }

            doc.finishPage(page)

            val output = context.contentResolver.openOutputStream(uri)
                ?: error("Tidak dapat membuka lokasi file PDF")
            output.use { doc.writeTo(it) }
            doc.close()
            transactions.size
        }
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (w in words) {
            if (current.length + w.length + 1 > maxChars) {
                lines += current.toString()
                current = StringBuilder(w)
            } else {
                if (current.isNotEmpty()) current.append(' ')
                current.append(w)
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        return lines
    }
}

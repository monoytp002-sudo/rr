package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object QrCodeGenerator {

    fun buildTableUrl(baseUrl: String, tableCode: String): String {
        val cleanBase = baseUrl.trim().trimEnd('/').ifBlank { "https://demobistro.app/order" }
        val encodedCode = Uri.encode(tableCode)
        return "$cleanBase?table=$encodedCode"
    }

    /**
     * Generates a crisp high-contrast scannable QR code Bitmap using ZXing.
     */
    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        val darkInk = Color.parseColor("#1E1915")
        val white = Color.WHITE
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) darkInk else white
            }
        }
        return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }

    /**
     * Generates a styled printable table QR tent card bitmap containing:
     * Restaurant Name, Table Number/Name, Scannable QR code, and instructions.
     */
    fun generatePrintableCardBitmap(
        restaurantName: String,
        tableDisplayName: String,
        url: String
    ): Bitmap {
        val width = 900
        val height = 1240
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Outer ivory background
        canvas.drawColor(Color.parseColor("#FAF7F2"))

        // Outer crisp rounded card
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D05C05")
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        val cardRect = RectF(48f, 48f, width - 48f, height - 48f)
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)
        canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

        // Header amber band
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D05C05")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(80f, 80f, width - 80f, 240f), 32f, 32f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 58f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(restaurantName.take(22), width / 2f, 180f, titlePaint)

        // Table name pill
        val tablePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E1915")
            textSize = 72f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(tableDisplayName, width / 2f, 360f, tablePaint)

        // Subtle divider line
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E7DFD3")
            strokeWidth = 4f
        }
        canvas.drawLine(180f, 400f, width - 180f, 400f, dividerPaint)

        // QR Frame & QR Bitmap
        val qrSize = 520
        val qrLeft = (width - qrSize) / 2f
        val qrTop = 450f
        val qrBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FAF7F2")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(qrLeft - 24f, qrTop - 24f, qrLeft + qrSize + 24f, qrTop + qrSize + 24f),
            28f,
            28f,
            qrBgPaint
        )
        val qrBitmap = generateQrBitmap(url, qrSize)
        canvas.drawBitmap(qrBitmap, qrLeft, qrTop, null)
        qrBitmap.recycle()

        // Instructions
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E1915")
            textSize = 40f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Scan to View Menu & Order", width / 2f, 1075f, subPaint)

        val urlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B6259")
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(url.take(46), width / 2f, 1130f, urlPaint)

        return bitmap
    }

    /**
     * Saves PNG card to device Pictures/DemoBistro via MediaStore (zero broad storage permissions).
     */
    fun saveCardPngToGallery(
        context: Context,
        restaurantName: String,
        tableDisplayName: String,
        tableCode: String,
        url: String
    ): Result<String> = runCatching {
        val bitmap = generatePrintableCardBitmap(restaurantName, tableDisplayName, url)
        val filename = "QR_${tableCode}_${System.currentTimeMillis()}.png"
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/DemoBistro")
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: throw IllegalStateException("Could not create MediaStore image entry.")
        resolver.openOutputStream(uri)?.use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        } ?: throw IllegalStateException("Could not open output stream.")
        bitmap.recycle()
        filename
    }

    /**
     * Shares the QR card PNG using FileProvider and Android share sheet.
     */
    fun shareQrCard(
        context: Context,
        restaurantName: String,
        tableDisplayName: String,
        tableCode: String,
        url: String
    ): Result<Unit> = runCatching {
        val bitmap = generatePrintableCardBitmap(restaurantName, tableDisplayName, url)
        val cacheDir = File(context.cacheDir, "qr_codes").apply { mkdirs() }
        val file = File(cacheDir, "qr_${tableCode}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$restaurantName — $tableDisplayName\nOrder here: $url")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share $tableDisplayName QR Card"))
    }

    /**
     * Launches Android's native Print dialog with a clean full-page table QR tent card.
     */
    fun printQrCard(
        context: Context,
        restaurantName: String,
        tableDisplayName: String,
        url: String
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "$restaurantName - $tableDisplayName QR"
        val cardBitmap = generatePrintableCardBitmap(restaurantName, tableDisplayName, url)

        printManager.print(
            jobName,
            object : PrintDocumentAdapter() {
                private var pdfBytes: ByteArray? = null

                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: android.os.CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: android.os.Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val doc = android.graphics.pdf.PdfDocument()
                    val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create()
                    val page = doc.startPage(pageInfo)
                    val dest = RectF(48f, 48f, 547f, 740f)
                    page.canvas.drawBitmap(cardBitmap, null, dest, null)
                    doc.finishPage(page)
                    val baos = java.io.ByteArrayOutputStream()
                    doc.writeTo(baos)
                    doc.close()
                    pdfBytes = baos.toByteArray()

                    val info = PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out android.print.PageRange>,
                    destination: android.os.ParcelFileDescriptor,
                    cancellationSignal: android.os.CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    val bytes = pdfBytes
                    if (bytes == null) {
                        callback.onWriteFailed("PDF generation failed")
                        return
                    }
                    runCatching {
                        val out: OutputStream = FileOutputStream(destination.fileDescriptor)
                        out.use { it.write(bytes) }
                    }.onSuccess {
                        callback.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                    }.onFailure { err ->
                        callback.onWriteFailed(err.message)
                    }
                }

                override fun onFinish() {
                    if (!cardBitmap.isRecycled) cardBitmap.recycle()
                }
            },
            null
        )
    }
}

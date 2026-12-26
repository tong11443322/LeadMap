package com.leadmap.app.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.leadmap.app.domain.model.SavedLead
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LeadCsvExporter @Inject constructor(
    @ApplicationContext private val context: Context
) {
    /**
     * Generates a UTF-8 with BOM CSV file so Microsoft Excel renders Thai characters properly.
     */
    fun buildCsvContent(leads: List<SavedLead>): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return buildString {
            // UTF-8 BOM for Excel Thai compatibility
            append('\uFEFF')
            appendLine("ชื่อธุรกิจ,หมวดหมู่,สถานะการขาย,เบอร์โทรศัพท์,เว็บไซต์,คะแนน,จำนวนรีวิว,ที่อยู่,ละติจูด,ลองจิจูด,ผู้ให้บริการแผนที่,บันทึกช่วยจำ,วันที่อัปเดต")
            leads.forEach { lead ->
                val p = lead.place
                val row = listOf(
                    p.name,
                    p.category,
                    lead.status.labelTh,
                    p.phone.orEmpty(),
                    p.website.orEmpty(),
                    p.rating?.let { String.format(Locale.US, "%.1f", it) }.orEmpty(),
                    p.reviewCount.toString(),
                    p.address,
                    String.format(Locale.US, "%.6f", p.lat),
                    String.format(Locale.US, "%.6f", p.lng),
                    p.providerSource.displayName,
                    lead.notes,
                    dateFormat.format(Date(lead.updatedAt))
                )
                appendLine(row.joinToString(",") { escapeCsv(it) })
            }
        }
    }

    suspend fun exportAndCreateShareIntent(leads: List<SavedLead>): Intent = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val csvFile = File(exportDir, "leadmap_leads_$timestamp.csv")
        csvFile.writeText(buildCsvContent(leads), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )

        Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "รายชื่อธุรกิจ LeadMap ($timestamp)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun escapeCsv(value: String): String {
        val normalized = value.replace("\r\n", " ").replace("\n", " ").replace("\r", " ")
        return if (normalized.contains(',') || normalized.contains('"')) {
            "\"${normalized.replace("\"", "\"\"")}\""
        } else {
            normalized
        }
    }
}

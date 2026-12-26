package com.example.calendario

import org.junit.Test
import java.io.File

class HistoryNormalizationTest {

    @Test
    fun normalizeHistoryFile() {
        val f1 = File("src/main/assets/history.txt")
        val f2 = File("app/src/main/assets/history.txt")
        val file = when {
            f1.exists() -> f1
            f2.exists() -> f2
            else -> File(System.getProperty("user.dir"), "src/main/assets/history.txt")
        }

        if (!file.exists()) return

        val lines = file.readLines()
        val newLines = lines.map { line ->
            formatHistoryLineStatic(line)
        }
        val text = newLines.joinToString("\n") + "\n"
        file.writeText(text)

        val scratchDir = File("C:/Users/onso9/AppData/Local/Google/AndroidStudio2026.1.4/projects/calendario.581ba575/.artifacts/ce7789ca-3b3a-4bea-8c0d-8e6738753bc4/scratch")
        scratchDir.mkdirs()
        File(scratchDir, "normalized_history.txt").writeText(text)
        println("Successfully normalized history.txt")
    }

    private fun formatHistoryLineStatic(line: String): String {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return ""

        val dateRegex = Regex("^(\\d{4})-(\\d{2})-(\\d{2})\\s*-\\s*(.*)$")
        val match = dateRegex.matchEntire(trimmed)
        if (match != null) {
            val year = match.groupValues[1]
            val month = match.groupValues[2]
            val day = match.groupValues[3]
            val rest = match.groupValues[4].trim()
            val shortYear = if (year.length == 4) year.substring(2) else year
            val formattedDate = "$day/$month/$shortYear"

            if (rest.startsWith("v", ignoreCase = true)) {
                val spaceIdx = rest.indexOf(' ')
                if (spaceIdx != -1) {
                    val version = rest.substring(0, spaceIdx)
                    val desc = rest.substring(spaceIdx + 1).trim()
                    return "$version - $formattedDate $desc"
                } else {
                    return "$rest - $formattedDate"
                }
            } else {
                return "$rest - $formattedDate"
            }
        }
        return trimmed
    }
}

package id.djawa.hrdtools.util

import id.djawa.hrdtools.data.ParticipantEntity

object CsvParticipants {
    data class ImportResult(val rows: List<ParticipantEntity>, val rejected: Int)

    fun export(rows: List<ParticipantEntity>): ByteArray = buildString {
        appendLine("code,name,position,department,batch,email,notes")
        rows.forEach { participant ->
            appendLine(
                listOf(
                    participant.code,
                    participant.name,
                    participant.position,
                    participant.department,
                    participant.batch,
                    participant.email,
                    participant.notes
                ).joinToString(",") { cell(it) }
            )
        }
    }.toByteArray(Charsets.UTF_8)

    fun parse(text: String): ImportResult {
        require(text.length <= 3_000_000) { "File CSV melebihi batas 3 MB." }
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').lines().filter { it.isNotBlank() }
        require(lines.isNotEmpty()) { "File CSV kosong." }
        val header = parseLine(lines.first()).map { it.trim().lowercase() }
        val required = setOf("name")
        require(header.containsAll(required)) { "Header CSV wajib memiliki kolom name." }
        val index = header.withIndex().associate { it.value to it.index }
        var rejected = 0
        val rows = lines.drop(1).mapNotNull { line ->
            val cells = parseLine(line)
            fun value(key: String): String = index[key]?.let { cells.getOrNull(it) }.orEmpty().trim()
            val name = value("name").take(150)
            if (name.isBlank()) {
                rejected++
                null
            } else {
                ParticipantEntity(
                    code = value("code").take(50).ifBlank { "IMP-${System.nanoTime().toString().takeLast(8)}" },
                    name = name,
                    position = value("position").take(150),
                    department = value("department").take(150),
                    batch = value("batch").take(100),
                    email = value("email").take(200),
                    notes = value("notes").take(2_000)
                )
            }
        }
        require(rows.size <= 10_000) { "Maksimal 10.000 peserta per impor." }
        return ImportResult(rows, rejected)
    }

    private fun cell(value: String): String = "\"${value.replace("\"", "\"\"")}\""

    private fun parseLine(line: String): List<String> {
        val values = mutableListOf<String>()
        val current = StringBuilder()
        var quoted = false
        var index = 0
        while (index < line.length) {
            val char = line[index]
            when {
                char == '"' && quoted && index + 1 < line.length && line[index + 1] == '"' -> {
                    current.append('"')
                    index++
                }
                char == '"' -> quoted = !quoted
                char == ',' && !quoted -> {
                    values += current.toString()
                    current.clear()
                }
                else -> current.append(char)
            }
            index++
        }
        values += current.toString()
        return values
    }
}

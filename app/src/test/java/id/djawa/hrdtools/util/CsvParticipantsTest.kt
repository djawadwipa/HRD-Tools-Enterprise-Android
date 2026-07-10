package id.djawa.hrdtools.util

import org.junit.Assert.assertEquals
import org.junit.Test

class CsvParticipantsTest {
    @Test fun parsesQuotedComma() {
        val csv = "code,name,position,department,batch,email,notes\n\"P,2\",\"Budi Santoso\",HR,People,B2,b@c.com,\"note, with comma\""
        val result = CsvParticipants.parse(csv)
        assertEquals(1, result.rows.size)
        assertEquals("P,2", result.rows.first().code)
        assertEquals("note, with comma", result.rows.first().notes)
    }
}

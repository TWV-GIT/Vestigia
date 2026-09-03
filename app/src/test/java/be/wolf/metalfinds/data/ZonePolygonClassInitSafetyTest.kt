package be.wolf.metalfinds.data

import org.junit.Assert.assertTrue
import org.junit.Test

class ZonePolygonClassInitSafetyTest {

    @Test
    fun `zone polygon parsing path is resilient to regex-like malformed payloads`() {
        val payload = """
            [{"lat":50.0,"lng":4.0},{"lat":50.1,"lng":4.1},
            {"lat":50.2,"lng":4.2,"note":"([a-z]+){999999}"},
            {"latitude":50.3,"longitude":4.3},
            {"lat":oops,"lng":4.4}
        """.trimIndent().replace("\n", "")

        val result = runCatching { ZonePolygon.fromJson(payload) }

        assertTrue("ZonePolygon.fromJson should not throw during class init or parse", result.isSuccess)
        assertTrue(result.getOrNull()?.isNotEmpty() == true)
    }
}

package run.aam.alcubierre.deeplink.processor

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PatternsTest {

    @Test
    fun `valid patterns`() {
        assertNull(patternError("scheme://host"))
        assertNull(patternError("scheme://host/{id}/details/{tab}"))
        assertNull(patternError("https://host/{_}/details"))
        assertNull(patternError("{scheme}://{host}/{id}/"))
    }

    @Test
    fun `ignored placeholder may repeat`() {
        assertNull(patternError("scheme://host/{_}/{_}/{id}"))
    }

    @Test
    fun `repeated placeholder is an error`() {
        val error = assertNotNull(patternError("scheme://host/{id}/{tab}/{id}"))
        assertContains(error, "repeats placeholders \"id\"")
    }

    @Test
    fun `placeholder inside a segment is an error`() {
        val patterns = listOf(
            "scheme://host/item-{id}",
            "scheme://host/{id}.html",
            "scheme://host/{a}-{b}",
            "scheme://host/{}/{id}",
            "scheme://host/{id"
        )
        for (pattern in patterns) {
            val error = assertNotNull(patternError(pattern), pattern)
            assertContains(error, "invalid segment")
        }
    }

    @Test
    fun `query part is an error`() {
        val error = assertNotNull(patternError("scheme://host/{id}?ref={ref}"))
        assertContains(error, "query part")
    }

    @Test
    fun `fragment is an error`() {
        val error = assertNotNull(patternError("scheme://host/{id}#section"))
        assertContains(error, "fragment")
    }

    @Test
    fun `placeholders skip the ignored one`() {
        assertEquals(listOf("id", "tab"), "scheme://{_}/{id}/{_}/{tab}".placeholders())
    }
}

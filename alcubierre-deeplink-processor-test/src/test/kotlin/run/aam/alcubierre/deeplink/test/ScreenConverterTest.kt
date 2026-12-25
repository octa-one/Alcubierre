package run.aam.alcubierre.deeplink.test

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.math.BigDecimal

class ScreenConverterTest {

    @Test
    fun `annotated object`() {
        assertEquals(
            ObjectScreen,
            ObjectScreenConverter().convert(mapOf("id" to "1"))
        )
    }

    @Test
    fun `basic types conversion`() {
        assertEquals(
            BasicConversionScreen(
                a = "a",
                b = 129,
                c = 3.toByte(),
                d = 123L,
                e = 1.toShort(),
                f = 4f,
                g = 1.2,
                h = true,
                i = BigDecimal.TEN
            ),
            BasicConversionScreenConverter().convert(
                mapOf(
                    "a" to "a",
                    "b" to "129",
                    "c" to "3",
                    "d" to "123",
                    "e" to "1",
                    "f" to "4f",
                    "g" to "1.2",
                    "h" to "true",
                    "i" to "10"
                )
            )
        )
    }

    @Test
    fun `char conversion`() {
        val converter = CharScreenConverter()

        assertEquals(CharScreen('x', 'y'), converter.convert(mapOf("a" to "x", "b" to "y")))
        assertEquals(CharScreen('x', 'b'), converter.convert(mapOf("a" to "x")))
        assertThrows(IllegalArgumentException::class.java) { converter.convert(mapOf("a" to "xy")) }
    }

    @Test
    fun `enum in params`() {
        assertEquals(
            EnumScreen(EnumScreen.Mode.A),
            EnumScreenConverter().convert(mapOf("mode" to "A"))
        )
    }

    @Test
    fun `custom param name`() {
        assertEquals(
            CustomNamedScreen("guid"),
            CustomNamedScreenConverter().convert(mapOf("_ID" to "guid"))
        )
    }

    @Test
    fun `screen with default parameters, that not contains in deeplink`() {
        assertEquals(
            DefaultParamScreen("name", listOf(1)),
            DefaultParamScreenConverter().convert(mapOf("name" to "name"))
        )
    }

    @Test
    fun `screen with default parameters, that exists in deeplink`() {
        // query parameter names are lowercased, so lastName is looked up as lastname
        assertEquals(
            ReflectionScreen("defaultName", "last", "123", "456", null),
            ReflectionScreenConverter().convert(mapOf("lastname" to "last"))
        )
    }

    @Test
    fun `screen with nullable parameters`() {
        assertEquals(
            NullableScreen(null, null, null, null, null, null, null, null),
            NullableScreenConverter().convert(emptyMap())
        )
    }

    @Test
    fun `screen with nullable default parameters`() {
        assertEquals(
            NullableWithDefaultScreen(
                a = "default",
                b = 1,
                c = 2,
                d = 3,
                e = 4,
                f = 5f,
                g = 6.0,
                h = false
            ),
            NullableWithDefaultScreenConverter().convert(emptyMap())
        )
    }

    @Test
    fun `screen with multiple patterns`() {
        // the first converter is generated for templates "scheme://host/{id}" and "https://host/{id}"
        assertEquals(
            MultiplePatternScreen("1"),
            MultiplePatternScreenConverter().convert(mapOf("id" to "1"))
        )

        // the second converter is generated for the template "scheme://host"
        assertEquals(
            MultiplePatternScreen("default"),
            MultiplePatternScreenConverter1().convert(emptyMap())
        )
    }

    @Test
    fun `ignored placeholder is not read by the converter`() {
        assertEquals(
            IgnoredPlaceholderScreen("1"),
            IgnoredPlaceholderScreenConverter().convert(mapOf("id" to "1"))
        )
    }

    @Test
    fun `nullable primitive stays null when the constructor is called via reflection`() {
        assertEquals(
            NullablePrimitiveScreen(a = null, b = 1),
            NullablePrimitiveScreenConverter().convert(emptyMap())
        )
    }

    @Test
    fun `query parameters`() {
        assertEquals(
            QueryScreen(ref = "external", utmSource = "email", camelCase = "value"),
            QueryScreenConverter().convert(
                mapOf("ref" to "external", "utm_source" to "email", "camelcase" to "value")
            )
        )
    }

    @Test
    fun `query parameters are optional`() {
        assertEquals(
            QueryScreen(ref = null, utmSource = null, camelCase = "default"),
            QueryScreenConverter().convert(emptyMap())
        )
    }

    @Test
    fun `query parameter is available in every group of patterns`() {
        // the first converter is generated for the template "scheme://host/mixed/{id}"
        assertEquals(
            MixedScreen(id = "1", ref = "external"),
            MixedScreenConverter().convert(mapOf("id" to "1", "ref" to "external"))
        )

        // the second converter is generated for the template "scheme://host/mixed"
        assertEquals(
            MixedScreen(id = "defaultId", ref = "external"),
            MixedScreenConverter1().convert(mapOf("ref" to "external"))
        )
    }
}

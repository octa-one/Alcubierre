package run.aam.alcubierre.deeplink.test

import alcubierre.codegen.AlcubierreDeeplinkProcessorTestDeeplinkRegistry
import kotlin.test.Test
import kotlin.test.assertEquals

class DeeplinkRegistryTest {

    private val converters = AlcubierreDeeplinkProcessorTestDeeplinkRegistry().screenConverters

    @Test
    fun `annotation imported with an alias is processed`() {
        assertEquals(
            AliasScreen("1", utmSource = "push"),
            converters.getValue("scheme://host/alias/{ID}").convert(mapOf("ID" to "1", "utm_source" to "push"))
        )
    }

    @Test
    fun `every type from the allowed types list is accepted`() {
        assertEquals(
            OtherTarget("1"),
            converters.getValue("scheme://host/other/{id}").convert(mapOf("id" to "1"))
        )
    }
}

package run.aam.alcubierre.deeplink

import run.aam.alcubierre.deeplink.processor.api.ScreenConverter

class TestScreenConverter(
    private val name: String
) : ScreenConverter {

    override fun convert(_from: Map<String, String>): Any =
        TestScreen(name, _from)
}

data class TestScreen(
    val name: String,
    val params: Map<String, String>
)
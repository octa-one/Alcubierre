package run.aam.alcubierre.deeplink

import android.net.Uri
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import run.aam.alcubierre.deeplink.processor.api.DeeplinkRegistry
import run.aam.alcubierre.deeplink.processor.api.ScreenConverter
import run.aam.alcubierre.screen.deeplinkUri
import run.aam.alcubierre.screen.extra.ExtrasContainer
import run.aam.alcubierre.screen.extra.LazyExtrasContainer
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class DefaultDeeplinkResolverTest {

    private val registry = registryOf("scheme://host/feature/{id}" to TestScreenConverter("feature"))

    @Test
    fun `default factory reads the link as is`() {
        val resolver = DefaultDeeplinkResolver(listOf(registry))

        val result = resolver.resolve(Uri.parse("scheme://host/feature/42?ref=email"))

        assertEquals(
            TestScreen("feature", mapOf("id" to "42", "ref" to "email")),
            result.getOrThrow()
        )
    }

    @Test
    fun `custom factory prepares the link before matching`() {
        val resolver = DefaultDeeplinkResolver(listOf(registry)) { uri ->
            val origin = DefaultDeeplinkRequestFactory.create(uri)
            object : DeeplinkRequest by origin {
                override val query = RenamingQueryPart(origin.query, from = "legacy_ref", to = "ref")
            }
        }

        val result = resolver.resolve(Uri.parse("scheme://host/feature/42?legacy_ref=email"))

        assertEquals(
            TestScreen("feature", mapOf("id" to "42", "ref" to "email")),
            result.getOrThrow()
        )
    }

    @Test
    fun `extras keep the original link, not the prepared one`() {
        val target = ExtrasTarget()
        val registry = registryOf("scheme://host/feature/{id}" to converterOf(target))
        val resolver = DefaultDeeplinkResolver(listOf(registry)) { uri ->
            val origin = DefaultDeeplinkRequestFactory.create(uri)
            object : DeeplinkRequest by origin {
                override val query = RenamingQueryPart(origin.query, from = "legacy_ref", to = "ref")
            }
        }
        val incoming = Uri.parse("scheme://host/feature/42?legacy_ref=email")

        resolver.resolve(incoming).getOrThrow()

        assertEquals(incoming, target.deeplinkUri)
    }

    @Test
    fun `host placeholder keeps its case`() {
        val registry = registryOf("scheme://{ID}/details" to TestScreenConverter("feature"))
        val resolver = DefaultDeeplinkResolver(listOf(registry))

        val result = resolver.resolve(Uri.parse("SCHEME://host/details"))

        assertEquals(TestScreen("feature", mapOf("ID" to "host")), result.getOrThrow())
    }

    private class ExtrasTarget : ExtrasContainer by LazyExtrasContainer()

    private fun registryOf(vararg entries: Pair<String, ScreenConverter>) = object : DeeplinkRegistry {
        override val screenConverters: Map<String, ScreenConverter> = entries.toMap()
    }

    private fun converterOf(target: Any) = object : ScreenConverter {
        override fun convert(_from: Map<String, String>): Any = target
    }

    /**
     * Example of link preparation: renaming an outdated parameter before matching.
     */
    private class RenamingQueryPart(
        private val origin: DeeplinkRequest.QueryPart,
        private val from: String,
        private val to: String
    ) : DeeplinkRequest.QueryPart {

        override val names: Set<String>
            get() = origin.names.mapTo(LinkedHashSet(origin.names.size)) { if (it == from) to else it }

        override fun get(name: String): String? =
            origin[if (name == to) from else name]
    }
}

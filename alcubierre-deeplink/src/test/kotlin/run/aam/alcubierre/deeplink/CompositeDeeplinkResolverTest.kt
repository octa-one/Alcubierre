package run.aam.alcubierre.deeplink

import android.net.Uri
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

@RunWith(RobolectricTestRunner::class)
class CompositeDeeplinkResolverTest {

    private val uri = Uri.parse("scheme://host")
    private val firstError = IllegalArgumentException("first")
    private val secondError = IllegalArgumentException("second")

    @Test
    fun `first successful result wins`() {
        val resolver = CompositeDeeplinkResolver(
            { Result.success("first") },
            { error("Must not be called") }
        )

        assertEquals("first", resolver.resolve(uri).getOrThrow())
    }

    @Test
    fun `next resolver is used when the previous one fails`() {
        val resolver = CompositeDeeplinkResolver(
            { Result.failure(firstError) },
            { Result.success("second") }
        )

        assertEquals("second", resolver.resolve(uri).getOrThrow())
    }

    @Test
    fun `unknown link fails with errors of all resolvers`() {
        val resolver = CompositeDeeplinkResolver(
            { Result.failure(firstError) },
            { Result.failure(secondError) }
        )

        val error = resolver.resolve(uri).exceptionOrNull()

        assertSame(firstError, error)
        assertEquals(listOf<Throwable>(secondError), firstError.suppressedExceptions)
    }

    @Test
    fun `empty list of resolvers is not allowed`() {
        assertFailsWith<IllegalArgumentException> { CompositeDeeplinkResolver(emptyList()) }
    }
}

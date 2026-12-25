package run.aam.alcubierre.deeplink.internal

import android.net.Uri
import run.aam.alcubierre.deeplink.DeeplinkRoute
import java.util.Locale

/**
 * [run.aam.alcubierre.deeplink.DeeplinkRoute] based on [android.net.Uri].
 */
internal data class UriDeeplinkRoute(
    private val uri: Uri
) : DeeplinkRoute {

    override val segments: List<String> = uri.deeplinkSegments()

    override fun toString(): String = uri.toString()
}

/**
 * Scheme, host and path segments become segments.
 * Scheme and host are lowercased because they are case-insensitive in a URI.
 * Placeholders keep their case, since their names are case-sensitive.
 */
internal fun Uri.deeplinkSegments(): List<String> = buildList(pathSegments.size + 2) {
    add(requireNotNull(scheme).lowercaseUnlessPlaceholder())
    val host = host
    require(!host.isNullOrEmpty())
    add(host.lowercaseUnlessPlaceholder())
    addAll(pathSegments)
}

private fun String.lowercaseUnlessPlaceholder(): String =
    if (isPlaceholder()) this else lowercase(Locale.US)

package run.aam.alcubierre.deeplink.internal

import android.net.Uri
import run.aam.alcubierre.deeplink.DeeplinkRequest

/**
 * [run.aam.alcubierre.deeplink.DeeplinkRequest] based on [android.net.Uri].
 */
internal data class UriDeeplinkRequest(
    private val uri: Uri
) : DeeplinkRequest {

    override val segments: List<String> = uri.deeplinkSegments()
    override val query: DeeplinkRequest.QueryPart = UriQueryPart(uri)

    override fun toString(): String = uri.toString()

    private class UriQueryPart(val uri: Uri) : DeeplinkRequest.QueryPart {

        override val names: Set<String>
            get() = uri.queryParameterNames

        override operator fun get(name: String): String? =
            uri.getQueryParameter(name)
    }
}

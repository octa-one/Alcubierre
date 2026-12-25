package run.aam.alcubierre.deeplink

import android.net.Uri
import run.aam.alcubierre.deeplink.internal.UriDeeplinkRequest

/**
 * Factory of [DeeplinkRequest] for an incoming link.
 *
 * Allows preparing the link before matching: rename outdated parameters, drop service ones,
 * support a custom query format, convert host or path segments to a canonical form.
 *
 * The factory does not change the original [Uri], so the screen extras
 * (see [run.aam.alcubierre.screen.deeplinkUri]) contain exactly what was received.
 * If the link is rewritten before calling [DefaultDeeplinkResolver.resolve] instead,
 * the extras contain the rewritten link.
 *
 * Usually it is enough to replace reading of the query and delegate the rest to the default implementation:
 * ```
 * DefaultDeeplinkResolver(registries) { uri ->
 *     val origin = DefaultDeeplinkRequestFactory.create(uri)
 *     object : DeeplinkRequest by origin {
 *         override val query = MyQueryPart(origin.query)
 *     }
 * }
 * ```
 *
 * @see DefaultDeeplinkRequestFactory
 */
public fun interface DeeplinkRequestFactory {

    /**
     * Create [DeeplinkRequest] for the incoming link [uri].
     */
    public fun create(uri: Uri): DeeplinkRequest
}

/**
 * Default implementation of [DeeplinkRequestFactory].
 * Scheme, host and path segments become segments of the link, the query is read from the link as is.
 */
public object DefaultDeeplinkRequestFactory : DeeplinkRequestFactory {

    override fun create(uri: Uri): DeeplinkRequest = UriDeeplinkRequest(uri)
}

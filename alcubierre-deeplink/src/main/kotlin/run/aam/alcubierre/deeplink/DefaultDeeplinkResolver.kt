package run.aam.alcubierre.deeplink

import android.net.Uri
import run.aam.alcubierre.annotation.AlcubierreInternalApi
import run.aam.alcubierre.deeplink.internal.UriDeeplinkRoute
import run.aam.alcubierre.deeplink.processor.api.Deeplink
import run.aam.alcubierre.deeplink.processor.api.DeeplinkRegistry
import run.aam.alcubierre.screen.withDeeplinkUri

/**
 * [DeeplinkResolver] for deeplinks declared with [Deeplink], [Deeplink.Path] and [Deeplink.Query].
 * Resolving happens in two steps:
 * First, a suitable [DeeplinkRoute] is found with [TrieDeeplinkMatcher], then the navigation target
 * (Screen, Dialog, etc.) is created with the corresponding converter from [DeeplinkRegistry.screenConverters].
 *
 * @param requestFactory preparation of the incoming link before matching, see [DeeplinkRequestFactory].
 */
public class DefaultDeeplinkResolver(
    registries: List<DeeplinkRegistry>,
    private val requestFactory: DeeplinkRequestFactory = DefaultDeeplinkRequestFactory
) : DeeplinkResolver {

    private val matcher: TrieDeeplinkMatcher

    init {
        val routes = registries.flatMap { registry ->
            registry.screenConverters.map { (pattern, converter) ->
                UriDeeplinkRoute(Uri.parse(pattern)) to converter
            }
        }
        this.matcher = TrieDeeplinkMatcher(routes)
    }

    @OptIn(AlcubierreInternalApi::class)
    override fun resolve(uri: Uri): Result<Any> = runCatching {
        val resolved = requireNotNull(matcher.match(requestFactory.create(uri))) { "Target not found for $uri" }
        // Put the original link into extras
        return@runCatching resolved.withDeeplinkUri(uri)
    }
}

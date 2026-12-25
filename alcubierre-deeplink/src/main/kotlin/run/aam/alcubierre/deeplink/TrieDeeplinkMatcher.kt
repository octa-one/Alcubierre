package run.aam.alcubierre.deeplink

import run.aam.alcubierre.deeplink.internal.PartialConverter
import run.aam.alcubierre.deeplink.internal.TrieNode
import run.aam.alcubierre.deeplink.internal.insert
import run.aam.alcubierre.deeplink.internal.match
import run.aam.alcubierre.deeplink.processor.api.ScreenConverter

private typealias ConverterNode = TrieNode<PartialConverter.Partial>

/**
 * Prefix tree for deeplinks.
 * Contains [ScreenConverter] in its nodes.
 */
public class TrieDeeplinkMatcher(
    routes: List<Pair<DeeplinkRoute, ScreenConverter>>
) {

    private val root = ConverterNode()

    init {
        routes.forEach { (route, converter) ->
            insert(root, route.segments, PartialConverter(converter, route.segments))
        }
    }

    public fun match(request: DeeplinkRequest): Any? =
        match(root, request.segments)?.proceed(request.query)
}

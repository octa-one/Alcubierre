package run.aam.alcubierre.deeplink.internal

import run.aam.alcubierre.deeplink.DeeplinkRequest
import run.aam.alcubierre.deeplink.processor.api.ScreenConverter
import java.util.Locale

/**
 * The trie contains only the path of the deeplink, so it returns only a part of the data, [Partial].
 * To create the screen, pass the query parameters ([DeeplinkRequest.QueryPart]) to [Partial.proceed].
 */
internal class PartialConverter(
    private val screenConverter: ScreenConverter,
    routeSegments: List<String>
) : TrieNode.PlaceholdersConverter<PartialConverter.Partial> {

    /**
     * Positions and names of named placeholders of the route.
     *
     * Values are taken by position in the matched link. A placeholder node of the trie is shared by all routes
     * that have a placeholder at this position, while the names can differ between the routes.
     */
    private val placeholders: List<Pair<Int, String>> = routeSegments.mapIndexedNotNull { index, segment ->
        if (!segment.isPlaceholder()) return@mapIndexedNotNull null
        val name = segment.extractPlaceholder()
        if (name == IGNORED_PLACEHOLDER) null else index to name
    }

    override fun convert(parts: List<String>): Partial {
        if (placeholders.isEmpty()) return Partial(screenConverter, emptyMap())

        val pathParameters = HashMap<String, String>(placeholders.size)
        for ((index, name) in placeholders) pathParameters[name] = parts[index]
        return Partial(screenConverter, pathParameters)
    }

    class Partial internal constructor(
        private val screenConverter: ScreenConverter,
        private val pathParameters: Map<String, String>
    ) {

        /**
         * Query parameters do not take part in matching a link with a screen, so all of them are passed to the converter:
         * only the generated [ScreenConverter] knows which of them the screen needs.
         *
         * Names are lowercased, which makes their lookup case-insensitive.
         * Because of this, the link can contain several names that differ only in case;
         * the first one wins, just like for a repeated key in [android.net.Uri.getQueryParameter].
         *
         * If the name of a query parameter equals the name of a path placeholder, the path takes precedence.
         */
        fun proceed(query: DeeplinkRequest.QueryPart): Any {
            val names = query.names
            if (names.isEmpty()) return screenConverter.convert(pathParameters)

            val parameters = HashMap<String, String>(names.size + pathParameters.size)
            for (name in names) {
                val value = query[name] ?: continue
                val key = name.lowercase(Locale.US)
                if (!parameters.containsKey(key)) parameters[key] = value
            }
            parameters.putAll(pathParameters)

            return screenConverter.convert(parameters)
        }
    }
}

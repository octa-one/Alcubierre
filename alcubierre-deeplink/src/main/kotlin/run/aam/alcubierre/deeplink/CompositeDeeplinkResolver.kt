package run.aam.alcubierre.deeplink

import android.net.Uri

/**
 * [DeeplinkResolver] that queries [resolvers] in order and returns the first successful result.
 * Allows combining several ways of declaring deeplinks, for example during a gradual migration:
 * ```
 * CompositeDeeplinkResolver(
 *     DefaultDeeplinkResolver(listOf(FeatureDeeplinkRegistry())),
 *     CustomDeeplinkResolver(),
 * )
 * ```
 * If none of them resolved the link, the error of the first one is returned with the errors of the others added as suppressed.
 */
public class CompositeDeeplinkResolver(
    private val resolvers: List<DeeplinkResolver>
) : DeeplinkResolver {

    public constructor(vararg resolvers: DeeplinkResolver) : this(resolvers.toList())

    init {
        require(resolvers.isNotEmpty()) { "At least one resolver is required" }
    }

    override fun resolve(uri: Uri): Result<Any> {
        var failure: Throwable? = null
        for (resolver in resolvers) {
            val result = resolver.resolve(uri)
            val error = result.exceptionOrNull() ?: return result
            failure?.addSuppressed(error) ?: run { failure = error }
        }
        return Result.failure(checkNotNull(failure))
    }
}

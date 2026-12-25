package run.aam.alcubierre.deeplink.processor.api

/**
 * Annotation that declares a set of deeplinks that open a screen.
 * Works only with the KSP processor applied!
 * ```
 * @Deeplink(
 *     "myapp://feature/{id}",
 *     "https://my.app/feature/{id}"
 * )
 * data class FeatureScreen(@Deeplink.Path val id: String)
 * ```
 *
 * Every constructor parameter whose value is taken from the link must be annotated
 * with [Path] or [Query]. Parameters without an annotation are filled with their default value,
 * so they are required to have one.
 *
 * A placeholder takes a whole segment, so `item-{id}` is not allowed.
 * Every named placeholder must be read by some parameter.
 * A segment that should take part in matching, but whose value is not needed by the screen,
 * is written as `{_}`:
 * ```
 * @Deeplink("myapp://feature/{_}/details")
 * data class FeatureScreen(val page: Int = 0)
 * ```
 */
@Target(AnnotationTarget.CLASS)
public annotation class Deeplink(vararg val patterns: String) {

    /**
     * Annotation that marks a constructor parameter as a value of a path placeholder.
     *
     * [name] is only needed if the placeholder name differs from the name of the constructor parameter:
     * the name in the link is an external contract, so it should not change along with the parameter name.
     * A placeholder with the specified name must be present in at least one pattern.
     * ```
     * @Deeplink("myapp://feature/{_ID}/{_}")
     * data class FeatureScreen(@Deeplink.Path("_ID") val id: String)
     * ```
     */
    @Target(AnnotationTarget.VALUE_PARAMETER)
    public annotation class Path(val name: String = "")

    /**
     * Annotation that marks a constructor parameter as a value of a query parameter of the link.
     *
     * Unlike path segments, query parameters do not take part in matching a link with a screen:
     * they are optional and can come in any order, so they are not specified in the pattern.
     * If the parameter is missing from the link, the default value or null is used.
     *
     * [name] is only needed if the query parameter name differs from the name of the constructor parameter.
     * Names are matched case-insensitively, so snake_case names always require [name].
     * ```
     * @Deeplink("myapp://feature")
     * data class FeatureScreen(
     *     @Deeplink.Query val ref: String?,
     *     @Deeplink.Query("utm_source") val utmSource: String?
     * )
     * ```
     */
    @Target(AnnotationTarget.VALUE_PARAMETER)
    public annotation class Query(val name: String = "")
}

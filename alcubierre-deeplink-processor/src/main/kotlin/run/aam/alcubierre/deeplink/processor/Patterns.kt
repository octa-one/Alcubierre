package run.aam.alcubierre.deeplink.processor

/**
 * Validation of a deeplink pattern that does not depend on the class the pattern belongs to.
 * Works only with the string, so it is covered by regular unit tests without KSP.
 *
 * @return description of the first error found, or null if the pattern is valid.
 */
internal fun patternError(pattern: String): String? {
    // Only the scheme, host and path segments take part in matching,
    // so the matcher would silently ignore a query or a fragment in the pattern.
    if ('?' in pattern) {
        return "pattern \"$pattern\" must not contain a query part. " +
                "Mark constructor parameters with the Deeplink.Query annotation instead."
    }
    if ('#' in pattern) {
        return "pattern \"$pattern\" must not contain a fragment. " +
                "The fragment is not used for matching, read it from deeplinkUri if needed."
    }

    // The matcher compares whole segments, so a placeholder inside a segment would never match.
    val invalidSegment = pattern.replaceFirst("://", "/").split('/').firstOrNull { segment ->
        ('{' in segment || '}' in segment) && !SEGMENT_PLACEHOLDER_REGEX.matches(segment)
    }
    if (invalidSegment != null) {
        return "pattern \"$pattern\" has an invalid segment \"$invalidSegment\". " +
                "A placeholder must take the whole segment, e.g. {id}."
    }

    // The matcher cannot require two segments to be equal, so a repeated name is always an error:
    // the screen would silently receive the value of only one of the segments.
    val repeated = pattern.placeholders().groupingBy { it }.eachCount().filterValues { it > 1 }.keys
    if (repeated.isNotEmpty()) {
        return "pattern \"$pattern\" repeats placeholders ${repeated.joinToString { "\"$it\"" }}. " +
                "Every placeholder name must be unique within a pattern, " +
                "use {$IGNORED_PLACEHOLDER} for segments whose value is not needed."
    }

    return null
}

/**
 * Names of the pattern placeholders except [IGNORED_PLACEHOLDER]: its value is never read,
 * so it takes no part in grouping patterns and binding parameters.
 */
internal fun String.placeholders(): List<String> =
    PLACEHOLDER_REGEX.findAll(this)
        .map { it.groupValues[1] }
        .filter { it != IGNORED_PLACEHOLDER }
        .toList()

private val PLACEHOLDER_REGEX = "\\{(.+?)\\}".toRegex()
private val SEGMENT_PLACEHOLDER_REGEX = "\\{[^{}]+\\}".toRegex()

/**
 * Placeholder `{_}` whose value is not needed by the screen.
 * Duplicated in Placeholders.kt of the alcubierre-deeplink module: the modules have no shared code.
 */
internal const val IGNORED_PLACEHOLDER: String = "_"

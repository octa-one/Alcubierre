package run.aam.alcubierre.deeplink.internal

/**
 * Name of the `{_}` placeholder, whose value is not read by any screen parameter.
 * The segment is matched like a named placeholder, but is not passed to the converter.
 *
 * Duplicated in Patterns.kt of the alcubierre-deeplink-processor module: the modules have no shared code.
 */
internal const val IGNORED_PLACEHOLDER: String = "_"

internal fun String.isPlaceholder(): Boolean =
    length > 2 && this[0] == '{' && this[lastIndex] == '}'

internal fun String.extractPlaceholder(): String =
    substring(1, length - 1)

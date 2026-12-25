package run.aam.alcubierre.deeplink

/**
 * Deeplink pattern registered in [TrieDeeplinkMatcher].
 * Only segments are matched, so the pattern has no query part, see [DeeplinkRequest].
 *
 * @property segments segments of the pattern, including scheme and host.
 * A segment like `{name}` is a placeholder and matches any value.
 */
public interface DeeplinkRoute {

    public val segments: List<String>
}

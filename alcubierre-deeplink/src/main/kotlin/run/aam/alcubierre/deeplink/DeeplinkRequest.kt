package run.aam.alcubierre.deeplink

/**
 * Incoming link that is matched with registered [DeeplinkRoute]s.
 *
 * @property segments segments of the link, including scheme and host.
 * @property query query parameters of the link. They do not take part in matching: they are optional
 * and can come in any order, so the converter of the matched screen picks the ones it needs.
 */
public interface DeeplinkRequest {

    public val segments: List<String>
    public val query: QueryPart

    /**
     * @property names names of query parameters in the order of their first occurrence in the link.
     * The order matters because names that differ only in case are collapsed into one,
     * and the one that occurred first wins.
     * [get] value of the parameter by its name; if the parameter is repeated, the first value is returned.
     */
    public interface QueryPart {

        public val names: Set<String>
        public operator fun get(name: String): String?
    }
}

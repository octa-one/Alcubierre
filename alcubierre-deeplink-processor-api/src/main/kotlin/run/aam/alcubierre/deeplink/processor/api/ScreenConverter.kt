@file:Suppress("LocalVariableName")

package run.aam.alcubierre.deeplink.processor.api

/**
 * Base class for a converter from a set of placeholders to an actual navigation target.
 * Implementations will be generated with Alcubierre deeplink processor.
 * As an example,
 * mapOf("id" to 1, "action" to "SayHello") can be converted to ComposeScreen(id = 1, action = "SayHello").
 */
public interface ScreenConverter {

    /**
     * @param _from set of placeholders obtained by matching the deeplink with [Deeplink.patterns],
     * and query parameters of the link.
     *
     * @return target that corresponds to the matched Deeplink annotation.
     * It can be a Screen, Dialog, ConditionalTarget or any other class supported by the processor.
     * @throws Exception if string values of placeholders cannot be converted to parameter types of the target class.
     */
    public fun convert(_from: Map<String, String>): Any
}

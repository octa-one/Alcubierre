package run.aam.alcubierre.deeplink.internal

import java.util.Collections.emptyMap
import java.util.Collections.singletonMap

internal class TrieNode<T> {

    var value: PlaceholdersConverter<T>? = null
    // The trie does not need the placeholder name: the route converter takes values by its own positions, see PartialConverter.
    // Therefore, all placeholders at the same position, whatever their names, lead to the same node.
    var placeholderChild: TrieNode<T>? = null
    var children: MutableMap<String, TrieNode<T>> = emptyMap()

    // Base interface for processing a matched link.
    interface PlaceholdersConverter<T> {

        /**
         * @param parts segments of the link that matched the route the converter is registered for.
         * The converter takes placeholder values from them by the positions of placeholders in its route.
         */
        fun convert(parts: List<String>): T
    }
}

internal fun <T> match(node: TrieNode<T>, parts: List<String>, index: Int = 0): T? {
    if (index == parts.size) return node.value?.convert(parts)

    // Check "explicit" paths first, then check the placeholder.
    // So app://feature/main takes precedence over app://feature/{f}.
    val child = node.children[parts[index]]
    if (child != null) {
        val result = match(child, parts, index + 1)
        if (result != null) return result
    }

    // The explicit path may not lead to a route, so the placeholder is still checked:
    // app://feature/main/edit matches app://feature/{f}/edit even if app://feature/main/view is registered.
    val placeholderChild = node.placeholderChild
    if (placeholderChild != null) {
        return match(placeholderChild, parts, index + 1)
    }

    return null
}

internal fun <T> insert(node: TrieNode<T>, path: List<String>, value: TrieNode.PlaceholdersConverter<T>) {
    var node = node
    for (i in path.indices) {
        val part = path[i]
        if (part.isPlaceholder()) {
            val presentChild = node.placeholderChild
            if (presentChild != null) {
                node = presentChild
            } else {
                val child = TrieNode<T>()
                node.placeholderChild = child
                node = child
            }
        } else {
            val presentChild = node.children[part]
            if (presentChild != null) {
                node = presentChild
            } else {
                val child = TrieNode<T>()
                // Links with 0 or 1 placeholder are frequent, so EmptyMap and SingletonMap are used for them.
                when (node.children.size) {
                    0 -> {
                        node.children = singletonMap(part, child)
                    }
                    1 -> {
                        val entry = node.children.iterator().next()
                        node.children = HashMap<String, TrieNode<T>>().apply {
                            put(entry.key, entry.value)
                            put(part, child)
                        }
                    }
                    else -> {
                        node.children.put(part, child)
                    }
                }
                node = child
            }
        }
    }
    // Check that there are no identical deeplinks.
    // Placeholders with different names at the same position match equally, so app://{id} and app://{name} are duplicates too.
    require(node.value == null) {
        "Deeplink ${path.joinToString(separator = "/")} is already registered. " +
                "Placeholder names are ignored during matching."
    }
    node.value = value
}

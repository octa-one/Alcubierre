package run.aam.alcubierre.screen.extra

/**
 * Container for attaching arbitrary key-value data to a [Screen][run.aam.alcubierre.screen.Screen]
 * or [Dialog][run.aam.alcubierre.screen.Dialog].
 *
 * @see ParcelableExtras
 * @see LazyExtrasContainer
 */
public interface ExtrasContainer {

    /**
     * The [ParcelableExtras] storage associated with this container.
     * Accessing this property may trigger lazy initialization.
     */
    public val extras: ParcelableExtras

    /**
     * Returns true if extras have been initialized and may contain data.
     * Can be used to avoid unnecessary lazy initialization.
     */
    public fun hasExtras(): Boolean
}

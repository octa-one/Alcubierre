package run.aam.alcubierre.reduce

import run.aam.alcubierre.annotation.AlcubierreInternalApi

/**
 * Linked list implementation of [NavReducer].
 * The reduce starts at the head and traverses to the tail.
 *
 * Each reducer has access to the head, so it can restart the entire chain.
 * For example, in this chain:
 * HeadReducer -> ForwardReducer -> DeeplinkReducer
 * DeeplinkReducer turns an action with a deeplink into a Forward action.
 * ForwardReducer comes earlier in the chain, so the new action has to be reduced from the head.
 */
public abstract class LinkedNavReducer<S> : NavReducer<S> {

    /**
     * First reducer in the chain.
     */
    public lateinit var head: NavReducer<S>
        @AlcubierreInternalApi set

    /**
     * Next reducer in the chain.
     */
    public lateinit var next: NavReducer<S>
        @AlcubierreInternalApi set
}

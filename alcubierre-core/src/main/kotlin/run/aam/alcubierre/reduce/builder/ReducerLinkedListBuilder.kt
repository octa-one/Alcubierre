package run.aam.alcubierre.reduce.builder

import run.aam.alcubierre.action.AnyNavAction
import run.aam.alcubierre.reduce.LinkedNavReducer
import run.aam.alcubierre.reduce.NavReducer

/**
 * Reducers chain (linked list) builder.
 * Links each new Reducer to the ones already added.
 */
public class ReducerLinkedListBuilder<S> @PublishedApi internal constructor() {

    private val head = HeadNavReducer<S>()
    private var last: LinkedNavReducer<S> = head

    /**
     * Adds new Reducer to the chain.
     */
    public fun add(reducer: LinkedNavReducer<S>) {
        reducer.head = head
        last.next = reducer
        last = reducer
    }

    /**
     * Completes the Reducers chain and returns the head.
     */
    public fun build(): LinkedNavReducer<S> {
        last.next = TailReducer()
        return head
    }

    private class HeadNavReducer<S> : LinkedNavReducer<S>() {

        init { head = this }

        override fun reduce(state: S, action: AnyNavAction): S =
            next.reduce(state, action)
    }

    private class TailReducer<S> : NavReducer<S> {

        override fun reduce(state: S, action: AnyNavAction): S = state
    }
}

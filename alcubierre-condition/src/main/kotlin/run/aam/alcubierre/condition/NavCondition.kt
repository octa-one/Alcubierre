package run.aam.alcubierre.condition

import run.aam.alcubierre.NavDrive
import run.aam.alcubierre.screen.Dialog
import run.aam.alcubierre.screen.Screen

/** [NavDrive] with erased type parameters, used as a receiver in [NavCondition.resolve]. */
public typealias AnyNavDrive = NavDrive<Screen, Dialog>

/**
 * An interface for classes that encapsulate conditional navigation logic.
 */
public interface NavCondition {

    /**
     * Condition resolving function.
     * @receiver A [NavDrive] that allows you to access current state and use action extensions.
     * @param target [ConditionalTarget] on which this [NavCondition] has been triggered.
     */
    public fun AnyNavDrive.resolve(target: ConditionalTarget)
}

/**
 * Factory for instantiating [NavCondition] from its class.
 * @see DefaultNavConditionFactory
 */
public interface NavConditionFactory {

    /**
     * Create a new instance of a [NavCondition].
     */
    public fun create(conditionalTarget: ConditionalTarget): NavCondition
}

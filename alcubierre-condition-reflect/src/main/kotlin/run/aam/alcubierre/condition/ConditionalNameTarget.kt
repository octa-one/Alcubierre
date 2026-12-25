package run.aam.alcubierre.condition

import run.aam.alcubierre.util.ClassReference

/**
 * "Unsafe" version of [ConditionalTarget], allowing the fully qualified name to be used to reference the [NavCondition] class.
 */
public abstract class ConditionalNameTarget(
    conditionName: String
) : ConditionalTarget(ClassReference.forName(conditionName))

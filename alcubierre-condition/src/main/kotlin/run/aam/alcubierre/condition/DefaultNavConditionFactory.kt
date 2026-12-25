package run.aam.alcubierre.condition

/**
 * Simple implementation of [NavConditionFactory].
 * Uses Reflection API to instantiate [NavCondition]s via their default constructor.
 *
 * Override [createInstance] to integrate with a DI framework.
 *
 * @param classLoader The class loader used to resolve condition class names.
 */
public open class DefaultNavConditionFactory(
    protected val classLoader: ClassLoader
) : NavConditionFactory {

    override fun create(conditionalTarget: ConditionalTarget): NavCondition =
        createInstance(conditionalTarget.condition.getClass(classLoader))

    /**
     * Creates a [NavCondition] instance from its [conditionClass].
     * Override this method to integrate with a DI framework instead of using reflection.
     */
    protected open fun createInstance(conditionClass: Class<out NavCondition>): NavCondition =
        conditionClass.getDeclaredConstructor().newInstance()
}

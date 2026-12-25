package run.aam.alcubierre.sample.condition

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import run.aam.alcubierre.condition.ConditionalTarget
import run.aam.alcubierre.condition.NavCondition
import run.aam.alcubierre.condition.NavConditionFactory
import javax.inject.Inject

class HiltNavConditionFactory @Inject constructor(
    private val conditions: @JvmSuppressWildcards Map<Class<*>, NavCondition>,
    @ApplicationContext context: Context
) : NavConditionFactory {

    private val classLoader = context.classLoader

    override fun create(conditionalTarget: ConditionalTarget): NavCondition {
        val cl = conditionalTarget.condition.getClass(classLoader)
        return requireNotNull(conditions[cl])
    }
}

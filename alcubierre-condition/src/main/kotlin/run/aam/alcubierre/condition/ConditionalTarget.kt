package run.aam.alcubierre.condition

import run.aam.alcubierre.annotation.AlcubierreInternalApi
import run.aam.alcubierre.condition.action.resolveCondition
import run.aam.alcubierre.condition.reducer.ConditionReducer
import run.aam.alcubierre.screen.extra.ExtrasContainer
import run.aam.alcubierre.screen.extra.LazyExtrasContainer
import run.aam.alcubierre.util.ClassReference
import kotlin.reflect.KClass

/**
 * A virtual target for conditional deeplink navigation.
 * Sometimes it is not possible to annotate a specific screen with Deeplink annotation,
 * because that screen might be disabled by a remote config or might be a part of an A/B test.
 * But you can replace the screen with ConditionalTarget and decide
 * what to do with the received link later inside the [conditionClass].
 *
 * You can also use this class to encapsulate any conditional navigation logic without using deeplinks.
 * Use the [resolveCondition] action to resolve the [ConditionalTarget] from your code.
 *
 * This action is handled by [ConditionReducer], so it must be in the reducer chain.
 *
 * [NavCondition] class will be instantiated with [NavConditionFactory].
 * Default implementation [DefaultNavConditionFactory] uses Reflection API to call default constructor,
 * but you can create your own, for example to integrate with DI.
 *
 * Example:
 * ```
 * @Deeplink("myapp://sample/condition")
 * class SampleConditionalTarget(
 *     @Deeplink.Query val id: Int
 * ) : ConditionalTarget(SampleNavCondition::class)
 *
 * class SampleNavCondition : NavCondition {
 *
 *     override fun AnyNavDrive.resolve(target: ConditionalTarget) {
 *         target as SampleConditionalTarget
 *         val targetScreen = if (target.id == 1) SampleScreen1() else SampleScreen2()
 *         forward(targetScreen)
 *     }
 * }
 * ```
 * In this example, target must be cast to a specific [ConditionalTarget] because
 * a single [NavCondition] can be used for multiple targets.
 */
public abstract class ConditionalTarget @AlcubierreInternalApi constructor(
    public val condition: ClassReference<out NavCondition>
) : ExtrasContainer by LazyExtrasContainer() {

    public constructor(conditionClass: KClass<out NavCondition>) : this(ClassReference.forClass(conditionClass))
}

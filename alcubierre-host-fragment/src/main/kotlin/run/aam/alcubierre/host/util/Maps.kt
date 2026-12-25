package run.aam.alcubierre.host.util

import kotlin.reflect.KClass

internal inline fun <reified V : Any> Map<KClass<*>, *>.getAndCast(): V? = get(V::class) as? V

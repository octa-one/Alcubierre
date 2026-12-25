package run.aam.alcubierre.sample.condition

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ClassKey
import dagger.multibindings.IntoMap
import run.aam.alcubierre.condition.NavCondition

@Module
@InstallIn(SingletonComponent::class)
interface ConditionModule {

    @Binds
    @IntoMap
    @ClassKey(SampleNavCondition::class)
    fun bindTestNavCondition(condition: SampleNavCondition): NavCondition
}

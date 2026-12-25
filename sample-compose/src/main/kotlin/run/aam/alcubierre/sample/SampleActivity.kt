package run.aam.alcubierre.sample

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import dagger.hilt.android.AndroidEntryPoint
import run.aam.alcubierre.LocalNavDrive
import run.aam.alcubierre.action.back
import run.aam.alcubierre.action.selectStack
import run.aam.alcubierre.condition.reducer.ConditionReducer
import run.aam.alcubierre.owner.rememberNavDriveOwner
import run.aam.alcubierre.reduce.BatchRootNavReducer
import run.aam.alcubierre.reduce.DialogRootNavReducer
import run.aam.alcubierre.reduce.ScreenRootNavReducer
import run.aam.alcubierre.reduce.builder.reducerLinkedListOf
import run.aam.alcubierre.render.AlcubierreAnimatedRender
import run.aam.alcubierre.sample.condition.HiltNavConditionFactory
import run.aam.alcubierre.sample.screen.SampleScreen
import run.aam.alcubierre.state.rootState
import javax.inject.Inject

@AndroidEntryPoint
class SampleActivity : AppCompatActivity() {

    @Inject
    lateinit var navConditionFactory: HiltNavConditionFactory

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val navDriveOwner = rememberNavDriveOwner(
                reducer = reducerLinkedListOf(
                    BatchRootNavReducer(),
                    ConditionReducer(navConditionFactory),
                    DialogRootNavReducer(),
                    ScreenRootNavReducer()
                ),
                initialState = rootState {
                    stack(Tab.TAB_0.id) {
                        screen(SampleScreen(Counter.increment()))
                    }
                    stack(Tab.TAB_1.id) {
                        screen(SampleScreen(Counter.increment()))
                        screen(SampleScreen(Counter.increment()))
                    }
                    stack(Tab.TAB_2.id) {
                        screen(SampleScreen(Counter.increment()))
                    }
                }
            )

            Scaffold(
                bottomBar = {
                    val currentStackId by produceState(-1) {
                        navDriveOwner.stateFlow.collect { state ->
                            value = if (state.stacks.size > 1) state.currentStackId else -1
                        }
                    }
                    if (currentStackId != -1) {
                        BottomAppBar {
                            Tab.entries.forEach { tab ->
                                key(tab.id) {
                                    val isSelected = currentStackId == tab.id
                                    NavigationBarItem(
                                        icon = {
                                            Icon(painterResource(tab.resId), null)
                                        },
                                        label = null,
                                        selected = isSelected,
                                        onClick = { navDriveOwner.selectStack(tab.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier.padding(innerPadding)
                ) {
                    CompositionLocalProvider(
                        LocalNavDrive provides navDriveOwner
                    ) {
                        BackHandler { navDriveOwner.back() }
                        AlcubierreAnimatedRender(
                            navDriveOwner = navDriveOwner,
                            addTransition = {
                                slideInVertically { height -> height } + fadeIn() togetherWith
                                        slideOutVertically { height -> -height } + fadeOut()
                            },
                            removeTransition = {
                                slideInVertically { height -> -height } + fadeIn() togetherWith
                                        slideOutVertically { height -> height } + fadeOut()
                            }
                        )
                    }
                }
            }
        }
    }
}

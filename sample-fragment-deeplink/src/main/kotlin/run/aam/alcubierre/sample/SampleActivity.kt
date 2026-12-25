package run.aam.alcubierre.sample

import alcubierre.codegen.SampleFragmentDeeplinkDeeplinkRegistry
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import run.aam.alcubierre.FragmentNavDrive
import run.aam.alcubierre.FragmentNavDriveOwner
import run.aam.alcubierre.action.back
import run.aam.alcubierre.condition.DefaultNavConditionFactory
import run.aam.alcubierre.condition.reducer.ConditionReducer
import run.aam.alcubierre.deeplink.DefaultDeeplinkResolver
import run.aam.alcubierre.reduce.BatchRootNavReducer
import run.aam.alcubierre.reduce.DialogRootNavReducer
import run.aam.alcubierre.reduce.ScreenRootNavReducer
import run.aam.alcubierre.reduce.builder.reducerLinkedListOf
import run.aam.alcubierre.reducer.DeeplinkReducer
import run.aam.alcubierre.render.AlcubierreRootNavRender
import run.aam.alcubierre.render.modifier.EmptyModifier
import run.aam.alcubierre.render.renderFrom
import run.aam.alcubierre.sample.databinding.ActivitySampleBinding
import run.aam.alcubierre.sample.screen.SampleScreen
import run.aam.alcubierre.state.singleStackRootState

class SampleActivity : AppCompatActivity() {

    private val navDriveOwner: FragmentNavDriveOwner
        get() = SampleApplication.from(this).navDriveOwner
    private val navDrive: FragmentNavDrive
        get() = SampleApplication.from(this).navDrive

    private val render by lazy(LazyThreadSafetyMode.NONE) {
        AlcubierreRootNavRender(
            containerId = R.id.container,
            classLoader = classLoader,
            fragmentManager = supportFragmentManager,
            navDriveOwner = navDriveOwner,
            transactionModifier = EmptyModifier
        )
    }

    private val onBackPressedCallback: OnBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            navDrive.back()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivitySampleBinding.inflate(layoutInflater)
        setContentView(binding.root)
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)

        navDriveOwner.initialize(
            reducer = reducerLinkedListOf(
                BatchRootNavReducer(),
                DeeplinkReducer(
                    resolver = DefaultDeeplinkResolver(listOf(SampleFragmentDeeplinkDeeplinkRegistry())),
                    onResolveFailed = {}
                ),
                ConditionReducer(DefaultNavConditionFactory(classLoader)),
                DialogRootNavReducer(),
                ScreenRootNavReducer()
            ),
            initialState = singleStackRootState {
                screen(SampleScreen(Counter.increment()))
            }
        )

        navDriveOwner.restoreState(savedInstanceState)
        render.restoreState(savedInstanceState)

        render.renderFrom(navDriveOwner.stateFlow, lifecycle)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        navDriveOwner.saveState(outState)
        render.saveState(outState)
    }
}

package run.aam.alcubierre.sample

import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.navigation.NavigationBarView
import run.aam.alcubierre.FragmentNavDrive
import run.aam.alcubierre.action.selectStack
import run.aam.alcubierre.host.AlcubierreNavDriveFragment
import run.aam.alcubierre.reduce.BatchRootNavReducer
import run.aam.alcubierre.reduce.DialogRootNavReducer
import run.aam.alcubierre.reduce.ScreenRootNavReducer
import run.aam.alcubierre.reduce.StackChangedListenerReducer
import run.aam.alcubierre.reduce.builder.reducerLinkedListOf
import run.aam.alcubierre.render.modifier.AnimationModifier
import run.aam.alcubierre.render.modifier.FragmentTransactionModifier
import run.aam.alcubierre.sample.databinding.ActivitySampleBinding
import run.aam.alcubierre.sample.screen.SampleScreen
import run.aam.alcubierre.state.rootState

class SampleActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivitySampleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navDriveOwner = binding.container.getFragment<AlcubierreNavDriveFragment>()
        val navDrive: FragmentNavDrive = navDriveOwner

        val onItemSelectedListener = object : NavigationBarView.OnItemSelectedListener {

            var isEnabled = true

            override fun onNavigationItemSelected(item: MenuItem): Boolean {
                if (!isEnabled) return true

                return when (item.itemId) {
                    R.id.stack_0 -> {
                        navDrive.selectStack(R.id.stack_0)
                        true
                    }
                    R.id.stack_1 -> {
                        navDrive.selectStack(R.id.stack_1)
                        true
                    }
                    R.id.stack_2 -> {
                        if (navDrive.state.stacks.containsKey(R.id.stack_2)) {
                            navDrive.selectStack(R.id.stack_2)
                            true
                        } else {
                            Toast.makeText(this@SampleActivity, "Stack does not exist", Toast.LENGTH_SHORT).show()
                            false
                        }
                    }
                    else -> {
                        false
                    }
                }
            }
        }


        val reducer = reducerLinkedListOf(
            StackChangedListenerReducer { _, to ->
                onItemSelectedListener.isEnabled = false
                binding.bottomNavigation.selectedItemId = to
                onItemSelectedListener.isEnabled = true

            },
            BatchRootNavReducer(),
            DialogRootNavReducer(),
            ScreenRootNavReducer()
        )

        navDriveOwner.initialize(
            reducer = reducer,
            initialState = rootState {
                stack(R.id.stack_0) {
                    screen(SampleScreen(Counter.increment()))
                }
                stack(R.id.stack_1) {
                    screen(SampleScreen(Counter.increment()))
                    screen(SampleScreen(Counter.increment()))
                }
                stack(R.id.stack_2) {
                    screen(SampleScreen(Counter.increment()))
                }
            },
            extras = mapOf(FragmentTransactionModifier::class to AnimationModifier())
        )

        binding.bottomNavigation.setOnItemSelectedListener(onItemSelectedListener)
    }
}

package run.aam.alcubierre.owner

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import run.aam.alcubierre.ComposeNavDriveOwner
import run.aam.alcubierre.NavDriveOwner
import run.aam.alcubierre.reduce.NavReducer
import run.aam.alcubierre.screen.ComposeDialog
import run.aam.alcubierre.screen.ComposeScreen
import run.aam.alcubierre.state.AnyRootNavState
import run.aam.alcubierre.state.ComposeRootNavState

/**
 * Composable function that saves the state of [NavDriveOwner] with [rememberSaveable].
 *
 * [reducer] and [initialState] are not [rememberSaveable] keys.
 * [AlcubierreNavDriveOwner] stores the navigation state and is initialized only once,
 * so there is no point in recreating it when they change.
 *
 * You do not have to save [NavDriveOwner] in Compose code.
 * You can create it in a DI container or root Activity
 * and save the state with `SavedStateHandle` or `Activity::onSaveInstanceState`.
 */
@Composable
public fun rememberNavDriveOwner(
    reducer: NavReducer<AnyRootNavState>,
    initialState: ComposeRootNavState
) : ComposeNavDriveOwner =
    rememberSaveable(
        saver = Saver<AlcubierreNavDriveOwner<ComposeScreen, ComposeDialog>, Bundle>(
            save = { owner -> Bundle().also(owner::saveState) },
            restore = { bundle ->
                AlcubierreNavDriveOwner<ComposeScreen, ComposeDialog>().also { owner ->
                    owner.initialize(
                        reducer = reducer,
                        initialState = initialState
                    )
                    owner.restoreState(bundle)
                }
            }
        )
    ) {
        AlcubierreNavDriveOwner<ComposeScreen, ComposeDialog>().also { owner ->
            owner.initialize(
                reducer = reducer,
                initialState = initialState
            )
        }
    }

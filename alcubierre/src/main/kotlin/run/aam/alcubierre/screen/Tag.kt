package run.aam.alcubierre.screen

import run.aam.alcubierre.action.findScreenByTag
import run.aam.alcubierre.screen.extra.ExtrasContainer

/**
 * Associates a screen or dialog with a string tag.
 * Can be used to find a screen in the backstack.
 * @see findScreenByTag
 */
public var ExtrasContainer.tag: String?
    get() = if (hasExtras()) {
        extras.getString(TAG)
    } else {
        null
    }
    set(value) {
        if (value != null) {
            extras.putString(TAG, value)
        } else {
            extras.remove(TAG)
        }
    }

private const val TAG = "run.aam.alcubierre.TAG"

package run.aam.alcubierre.deeplink

import android.net.Uri
import run.aam.alcubierre.reducer.DeeplinkReducer
import run.aam.alcubierre.screen.DEEPLINK_URI

/**
 * Creation of navigation targets (Screen, Dialog, etc.) from a received deeplink.
 * Used by [DeeplinkReducer] and does not depend on the way deeplinks are declared.
 *
 * Implementations:
 * * [DefaultDeeplinkResolver] for deeplinks declared with `@Deeplink.Path` and `@Deeplink.Query`.
 * * [CompositeDeeplinkResolver] for using several implementations at the same time.
 *
 * Implementations put the original link into the target extras with the [DEEPLINK_URI] key, if the target supports extras.
 */
public fun interface DeeplinkResolver {

    /**
     * Create a navigation target for [uri].
     * @return Target, or an error if no deeplink matches the link or the target could not be created.
     */
    public fun resolve(uri: Uri): Result<Any>
}

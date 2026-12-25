package run.aam.alcubierre.screen

import android.net.Uri
import run.aam.alcubierre.annotation.AlcubierreInternalApi
import run.aam.alcubierre.screen.extra.ExtrasContainer

/**
 * An extension over any [ExtrasContainer] (eg [Screen], [Dialog]),
 * to check if it has been opened using a deeplink.
 */
public val ExtrasContainer.isFromDeeplink: Boolean
    get() = hasExtras() && extras.containsKey(DEEPLINK_URI)

/**
 * An extension over any [ExtrasContainer] (eg [Screen], [Dialog]),
 * to get the deeplink [Uri] it has been opened with.
 */
public val ExtrasContainer.deeplinkUri: Uri?
    get() = if (hasExtras()) {
        extras.getParcelable(DEEPLINK_URI, Uri::class.java)
    } else {
        null
    }

/**
 * Puts [uri] into the target extras if the target is an [ExtrasContainer], and returns the target itself.
 * Used by implementations of [DeeplinkResolver][run.aam.alcubierre.deeplink.DeeplinkResolver].
 */
@AlcubierreInternalApi
public fun <T : Any> T.withDeeplinkUri(uri: Uri): T = apply {
    if (this is ExtrasContainer) {
        extras.putParcelable(DEEPLINK_URI, uri)
    }
}

internal const val DEEPLINK_URI = "run.aam.alcubierre.DEEPLINK_URI"

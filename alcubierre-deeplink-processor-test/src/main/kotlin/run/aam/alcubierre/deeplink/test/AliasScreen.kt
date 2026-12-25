@file:SuppressLint("ParcelCreator")

package run.aam.alcubierre.deeplink.test

import android.annotation.SuppressLint
import run.aam.alcubierre.deeplink.processor.api.Deeplink as ScreenDeeplink

/**
 * The annotation is imported with an alias: the processor must look it up by the fully qualified type name.
 */
@ScreenDeeplink("scheme://host/alias/{ID}")
data class AliasScreen(
    @ScreenDeeplink.Path("ID") val id: String,
    @ScreenDeeplink.Query("utm_source") val utmSource: String? = null
) : TestScreen()

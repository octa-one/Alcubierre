package run.aam.alcubierre.screen.parcel

import android.os.Parcel
import android.os.Parcelable
import kotlinx.parcelize.Parceler
import run.aam.alcubierre.screen.Dialog
import run.aam.alcubierre.screen.Screen
import run.aam.alcubierre.screen.extra.ExtrasContainer
import run.aam.alcubierre.util.readBooleanCompat
import run.aam.alcubierre.util.readParcelableCompat
import run.aam.alcubierre.util.writeBooleanCompat

/**
 * [Parceler] for a [Screen]. Adds logic for restoring [Screen.screenId].
 */
public object ScreenParceler : Parceler<Screen> {

    override fun create(parcel: Parcel): Screen =
        readGeneric(parcel, Screen::class.java).apply {
            screenId = parcel.readString()!!
        }

    override fun Screen.write(parcel: Parcel, flags: Int) {
        writeGeneric(parcel, flags)
        parcel.writeString(screenId)
    }
}

/**
 * [Parceler] for a [Dialog]. Adds logic for restoring [Dialog.dialogId].
 */
public object DialogParceler : Parceler<Dialog> {

    override fun create(parcel: Parcel): Dialog =
        readGeneric(parcel, Dialog::class.java).apply {
            dialogId = parcel.readString()!!
            isShowing = parcel.readBooleanCompat()
        }

    override fun Dialog.write(parcel: Parcel, flags: Int) {
        writeGeneric(parcel, flags)
        parcel.writeString(dialogId)
        parcel.writeBooleanCompat(isShowing)
    }
}

private fun <T> readGeneric(parcel: Parcel, cl: Class<T>): T where T : Parcelable, T : ExtrasContainer {
    val screen = parcel.readParcelableCompat(cl.classLoader, cl)!!
    parcel.readBundle(cl.classLoader)?.let { extras -> screen.extras.restore(extras) }
    return screen
}

private fun <T> T.writeGeneric(parcel: Parcel, flags: Int) where T : Parcelable, T : ExtrasContainer {
    parcel.writeParcelable(this, flags)
    parcel.writeBundle(if (hasExtras()) extras.save() else null)
}

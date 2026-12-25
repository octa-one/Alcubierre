package run.aam.alcubierre.util

import android.os.Parcel
import android.os.Parcelable
import androidx.core.os.ParcelCompat

internal fun Parcel.writeBooleanCompat(value: Boolean) =
    ParcelCompat.writeBoolean(this, value)

internal fun Parcel.readBooleanCompat(): Boolean =
    ParcelCompat.readBoolean(this)

internal fun <T : Parcelable> Parcel.readParcelableCompat(loader: ClassLoader?, clazz: Class<T>): T? =
    ParcelCompat.readParcelable(this, loader, clazz)

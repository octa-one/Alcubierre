@file:Suppress("UNCHECKED_CAST", "DEPRECATION")

package run.aam.alcubierre.util

import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import androidx.core.os.BundleCompat
import run.aam.alcubierre.annotation.AlcubierreInternalApi
import java.io.Serializable
import java.lang.reflect.Array as ReflectArray

@AlcubierreInternalApi
public fun <T : Parcelable> Bundle.getParcelableCompat(key: String, clazz: Class<T>) : T? =
    BundleCompat.getParcelable(this, key, clazz)

@AlcubierreInternalApi
public inline fun <reified T : Parcelable> Bundle.getParcelableCompat(key: String) : T? =
    getParcelableCompat(key, T::class.java)

@AlcubierreInternalApi
public fun <T : Parcelable> Bundle.getParcelableArrayCompat(key: String, clazz: Class<T>) : Array<T>? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        getParcelableArray(key, clazz)
    } else {
        getParcelableArray(key)?.let { rawArray ->
            val array = ReflectArray.newInstance(clazz, rawArray.size)
            System.arraycopy(rawArray, 0, array, 0, rawArray.size)
            array as Array<T>
        }
    }

@AlcubierreInternalApi
public inline fun <reified T : Parcelable> Bundle.getParcelableArrayCompat(key: String) : Array<T>? =
    getParcelableArrayCompat(key, T::class.java)

@AlcubierreInternalApi
public fun <T : Serializable> Bundle.getSerializableCompat(key: String, clazz: Class<T>) : T? =
    BundleCompat.getSerializable(this, key, clazz)

@AlcubierreInternalApi
public inline fun <reified T : Serializable> Bundle.getSerializableCompat(key: String) : T? =
    getSerializableCompat(key, T::class.java)

package run.aam.alcubierre.screen.extra

import android.os.Bundle
import android.os.Parcelable
import java.io.Serializable

/**
 * Key-value storage interface for parcelable data attached to a [Screen][run.aam.alcubierre.screen.Screen]
 * or [Dialog][run.aam.alcubierre.screen.Dialog].
 *
 * Backed by a [Bundle], so all values must be parcelable-compatible types.
 * The storage is persisted across process death with [save] and [restore].
 */
public interface ParcelableExtras {

    /** Returns true if this storage contains the specified [key]. */
    public fun containsKey(key: String): Boolean

    /** Removes the entry for the specified [key]. */
    public fun remove(key: String)

    /** Stores a [Boolean] [value] associated with the given [key]. */
    public fun putBoolean(key: String, value: Boolean)

    /** Stores a [String] [value] associated with the given [key]. */
    public fun putString(key: String, value: String)

    /** Stores an [Int] [value] associated with the given [key]. */
    public fun putInt(key: String, value: Int)

    /** Stores a [Parcelable] [value] associated with the given [key]. */
    public fun putParcelable(key: String, value: Parcelable)

    /** Stores a [Serializable] [value] associated with the given [key]. */
    public fun putSerializable(key: String, value: Serializable)

    /** Returns the [Boolean] value associated with the given [key], or false if not present. */
    public fun getBoolean(key: String): Boolean

    /** Returns the [String] value associated with the given [key], or null if not present. */
    public fun getString(key: String): String?

    /** Returns the [Int] value associated with the given [key], or 0 if not present. */
    public fun getInt(key: String): Int

    /** Returns the [Parcelable] value associated with the given [key], or null if not present. */
    public fun <T : Parcelable> getParcelable(key: String, clazz: Class<T>): T?

    /** Returns the [Serializable] value associated with the given [key], or null if not present. */
    public fun <T : Serializable> getSerializable(key: String, clazz: Class<T>): T?

    /** Saves all entries to a [Bundle] for state persistence. */
    public fun save(): Bundle

    /** Restores entries from a previously saved [Bundle]. */
    public fun restore(bundle: Bundle)
}

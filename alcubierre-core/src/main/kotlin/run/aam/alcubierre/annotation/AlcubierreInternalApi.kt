package run.aam.alcubierre.annotation

/**
 * Marks declarations that are internal to the Alcubierre library and should not be used by library consumers.
 * These APIs may change or be removed without notice in future versions.
 */
@RequiresOptIn("Internal API, can be changed any time in the future.")
@Retention(AnnotationRetention.BINARY)
public annotation class AlcubierreInternalApi

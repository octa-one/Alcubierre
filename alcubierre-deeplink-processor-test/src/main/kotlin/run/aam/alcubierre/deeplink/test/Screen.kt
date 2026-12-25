@file:SuppressLint("ParcelCreator")

package run.aam.alcubierre.deeplink.test

import android.annotation.SuppressLint
import run.aam.alcubierre.deeplink.processor.api.Deeplink
import run.aam.alcubierre.deeplink.processor.api.Deeplink.Query
import run.aam.alcubierre.deeplink.processor.api.Deeplink.Path
import java.math.BigDecimal

@Deeplink("scheme://host/path")
object ObjectScreen : TestScreen()

@Deeplink("scheme://host/path/{a}/{b}/{c}/{d}/{e}/{f}/{g}/{h}/{i}")
data class BasicConversionScreen(
    @Path val a: String,
    @Path val b: Int,
    @Path val c: Byte,
    @Path val d: Long,
    @Path val e: Short,
    @Path val f: Float,
    @Path val g: Double,
    @Path val h: Boolean,
    @Path val i: BigDecimal
) : TestScreen()

@Deeplink("scheme://host/path/char/{a}/{b}")
data class CharScreen(
    @Path val a: Char,
    @Path val b: Char? = 'b'
) : TestScreen()

@Deeplink("scheme://host/path/{mode}")
data class EnumScreen(@Path val mode: Mode) : TestScreen() {
    enum class Mode { A }
}

@Deeplink("scheme://host/path/{_ID}")
data class CustomNamedScreen(
    @Path(name = "_ID")
    val id: String
) : TestScreen()

@Deeplink("scheme://host/path/{name}/{b}/{c}/{d}/{e}/{f}/{g}/{h}")
data class DefaultParamScreen(
    @Path val name: String,
    val ids: List<Int> = listOf(1),
    @Path val b: Int = 1,
    @Path val c: Byte = 2,
    @Path val d: Long = 3,
    @Path val e: Short = 4,
    @Path val f: Float = 5f,
    @Path val g: Double = 6.0,
    @Path val h: Boolean = false
) : TestScreen()

@Deeplink("scheme://host/reflection")
data class ReflectionScreen(
    @Query val name: String = "defaultName",
    @Query val lastName: String,
    @Query val code: String = "123",
    @Query val foo: String? = "456",
    @Query val bar: String?
) : TestScreen()

@Deeplink("scheme://host/path/{a}/{b}/{c}/{d}/{e}/{f}/{g}/{h}")
data class NullableScreen(
    @Path val a: String?,
    @Path val b: Int?,
    @Path val c: Byte?,
    @Path val d: Long?,
    @Path val e: Short?,
    @Path val f: Float?,
    @Path val g: Double?,
    @Path val h: Boolean?
) : TestScreen()

@Deeplink("scheme://host/path/{a}/{b}/{c}/{d}/{e}/{f}/{g}/{h}")
data class NullableWithDefaultScreen(
    @Path val a: String? = "default",
    @Path val b: Int? = 1,
    @Path val c: Byte? = 2,
    @Path val d: Long? = 3,
    @Path val e: Short? = 4,
    @Path val f: Float? = 5f,
    @Path val g: Double? = 6.0,
    @Path val h: Boolean? = false
) : TestScreen()

@Deeplink(
    "scheme://host/{id}",
    "https://host/{id}",
    "scheme://host"
)
data class MultiplePatternScreen(
    @Path val id: String? = "default"
) : TestScreen()

@Deeplink("scheme://host/path/nullable-primitive/{a}/{b}")
data class NullablePrimitiveScreen(
    @Path val a: Int?,
    @Path val b: Int = 1
) : TestScreen()

/**
 * An ignored placeholder is matched with a segment, but its value is not passed to the converter.
 */
@Deeplink("scheme://host/path/ignored/{_}/{id}")
data class IgnoredPlaceholderScreen(
    @Path val id: String
) : TestScreen()

@Deeplink("scheme://host/query")
data class QueryScreen(
    @Query val ref: String?,
    @Query("utm_source") val utmSource: String?,
    @Query val camelCase: String? = "default"
) : TestScreen()

@Deeplink(
    "scheme://host/mixed/{id}",
    "scheme://host/mixed"
)
data class MixedScreen(
    @Path val id: String? = "defaultId",
    @Query val ref: String? = "defaultRef"
) : TestScreen()

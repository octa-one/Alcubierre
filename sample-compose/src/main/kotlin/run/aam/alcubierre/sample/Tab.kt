package run.aam.alcubierre.sample

import androidx.annotation.DrawableRes

enum class Tab(
    val id: Int,
    @DrawableRes val resId: Int
) {

    TAB_0(0, R.drawable.ic_24_numeric_0),
    TAB_1(1, R.drawable.ic_24_numeric_1),
    TAB_2(2, R.drawable.ic_24_numeric_2)
}

package run.aam.alcubierre.sample

import android.app.Application
import android.content.Context
import run.aam.alcubierre.FragmentNavDrive
import run.aam.alcubierre.FragmentNavDriveOwner
import run.aam.alcubierre.owner.AlcubierreNavDriveOwner

class SampleApplication : Application() {

    lateinit var navDriveOwner: FragmentNavDriveOwner
    val navDrive: FragmentNavDrive get() = navDriveOwner

    override fun onCreate() {
        super.onCreate()
        navDriveOwner = AlcubierreNavDriveOwner()
    }

    companion object {

        fun from(context: Context): SampleApplication =
            context.applicationContext as SampleApplication
    }
}

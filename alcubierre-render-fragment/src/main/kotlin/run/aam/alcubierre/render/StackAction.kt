package run.aam.alcubierre.render

import run.aam.alcubierre.screen.FragmentScreen

internal interface StackAction

internal data class Pop(val count: Int) : StackAction

internal data class Push(val screens: List<FragmentScreen>) : StackAction

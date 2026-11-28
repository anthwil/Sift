package com.anthwil.sift.ui

import kotlinx.coroutines.flow.MutableStateFlow

/** Lets other screens open the Check tab on a specific check (0 email, 1 password, 2 website, 3 phone). */
object CheckNav {
    val requested = MutableStateFlow<Int?>(null)
    const val PHONE = 3
}

/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sakayori.music.ui.screens

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.sakayori.music.R

@Immutable
sealed class Screens(
    @StringRes val titleId: Int,
    @DrawableRes val iconIdInactive: Int,
    @DrawableRes val iconIdActive: Int,
    val route: String,
) {
    object Home : Screens(
        titleId = R.string.home,
        iconIdInactive = R.drawable.home_filled,
        iconIdActive = R.drawable.home_filled,
        route = "home"
    )

    object Browse : Screens(
        titleId = R.string.browse,
        iconIdInactive = R.drawable.ic_apple_browse,
        iconIdActive = R.drawable.ic_apple_browse,
        route = "apple_browse"
    )

    object Radio : Screens(
        titleId = R.string.radio,
        iconIdInactive = R.drawable.radio,
        iconIdActive = R.drawable.radio,
        route = "apple_radio"
    )

    object Library : Screens(
        titleId = R.string.filter_library,
        iconIdInactive = R.drawable.ic_apple_library,
        iconIdActive = R.drawable.ic_apple_library,
        route = "library"
    )

    object Search : Screens(
        titleId = R.string.search,
        iconIdInactive = R.drawable.search,
        iconIdActive = R.drawable.search,
        route = "search_input"
    )

    object ListenTogether : Screens(
        titleId = R.string.together,
        iconIdInactive = R.drawable.group_outlined,
        iconIdActive = R.drawable.group_filled,
        route = "listen_together"
    )

    companion object {
        val MainScreens = listOf(Home, Browse, Radio, Library, Search)
    }
}

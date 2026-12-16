package com.cuotiben.app.ui

import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/** 把系统状态栏/导航栏高度叠加为视图内边距，避免内容与系统按键（返回键等）重叠 */
fun View.addSystemBarsPadding(applyTop: Boolean = true, applyBottom: Boolean = true) {
    val baseTop = paddingTop
    val baseBottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        v.updatePadding(
            top = if (applyTop) baseTop + bars.top else baseTop,
            bottom = if (applyBottom) baseBottom + bars.bottom else baseBottom
        )
        insets
    }
}

/** 把状态栏高度叠加为视图顶部外边距，用于全屏页面（如相机页）上的悬浮按钮 */
fun View.addStatusBarTopMargin() {
    val baseTop = (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin ?: return
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        (v.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
            lp.topMargin = baseTop + bars.top
            v.layoutParams = lp
        }
        insets
    }
}

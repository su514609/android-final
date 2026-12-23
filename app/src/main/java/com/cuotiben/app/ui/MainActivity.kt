package com.cuotiben.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.cuotiben.app.R
import com.cuotiben.app.databinding.ActivityMainBinding
import com.cuotiben.app.ui.home.HomeFragment
import com.cuotiben.app.ui.list.ListFragment
import com.cuotiben.app.ui.settings.SettingsFragment
import com.cuotiben.app.ui.stats.StatsFragment

/** 主界面：底部导航 + 首页/错题本/统计/设置四个页面 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val fragmentMap = mutableMapOf<Int, Fragment>()

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.fragmentContainer.addSystemBarsPadding(applyBottom = false)
        binding.bottomNav.addSystemBarsPadding(applyTop = false)

        // 屏幕旋转 / 进程重建后，FragmentManager 会按 tag 恢复上次显示的页面，这里同步回缓存
        restoreFragmentMap()

        binding.bottomNav.setOnItemSelectedListener { item ->
            showFragment(item.itemId)
            true
        }
        if (savedInstanceState == null) {
            binding.bottomNav.selectedItemId = intent.getIntExtra(EXTRA_NAV_TAB, R.id.nav_home)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        // 重建场景下视图状态此时已恢复：若容器里没有恢复出任何页面，按导航选中项补建
        if (savedInstanceState != null &&
            supportFragmentManager.findFragmentById(R.id.fragment_container) == null
        ) {
            val selected = binding.bottomNav.selectedItemId
                .takeIf { it != 0 && it in NAV_IDS } ?: R.id.nav_home
            showFragment(selected)
        }
    }

    private fun restoreFragmentMap() {
        NAV_IDS.forEach { id ->
            supportFragmentManager.findFragmentByTag(tagFor(id))?.let { fragmentMap[id] = it }
        }
    }

    private fun showFragment(id: Int) {
        val tag = tagFor(id)
        val target = fragmentMap[id]
            ?: supportFragmentManager.findFragmentByTag(tag)
            ?: createFragment(id)
        fragmentMap[id] = target
        if (target === supportFragmentManager.findFragmentById(R.id.fragment_container)) return
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, target, tag)
            .commit()
    }

    private fun createFragment(id: Int): Fragment = when (id) {
        R.id.nav_home -> HomeFragment()
        R.id.nav_list -> ListFragment()
        R.id.nav_stats -> StatsFragment()
        R.id.nav_settings -> SettingsFragment()
        else -> throw IllegalArgumentException("未知导航项：$id")
    }

    private fun tagFor(id: Int): String = "main_tab_$id"

    companion object {
        /** 指定初始选中的底部导航项（取值 R.id.nav_*），供其他页面跳转到指定 Tab */
        const val EXTRA_NAV_TAB = "extra_nav_tab"

        private val NAV_IDS = listOf(R.id.nav_home, R.id.nav_list, R.id.nav_stats, R.id.nav_settings)
    }
}

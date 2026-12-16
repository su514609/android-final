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

    private fun showFragment(id: Int) {
        val fragment = fragmentMap.getOrPut(id) {
            when (id) {
                R.id.nav_home -> HomeFragment()
                R.id.nav_list -> ListFragment()
                R.id.nav_stats -> StatsFragment()
                R.id.nav_settings -> SettingsFragment()
                else -> throw IllegalArgumentException("未知导航项：$id")
            }
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    companion object {
        /** 指定初始选中的底部导航项（取值 R.id.nav_*），供其他页面跳转到指定 Tab */
        const val EXTRA_NAV_TAB = "extra_nav_tab"
    }
}

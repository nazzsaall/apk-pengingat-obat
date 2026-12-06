package com.example.uasnazwapm

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupWithNavController
import com.example.uasnazwapm.databinding.ActivityMainBinding
import com.example.uasnazwapm.viewmodel.MainViewModel

/**
 * Activity utama yang menjadi host NavController dan BottomNavigationView 4 tab.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var appBarConfiguration: AppBarConfiguration
    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Mengakses ViewModel agar lifecycle terikat sejak awal Activity dibuat
        mainViewModel

        setupWindowInsets()
        setupNavigation()
    }

    /**
     * Menyesuaikan padding system bar agar konten tidak tertutup status bar maupun navigation bar.
     */
    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(
                left = systemBars.left,
                top = systemBars.top,
                right = systemBars.right
            )
            binding.bottomNavigation.updatePadding(bottom = systemBars.bottom)
            insets
        }
    }

    /**
     * Menghubungkan Navigation Component dengan MaterialToolbar dan BottomNavigationView.
     */
    private fun setupNavigation() {
        setSupportActionBar(binding.topAppBar)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.navHostFragment) as NavHostFragment
        val navController = navHostFragment.navController

        // 4 tab utama yang tidak menampilkan tombol back di toolbar
        appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.homeFragment,
                R.id.medicineListFragment,
                R.id.historyFragment,
                R.id.profileFragment
            )
        )

        binding.topAppBar.setupWithNavController(navController, appBarConfiguration)
        binding.bottomNavigation.setupWithNavController(navController)

        // Menyembunyikan BottomNavigationView pada layar autentikasi dan halaman detail/form
        navController.addOnDestinationChangedListener { _, destination, _ ->
            val hideBottomNav = destination.id == R.id.loginFragment ||
                destination.id == R.id.registerFragment ||
                destination.id == R.id.medicineFormFragment ||
                destination.id == R.id.medicineDetailFragment

            binding.bottomNavigation.visibility = if (hideBottomNav) View.GONE else View.VISIBLE
            binding.bottomNavDivider.visibility = if (hideBottomNav) View.GONE else View.VISIBLE

            // Toolbar disembunyikan di halaman Login agar fokus pada kartu masuk
            val hideToolbar = destination.id == R.id.loginFragment
            binding.topAppBar.visibility = if (hideToolbar) View.GONE else View.VISIBLE
            binding.topAppBarDivider.visibility = if (hideToolbar) View.GONE else View.VISIBLE
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.navHostFragment) as NavHostFragment
        return navHostFragment.navController.navigateUp(appBarConfiguration) ||
            super.onSupportNavigateUp()
    }
}

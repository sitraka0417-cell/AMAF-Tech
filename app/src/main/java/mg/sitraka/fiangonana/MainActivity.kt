package mg.sitraka.fiangonana

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.sitraka.fiangonana.sabbath.Loc
import mg.sitraka.fiangonana.sabbath.SabbathAlarms
import mg.sitraka.fiangonana.ui.AppRoot
import mg.sitraka.fiangonana.ui.AppTheme
import mg.sitraka.fiangonana.ui.AppViewModel

class MainActivity : ComponentActivity() {
    private val target = mutableStateOf<String?>(null)

    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        Loc.requestUpdate(this)
        SabbathAlarms.scheduleAll(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        target.value = intent?.getStringExtra("target")

        if (savedInstanceState == null) {
            val need = mutableListOf<String>()
            if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) need += Manifest.permission.POST_NOTIFICATIONS
            if (!Loc.hasPermission(this)) {
                need += Manifest.permission.ACCESS_COARSE_LOCATION
                need += Manifest.permission.ACCESS_FINE_LOCATION
            }
            if (need.isNotEmpty()) permLauncher.launch(need.toTypedArray())
        }

        setContent {
            val vm: AppViewModel = viewModel()
            val theme by vm.theme.collectAsState()
            val scale by vm.textScale.collectAsState()
            AppTheme(theme, scale) { AppRoot(vm, target) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        target.value = intent.getStringExtra("target")
    }
}

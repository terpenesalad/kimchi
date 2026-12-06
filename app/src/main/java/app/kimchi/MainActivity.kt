package app.kimchi

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.kimchi.data.Store
import app.kimchi.reminders.Reminders
import app.kimchi.ui.App
import app.kimchi.ui.KimchiTheme
import app.kimchi.widget.TodayWidget

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        Store.init(this)
        val appContext = applicationContext
        Store.onChange = { TodayWidget.refresh(appContext) }
        Reminders.ensureChannel(this)
        setContent {
            KimchiTheme {
                App()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        TodayWidget.refresh(applicationContext)
    }
}

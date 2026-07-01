import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.kochbananenchips.getreadydeck.App
import java.io.File

fun main() = application {
    val userHome = System.getProperty("user.home")
    val storageDir = File(userHome, ".getreadydeck").absolutePath
    Window(
        onCloseRequest = ::exitApplication,
        title = "GetReadyDeck",
    ) {
        App(storageDir = storageDir)
    }
}

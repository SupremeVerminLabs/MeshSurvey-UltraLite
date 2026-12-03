package meshsurvey.desktop

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import meshsurvey.core.engine.Edition
import meshsurvey.core.engine.SurveyEngine
import meshsurvey.core.engine.Station
import meshsurvey.core.preset.FileBackupStore
import meshsurvey.core.store.DataDirLock
import meshsurvey.core.store.DataFolders
import meshsurvey.core.store.Schema
import meshsurvey.core.store.JdbcSqlDriver
import meshsurvey.core.store.SqlStore
import meshsurvey.ui.JvmClock
import meshsurvey.ui.MeshSurveyApp
import java.io.File
import kotlin.system.exitProcess

val APP_VERSION: String = System.getProperty("meshsurvey.version") ?: MainMarker::class.java.`package`?.implementationVersion ?: "0.1.0"
private object MainMarker

fun main(args: Array<String>) {
    // Used by CI on the *installed* app to prove the bundled runtime has everything it needs.
    val st = args.indexOf("--self-test")
    if (st >= 0) exitProcess(SelfTest.run(File(args.getOrNull(st + 1) ?: "meshsurvey-selftest.json")))
    // Used by CI to render the UI with simulated data for layout and contrast review.
    val rs = args.indexOf("--render-screens")
    if (rs >= 0) exitProcess(Screens.run(File(args.getOrNull(rs + 1) ?: "screens")))
    // Bench checks of USB-connected radios for the hardware validation list (see Bench.kt and docs/HARDWARE_SESSION.md)
    if ("--bench" in args) exitProcess(Bench.run(args.toList()))

    // Ultra Lite's own folder (settings, crash and launch logs, and its data unless MeshSurvey's folder was chosen).
    val ownHome = File(System.getProperty("meshsurvey.home") ?: (System.getProperty("user.home") + File.separator + ".meshsurvey-ultralite")).apply { mkdirs() }
    // The Windows launcher has no console, so write any crash to a file the user can send us.
    val crashLog = File(ownHome, "crash.log")
    fun logCrash(where: String, e: Throwable) = runCatching {
        crashLog.appendText("=== ${java.time.Instant.now()} MeshSurvey Ultra Lite $APP_VERSION ($where) ===\n${e.stackTraceToString()}\n")
    }
    Thread.setDefaultUncaughtExceptionHandler { t, e -> logCrash("thread ${t.name}", e) }
    // MeshSurvey is the primary app: its folder is used only if the user chose it (Settings), and only at exactly this
    // app's database format, so Ultra Lite never upgrades MeshSurvey's database. Otherwise the app's own folder.
    val choice = if (System.getProperty("meshsurvey.home") != null) DataFolders.Choice(ownHome, false)
        else DataFolders.resolve(ownHome, File(System.getProperty("user.home")))
    // One app per data folder, taken before the database is opened: opening it runs startup recovery, which would mark a
    // survey that another running copy is still recording as interrupted (audit IND-01). In the shared folder the lock is
    // also what keeps MeshSurvey and Ultra Lite from having it open at the same time.
    var home = choice.dir.apply { mkdirs() }
    lockOrRefuse(home, ownHome)
    if (choice.shared) DataFolders.sharedProblem(home, Schema.version)?.let { why ->
        HeldLock.lock?.close(); HeldLock.lock = null
        runCatching { File(ownHome, "launch.log").appendText("${java.time.Instant.now()} MeshSurvey Ultra Lite $APP_VERSION: MeshSurvey's folder not used: $why\n") }
        if (!java.awt.GraphicsEnvironment.isHeadless()) runCatching {
            javax.swing.JOptionPane.showMessageDialog(null, "$why\n\nUltra Lite opens its own data folder this time.",
                "MeshSurvey's data folder not used", javax.swing.JOptionPane.INFORMATION_MESSAGE)
        }
        home = ownHome
        lockOrRefuse(home, ownHome)
    }
    sharedDataFolder = home != ownHome
    ultraLiteHome = ownHome
    try { runApp(home) } catch (e: Throwable) { logCrash("startup", e); throw e }
}

/** The folder of Ultra Lite's own settings and logs, and whether the data in use is MeshSurvey's shared folder. */
var ultraLiteHome: File? = null; private set
var sharedDataFolder = false; private set

private fun lockOrRefuse(home: File, logDir: File) {
    when (val lock = DataDirLock.tryAcquire(home)) {
        is DataDirLock.Result.Acquired -> HeldLock.lock = lock.lock
        is DataDirLock.Result.Busy -> refuseLaunch(logDir, "MeshSurvey Ultra Lite is already running",
            "MeshSurvey Ultra Lite (or MeshSurvey) is already open on this computer, using the data folder\n${lock.dir}\n\n" +
                "Only one app can use that folder at a time, so recordings stay intact. Switch to the open window " +
                "(check the taskbar), or close it first and then start MeshSurvey Ultra Lite again.")
        is DataDirLock.Result.Failed -> refuseLaunch(logDir, "MeshSurvey Ultra Lite cannot start",
            "MeshSurvey Ultra Lite could not lock its data folder\n${lock.dir}\n(${lock.reason}).\n\n" +
                "To protect your recordings it will not open the database without that lock. Check that the folder " +
                "is on a local drive you can write to.")
    }
}

/** Keeps the lock reachable for the life of the process (an unreachable file handle can be closed by the runtime). */
private object HeldLock { @Volatile var lock: DataDirLock? = null }

/** Second launch: record it (the Windows launcher has no console), tell the user, and exit without touching the store. */
private fun refuseLaunch(home: File, title: String, message: String): Nothing {
    runCatching { File(home, "launch.log").appendText("${java.time.Instant.now()} MeshSurvey Ultra Lite $APP_VERSION: launch refused: $title\n") }
    System.err.println("$title: $message")
    if (!java.awt.GraphicsEnvironment.isHeadless()) runCatching {
        javax.swing.JOptionPane.showMessageDialog(null, message, title, javax.swing.JOptionPane.WARNING_MESSAGE)
    }
    exitProcess(3)
}

private fun runApp(home: File) {
    val store = SqlStore(JdbcSqlDriver("jdbc:sqlite:" + File(home, "meshsurvey.db").absolutePath))
    val station = Station(store, JvmClock(), Edition.LITE, APP_VERSION, meshCore = false, configBackups = FileBackupStore(File(home, "preset-backups")),
        simStoreFactory = { SqlStore(JdbcSqlDriver("jdbc:sqlite:" + File(home, "simulation.db").absolutePath)) })
    val engine = station.primary
    val platform = DesktopPlatform(home, engine)

    // app icon (branding/meshsurvey-logo-1024.png, scaled); a missing resource just leaves the default icon
    val appIcon = runCatching {
        Thread.currentThread().contextClassLoader.getResourceAsStream("meshsurvey-icon.png")!!.use { st ->
            BitmapPainter(org.jetbrains.skia.Image.makeFromEncoded(st.readBytes()).toComposeImageBitmap())
        }
    }.getOrNull()
    application {
        val windowState = rememberWindowState(size = DpSize(1200.dp, 820.dp))
        // Closing waits briefly while a radio is still being restored to its own preset (review GUI-14/FN-20).
        var closing by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
        if (closing) LaunchedEffect(Unit) {
            val until = System.currentTimeMillis() + 5_000
            while (station.receivers.value.any { it.isClosing } && System.currentTimeMillis() < until) {
                station.tick(); kotlinx.coroutines.delay(250)
            }
            exitApplication()
        }
        Window(onCloseRequest = { station.receivers.value.forEach { it.disconnect() }; platform.stopGps(); closing = true },
            title = "MeshSurvey Ultra Lite — Meshtastic wardriving", state = windowState, icon = appIcon) {
            // No unattended transmission: a minimised window stops any automated test session.
            LaunchedEffect(windowState.isMinimized) { if (windowState.isMinimized) station.onAppBackground() else station.onAppForeground() }
            MeshSurveyApp(station, platform, runTickLoop = true)
        }
    }
}

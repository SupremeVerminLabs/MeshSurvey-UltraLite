package meshsurvey.core.store

import java.io.File
import java.io.RandomAccessFile

/**
 * Where MeshSurvey Ultra Lite keeps its data (desktop).
 *
 * MeshSurvey is the primary app. By default Ultra Lite uses its own folder (`~/.meshsurvey-ultralite`), with the same
 * database format, so sessions can move between the two apps. The user can choose to use MeshSurvey's own folder
 * (`~/.meshsurvey`) instead; the choice is a small file in Ultra Lite's folder and takes effect at the next start.
 *
 * In that shared mode Ultra Lite **never upgrades** MeshSurvey's database: it is used only when its format version is exactly
 * this app's. The single-app lock ([DataDirLock]) keeps the two apps from having the folder open at the same time.
 */
object DataFolders {
    const val CHOICE_FILE = "data-folder.txt"
    const val SHARED_VALUE = "meshsurvey"
    const val DB_NAME = "meshsurvey.db"

    data class Choice(val dir: File, val shared: Boolean)

    fun meshSurveyFolder(userHome: File) = File(userHome, ".meshsurvey")

    fun resolve(ownHome: File, userHome: File): Choice {
        val v = runCatching { File(ownHome, CHOICE_FILE).readText().trim() }.getOrNull()
        return if (v == SHARED_VALUE) Choice(meshSurveyFolder(userHome), true) else Choice(ownHome, false)
    }

    /** Remembers the choice in Ultra Lite's own folder; it applies from the next start. */
    fun setShared(ownHome: File, shared: Boolean) {
        ownHome.mkdirs()
        val f = File(ownHome, CHOICE_FILE)
        if (shared) f.writeText(SHARED_VALUE + "\n") else f.delete()
    }

    /** The database's format version from the SQLite file header (user_version, offset 60), without opening it. Null if unreadable. */
    fun schemaVersionOf(db: File): Int? = runCatching {
        if (!db.isFile || db.length() < 100) return null
        RandomAccessFile(db, "r").use { r ->
            val head = ByteArray(16); r.readFully(head)
            if (!head.decodeToString().startsWith("SQLite format 3")) return null
            r.seek(60); r.readInt()
        }
    }.getOrNull()

    /** Why MeshSurvey's folder cannot be used right now, or null when it can. Never changes anything. */
    fun sharedProblem(dir: File, appSchema: Int): String? {
        val v = schemaVersionOf(File(dir, DB_NAME))
            ?: return "MeshSurvey's data folder ($dir) has no database yet: open MeshSurvey once first."
        return when {
            v < appSchema -> "MeshSurvey's database is an older format (v$v) than this app (v$appSchema). Update MeshSurvey and open it once: " +
                "Ultra Lite never upgrades MeshSurvey's database."
            v > appSchema -> "MeshSurvey's database is a newer format (v$v) than this app (v$appSchema). Update MeshSurvey Ultra Lite."
            else -> null
        }
    }
}

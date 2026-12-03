package meshsurvey.core

import meshsurvey.core.store.DataFolders
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Ultra Lite's own data folder by default; MeshSurvey's folder only when chosen, and never upgraded. */
class DataFoldersTest {
    private fun tmp() = Files.createTempDirectory("ms-folders").toFile()

    /** A file with an SQLite header whose user_version (offset 60, big-endian) is [v]. */
    private fun fakeDb(f: File, v: Int) {
        val b = ByteArray(100)
        "SQLite format 3\u0000".encodeToByteArray().copyInto(b)
        b[60] = (v ushr 24).toByte(); b[61] = (v ushr 16).toByte(); b[62] = (v ushr 8).toByte(); b[63] = v.toByte()
        f.parentFile.mkdirs(); f.writeBytes(b)
    }

    @Test fun ownFolderByDefault() {
        val user = tmp(); val own = File(user, ".meshsurvey-ultralite")
        val c = DataFolders.resolve(own, user)
        assertFalse(c.shared); assertEquals(own, c.dir)
    }

    @Test fun choosingMeshSurveysFolderIsRememberedAndCanBeUndone() {
        val user = tmp(); val own = File(user, ".meshsurvey-ultralite")
        DataFolders.setShared(own, true)
        val c = DataFolders.resolve(own, user)
        assertTrue(c.shared); assertEquals(File(user, ".meshsurvey"), c.dir)
        DataFolders.setShared(own, false)
        assertFalse(DataFolders.resolve(own, user).shared)
    }

    @Test fun readsTheSchemaVersionFromTheFileHeaderWithoutOpeningTheDatabase() {
        val f = File(tmp(), "meshsurvey.db"); fakeDb(f, 12)
        assertEquals(12, DataFolders.schemaVersionOf(f))
        assertNull(DataFolders.schemaVersionOf(File(tmp(), "missing.db")))
        val junk = File(tmp(), "junk.db"); junk.writeText("not a database")
        assertNull(DataFolders.schemaVersionOf(junk))
    }

    @Test fun aSharedDatabaseIsOnlyUsedAtExactlyThisAppsVersion() {
        val dir = tmp(); val db = File(dir, DataFolders.DB_NAME)
        assertNotNull(DataFolders.sharedProblem(dir, appSchema = 12)).let { assertTrue("open MeshSurvey once" in it, it) }   // no database yet
        fakeDb(db, 11)
        assertNotNull(DataFolders.sharedProblem(dir, appSchema = 12)).let { assertTrue("never upgrades" in it, it) }         // older: would need an upgrade
        fakeDb(db, 13)
        assertNotNull(DataFolders.sharedProblem(dir, appSchema = 12)).let { assertTrue("Update MeshSurvey Ultra Lite" in it, it) }
        fakeDb(db, 12)
        assertNull(DataFolders.sharedProblem(dir, appSchema = 12))
        assertEquals(12, DataFolders.schemaVersionOf(db))                                                                // the file was not touched
    }
}

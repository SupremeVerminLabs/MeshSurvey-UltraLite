package meshsurvey.core

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** LICENSE, NOTICE and the licence block in Settings → About (ui LicenseCredits.kt) stay in step. */
class LicenseFilesTest {
    private fun root(): File = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "LICENSE").isFile }

    @Test fun aboutNamesTheLicenceInLicenseFile() {
        val r = root()
        assertTrue(File(r, "LICENSE").readText().startsWith("Supreme Vermin Labs Community License, version 1.0"), "LICENSE heading changed")
        val about = File(r, "ui/src/commonMain/kotlin/meshsurvey/ui/LicenseCredits.kt").readText()
        assertTrue(about.contains("\"Supreme Vermin Labs Community License 1.0\""), "About names another licence")
    }

    @Test fun noticeCoversTheCreditedParts() {
        val notice = File(root(), "NOTICE").readText()
        listOf("GeoNames", "OpenStreetMap", "USGS", "jSerialComm", "usb-serial-for-android", "sqlite-jdbc").forEach {
            assertTrue(notice.contains(it), "NOTICE is missing $it")
        }
    }
}

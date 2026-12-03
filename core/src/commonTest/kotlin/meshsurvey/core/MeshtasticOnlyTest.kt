package meshsurvey.core

import meshsurvey.core.MeshCoreTest.ProbeLink
import meshsurvey.core.radio.LinkKind
import meshsurvey.core.radio.MeshProtocol
import meshsurvey.core.radio.RadioClient
import meshsurvey.core.radio.RadioListener
import meshsurvey.core.radio.RadioState
import meshsurvey.core.util.ManualClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** MeshSurvey Ultra Lite is Meshtastic only: no MeshCore probe, and a known MeshCore link is refused. */
class MeshtasticOnlyTest {
    @Test fun anUnidentifiedLinkIsTreatedAsMeshtasticAtOnceWithoutAMeshCoreProbe() {
        val rc = RadioClient(ManualClock(), meshCore = false); val link = ProbeLink()
        rc.connect(link)
        assertTrue(link.mc.isEmpty())                                        // nothing in MeshCore framing is ever sent
        assertEquals(MeshProtocol.MESHTASTIC, link.set)
        assertEquals(1, link.sent.size)                                      // the Meshtastic configuration request, straight away
    }

    @Test fun aLinkKnownToBeMeshCoreIsRefusedWithAClearMessage() {
        val rc = RadioClient(ManualClock(), meshCore = false); val link = ProbeLink(MeshProtocol.MESHCORE, LinkKind.BLE)
        val details = ArrayList<String>()
        rc.addListener(object : RadioListener { override fun onRadioState(state: RadioState, detail: String) { details += detail } })
        rc.connect(link)
        assertEquals(RadioState.FAILED, rc.state)
        assertTrue(details.last().contains("Meshtastic only"), details.last())
        assertTrue(link.mc.isEmpty() && link.sent.isEmpty())                 // nothing sent to it at all
    }
}

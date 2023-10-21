package departures

import net.HttpLoader
import se.locutus.proto.Ng
import java.time.Clock
import javax.inject.Inject

class DepartureDataLoaderImpl @Inject constructor(val httpLoader : HttpLoader): DepartureDataLoader {
    override fun invoke(siteId: Ng.SiteId): DepartureData {
        check(siteId.strSiteId.isNotEmpty()) { "Can only handle strSiteId "}
        val url = departureBoardFUrlFor(siteId.strSiteId)
        // TODO: Handle and reports errors here..
        val data = httpLoader(url)
        val resRobot = fromJsonToResRobotData(data)
        return DepartureData(siteId.strSiteId, resRobot, Clock.systemDefaultZone())
    }
}
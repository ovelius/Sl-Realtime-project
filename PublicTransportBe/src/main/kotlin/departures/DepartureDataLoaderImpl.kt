package departures

import net.HttpLoader
import reportException
import reportStat
import se.locutus.proto.Ng
import java.lang.Exception
import java.time.Clock
import javax.inject.Inject

class DepartureDataLoaderImpl @Inject constructor(val httpLoader : HttpLoader): DepartureDataLoader {
    override fun invoke(siteId: Ng.SiteId): DepartureData {
        check(siteId.strSiteId.isNotEmpty()) { "Can only handle strSiteId "}
        val url = departureBoardFUrlFor(siteId.strSiteId)
        try {
            val data = httpLoader(url)
            val resRobot = fromJsonToResRobotData(data)
            return DepartureData(siteId.strSiteId, resRobot, Clock.systemDefaultZone())
        } catch (e: Exception) {
            reportStat("exception_loading_${siteId}")
            reportException(e)
            throw e
        }
    }
}
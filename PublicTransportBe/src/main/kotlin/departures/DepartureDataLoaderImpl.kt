package departures

import net.HttpLoader
import se.locutus.proto.Ng
import se.locutus.proto.Ng.ResRobotOperatorEnum
import se.locutus.reportStat
import java.lang.Exception
import java.time.Clock
import javax.inject.Inject

class DepartureDataLoaderImpl @Inject constructor(val httpLoader : HttpLoader,
                                                  val operatorConfigCache: OperatorConfigCache
): DepartureDataLoader {

    private val nameReplace = { op: ResRobotOperatorEnum, it : String ->
        sanitizeDirection(replaceStrangeStrings(it))
    }

    override fun invoke(siteId: Ng.SiteId, durationMinutes : Int): DepartureData {
        check(siteId.strSiteId.isNotEmpty()) { "Can only handle strSiteId "}
        val url = departureBoardFUrlFor(siteId.strSiteId, durationMinutes)
        try {
            val data = httpLoader(url)
            val resRobot = fromJsonToResRobotData(data)
            return DepartureData(siteId.strSiteId, resRobot, Clock.systemDefaultZone(), nameReplace)
        } catch (e: Exception) {
            reportStat("exception_loading_${siteId}")
            throw e
        }
    }

}
import db.OperatorConfigDb
import departures.*
import main.ConfigProvider
import org.assertj.core.api.Assertions.assertThat
import se.locutus.getAllStats
import se.locutus.proto.Ng
import se.locutus.proto.Ng.OperatorConfig
import se.locutus.proto.Ng.ResRobotOperatorEnum
import se.locutus.resetAll
import java.time.Clock
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.fail

class DepartureDataTest {
    val metaDataFunction : (key : ResRobotOperatorEnum) -> OperatorConfigDb = {
        println("Loading Metadata for $it")
        OperatorConfigDb(it,
            OperatorConfig.newBuilder()
                .putDepartureMetadata("BUS_179", Ng.TrafficMetaData.newBuilder().setColor(123).build()).build())
            .markPersistedForTest()
    }

    private val nameReplace : DepartureNameReplacer = { _, _,  it : String ->
        it
    }

    @BeforeTest
    fun reset() {
        resetAll()
    }

    @Test
    fun testParseResRobotData() {
        val data = DepartureDataTest::class.java.getResource("kista.json")!!.readText(Charsets.UTF_8)
        val resRobot = fromJsonToResRobotData(data)

        val dep = DepartureData("123", resRobot, Clock.systemDefaultZone(), nameReplace)

        assertThat(dep.departures).hasSize(23)

        val departure = dep.departures[0].toDepartureData(metaDataFunction, ConfigProvider(Ng.ServerSideConfig.getDefaultInstance()))

        assertThat(departure).isEqualTo( Ng.DepartureData.newBuilder()
            .setCanonicalName("179 Sollentuna station")
            .setGroupOfLineId("179".hashCode())
            .setColor(123)
            .setDirectionId(1)
            .setTrafficType(Ng.NgTrafficType.BUS)
            .setOperator(Ng.ResRobotOperatorEnum.SL)
            .setIsRealtime(true)
            .setOperatorName("SL")
            .build())
    }

    @Test
    fun testParseResRobotDataWithNameReplace() {
        val data = DepartureDataTest::class.java.getResource("kista.json")!!.readText(Charsets.UTF_8)
        val resRobot = fromJsonToResRobotData(data)
        // Replace with cool string!
        val dep = DepartureData("123", resRobot, Clock.systemDefaultZone()) { _, _, _ -> ":)"}

        val departure = dep.departures[0].toDepartureData(metaDataFunction, ConfigProvider(Ng.ServerSideConfig.getDefaultInstance()))

        assertThat(departure.canonicalName).isEqualTo("179 :)")
    }

    @Test
    fun testNoDepartures() {
        val data = DepartureDataTest::class.java.getResource("empty.json")!!.readText(Charsets.UTF_8)
        val resRobot = fromJsonToResRobotData(data)
        val dep = DepartureData("123", resRobot, Clock.systemDefaultZone(), nameReplace)

        assertThat(dep.departures).isEmpty()
    }

    @Test
    fun testParseResRobotDataMapDepartures() {
        val data = DepartureDataTest::class.java.getResource("fridhemsplan.json")!!.readText(Charsets.UTF_8)
        val resRobot = fromJsonToResRobotData(data)
        val dep = DepartureData("123", resRobot, Clock.systemDefaultZone(), nameReplace)

        val lineMaps = mutableMapOf<String, MutableList<SingleDepartureData>>()

        for (departure in dep.departures) {
            val lineId = departure.lineId
            if (!lineMaps.containsKey(lineId)) {
                lineMaps[lineId] = mutableListOf()
            }
            lineMaps[lineId]!!.add(departure)
        }


        for (lineId in lineMaps.keys) {
            val directionsForLine = mutableMapOf<String, MutableList<SingleDepartureData>>()
            for (departure in lineMaps[lineId]!!) {
                val direction = departure.directionFlag
                if (!directionsForLine.containsKey(direction)) {
                    directionsForLine[direction] = mutableListOf()
                }
                directionsForLine[direction]!!.add(departure)
            }

            val expectedSizes = mapOf(
                "1275000400001" to mapOf("1" to 8, "2" to 8),
                "1275001100001" to mapOf("1" to 7, "2" to 7),
                "1275001900001" to mapOf("1" to 6, "2" to 6),
                "1275006100001" to mapOf("1" to 3, "2" to 3),
                "1275001000001" to mapOf("1" to 6, "2" to 6),
                "1277098400001" to mapOf("1" to 3, "2" to 3),
                "1275001700001" to mapOf("1" to 6, "2" to 6),
                "1275000100001" to mapOf("1" to 7, "2" to 6),
                "1275001800001" to mapOf("1" to 6, "2" to 6),
                "1275005600001" to mapOf("1" to 2, "2" to 2),
                "1275005400001" to mapOf("1" to 3, "2" to 3),
                )

            println("Got line $lineId with directions:")
            for (direction in directionsForLine.keys) {
                println("Direction $direction size: ${directionsForLine[direction]!!.size}")
                val expectedSize = checkNotNull(checkNotNull(expectedSizes[lineId]) {
                    "Missing line data for $lineId"
                } [direction]) {
                    "Missing direction data for LineId $lineId direction $direction"
                }
                assertThat(directionsForLine[direction]!!.size).`as`("$lineId with direction $direction is size $expectedSize")
                    .isEqualTo(expectedSize)
            }
            /*
            Got line 1275000400001 with directions:
            Direction 1 : [SingleDepartureData(lineNumber='4', destination='Gullmarsplan T-bana', trafficType=BUS, departureTime=Sun Oct 22 15:31:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:33:00 CEST 2023), SingleDepartureData(lineNumber='4', destination='Gullmarsplan T-bana', trafficType=BUS, departureTime=Sun Oct 22 15:39:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:45:00 CEST 2023), SingleDepartureData(lineNumber='4', destination='Gullmarsplan T-bana', trafficType=BUS, departureTime=Sun Oct 22 15:47:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:49:00 CEST 2023), SingleDepartureData(lineNumber='4', destination='Gullmarsplan T-bana', trafficType=BUS, departureTime=Sun Oct 22 15:55:00 CEST 2023, realtimeDeparture=Sun Oct 22 16:00:00 CEST 2023), SingleDepartureData(lineNumber='4', destination='Gullmarsplan T-bana', trafficType=BUS, departureTime=Sun Oct 22 16:03:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='4', destination='Gullmarsplan T-bana', trafficType=BUS, departureTime=Sun Oct 22 16:11:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='4', destination='Gullmarsplan T-bana', trafficType=BUS, departureTime=Sun Oct 22 16:19:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='4', destination='Gullmarsplan T-bana', trafficType=BUS, departureTime=Sun Oct 22 16:27:00 CEST 2023, realtimeDeparture=null)]
            Direction 2 : [SingleDepartureData(lineNumber='4', destination='Radiohuset', trafficType=BUS, departureTime=Sun Oct 22 15:32:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:38:00 CEST 2023), SingleDepartureData(lineNumber='4', destination='Radiohuset', trafficType=BUS, departureTime=Sun Oct 22 15:40:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:40:00 CEST 2023), SingleDepartureData(lineNumber='4', destination='Radiohuset', trafficType=BUS, departureTime=Sun Oct 22 15:48:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:48:00 CEST 2023), SingleDepartureData(lineNumber='4', destination='Radiohuset', trafficType=BUS, departureTime=Sun Oct 22 15:56:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='4', destination='Radiohuset', trafficType=BUS, departureTime=Sun Oct 22 16:04:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='4', destination='Radiohuset', trafficType=BUS, departureTime=Sun Oct 22 16:12:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='4', destination='Radiohuset', trafficType=BUS, departureTime=Sun Oct 22 16:20:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='4', destination='Radiohuset', trafficType=BUS, departureTime=Sun Oct 22 16:28:00 CEST 2023, realtimeDeparture=null)]
            Got line 1275001100001 with directions:
            Direction 1 : [SingleDepartureData(lineNumber='11', destination='Akalla T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:33:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:34:00 CEST 2023), SingleDepartureData(lineNumber='11', destination='Akalla T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:43:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:43:00 CEST 2023), SingleDepartureData(lineNumber='11', destination='Akalla T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:53:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:53:00 CEST 2023), SingleDepartureData(lineNumber='11', destination='Akalla T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:03:00 CEST 2023, realtimeDeparture=Sun Oct 22 16:03:00 CEST 2023), SingleDepartureData(lineNumber='11', destination='Akalla T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:13:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='11', destination='Akalla T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:23:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='11', destination='Akalla T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:33:00 CEST 2023, realtimeDeparture=null)]
            Direction 2 : [SingleDepartureData(lineNumber='11', destination='Kungsträdgården T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:33:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:33:00 CEST 2023), SingleDepartureData(lineNumber='11', destination='Kungsträdgården T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:43:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:43:00 CEST 2023), SingleDepartureData(lineNumber='11', destination='Kungsträdgården T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:53:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:53:00 CEST 2023), SingleDepartureData(lineNumber='11', destination='Kungsträdgården T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:03:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='11', destination='Kungsträdgården T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:13:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='11', destination='Kungsträdgården T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:23:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='11', destination='Kungsträdgården T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:33:00 CEST 2023, realtimeDeparture=null)]
            Got line 1275001900001 with directions:
            Direction 1 : [SingleDepartureData(lineNumber='19', destination='Alvik T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:34:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:34:00 CEST 2023), SingleDepartureData(lineNumber='19', destination='Alvik T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:44:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:44:00 CEST 2023), SingleDepartureData(lineNumber='19', destination='Alvik T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:54:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:54:00 CEST 2023), SingleDepartureData(lineNumber='19', destination='Alvik T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:04:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='19', destination='Alvik T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:14:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='19', destination='Alvik T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:24:00 CEST 2023, realtimeDeparture=null)]
            Direction 2 : [SingleDepartureData(lineNumber='19', destination='Hagsätra T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:42:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='19', destination='Hagsätra T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:52:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='19', destination='Hagsätra T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:02:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='19', destination='Hagsätra T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:12:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='19', destination='Hagsätra T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:22:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='19', destination='Hagsätra T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:32:00 CEST 2023, realtimeDeparture=null)]
            Got line 1275000100001 with directions:
            Direction 1 : [SingleDepartureData(lineNumber='1', destination='Essingetorget', trafficType=BUS, departureTime=Sun Oct 22 15:34:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:40:00 CEST 2023), SingleDepartureData(lineNumber='1', destination='Essingetorget', trafficType=BUS, departureTime=Sun Oct 22 15:44:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:47:00 CEST 2023), SingleDepartureData(lineNumber='1', destination='Essingetorget', trafficType=BUS, departureTime=Sun Oct 22 15:53:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:55:00 CEST 2023), SingleDepartureData(lineNumber='1', destination='Essingetorget', trafficType=BUS, departureTime=Sun Oct 22 16:03:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='1', destination='Essingetorget', trafficType=BUS, departureTime=Sun Oct 22 16:13:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='1', destination='Essingetorget', trafficType=BUS, departureTime=Sun Oct 22 16:23:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='1', destination='Essingetorget', trafficType=BUS, departureTime=Sun Oct 22 16:32:00 CEST 2023, realtimeDeparture=null)]
            Direction 2 : [SingleDepartureData(lineNumber='1', destination='Stockholm Frihamnen', trafficType=BUS, departureTime=Sun Oct 22 15:37:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:37:00 CEST 2023), SingleDepartureData(lineNumber='1', destination='Stockholm Frihamnen', trafficType=BUS, departureTime=Sun Oct 22 15:47:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='1', destination='Stockholm Frihamnen', trafficType=BUS, departureTime=Sun Oct 22 15:57:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='1', destination='Stockholm Frihamnen', trafficType=BUS, departureTime=Sun Oct 22 16:07:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='1', destination='Stockholm Frihamnen', trafficType=BUS, departureTime=Sun Oct 22 16:17:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='1', destination='Stockholm Frihamnen', trafficType=BUS, departureTime=Sun Oct 22 16:27:00 CEST 2023, realtimeDeparture=null)]
            Got line 1275006100001 with directions:
            Direction 2 : [SingleDepartureData(lineNumber='61', destination='Ruddammen', trafficType=BUS, departureTime=Sun Oct 22 15:35:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:35:00 CEST 2023), SingleDepartureData(lineNumber='61', destination='Ruddammen', trafficType=BUS, departureTime=Sun Oct 22 15:55:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='61', destination='Ruddammen', trafficType=BUS, departureTime=Sun Oct 22 16:15:00 CEST 2023, realtimeDeparture=null)]
            Direction 1 : [SingleDepartureData(lineNumber='61', destination='Moa Martinsons torg', trafficType=BUS, departureTime=Sun Oct 22 15:44:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:44:00 CEST 2023), SingleDepartureData(lineNumber='61', destination='Moa Martinsons torg', trafficType=BUS, departureTime=Sun Oct 22 16:04:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='61', destination='Moa Martinsons torg', trafficType=BUS, departureTime=Sun Oct 22 16:24:00 CEST 2023, realtimeDeparture=null)]
            Got line 1275001800001 with directions:
            Direction 2 : [SingleDepartureData(lineNumber='18', destination='Farsta Strand T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:36:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:36:00 CEST 2023), SingleDepartureData(lineNumber='18', destination='Farsta Strand T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:46:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:46:00 CEST 2023), SingleDepartureData(lineNumber='18', destination='Farsta Strand T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:56:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:56:00 CEST 2023), SingleDepartureData(lineNumber='18', destination='Farsta Strand T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:06:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='18', destination='Farsta Strand T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:16:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='18', destination='Farsta Strand T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:26:00 CEST 2023, realtimeDeparture=null)]
            Direction 1 : [SingleDepartureData(lineNumber='18', destination='Hässelby Strand T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:37:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:37:00 CEST 2023), SingleDepartureData(lineNumber='18', destination='Hässelby Strand T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:47:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='18', destination='Hässelby Strand T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:57:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='18', destination='Hässelby Strand T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:07:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='18', destination='Hässelby Strand T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:17:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='18', destination='Hässelby Strand T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:27:00 CEST 2023, realtimeDeparture=null)]
            Got line 1275001000001 with directions:
            Direction 1 : [SingleDepartureData(lineNumber='10', destination='Hjulsta T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:38:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:38:00 CEST 2023), SingleDepartureData(lineNumber='10', destination='Hjulsta T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:48:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:48:00 CEST 2023), SingleDepartureData(lineNumber='10', destination='Hjulsta T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:58:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:58:00 CEST 2023), SingleDepartureData(lineNumber='10', destination='Hjulsta T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:08:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='10', destination='Hjulsta T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:18:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='10', destination='Hjulsta T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:28:00 CEST 2023, realtimeDeparture=null)]
            Direction 2 : [SingleDepartureData(lineNumber='10', destination='Kungsträdgården T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:38:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:38:00 CEST 2023), SingleDepartureData(lineNumber='10', destination='Kungsträdgården T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:48:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:48:00 CEST 2023), SingleDepartureData(lineNumber='10', destination='Kungsträdgården T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:58:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='10', destination='Kungsträdgården T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:08:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='10', destination='Kungsträdgården T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:18:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='10', destination='Kungsträdgården T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:28:00 CEST 2023, realtimeDeparture=null)]
            Got line 1275001700001 with directions:
            Direction 2 : [SingleDepartureData(lineNumber='17', destination='Skarpnäck T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:39:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:39:00 CEST 2023), SingleDepartureData(lineNumber='17', destination='Skarpnäck T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:49:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:49:00 CEST 2023), SingleDepartureData(lineNumber='17', destination='Skarpnäck T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:59:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:59:00 CEST 2023), SingleDepartureData(lineNumber='17', destination='Skarpnäck T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:09:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='17', destination='Skarpnäck T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:19:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='17', destination='Skarpnäck T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:29:00 CEST 2023, realtimeDeparture=null)]
            Direction 1 : [SingleDepartureData(lineNumber='17', destination='Åkeshov T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:40:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:40:00 CEST 2023), SingleDepartureData(lineNumber='17', destination='Åkeshov T-bana', trafficType=METRO, departureTime=Sun Oct 22 15:50:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:50:00 CEST 2023), SingleDepartureData(lineNumber='17', destination='Åkeshov T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:00:00 CEST 2023, realtimeDeparture=Sun Oct 22 16:00:00 CEST 2023), SingleDepartureData(lineNumber='17', destination='Åkeshov T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:10:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='17', destination='Åkeshov T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:20:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='17', destination='Åkeshov T-bana', trafficType=METRO, departureTime=Sun Oct 22 16:30:00 CEST 2023, realtimeDeparture=null)]
            Got line 1275005600001 with directions:
            Direction 2 : [SingleDepartureData(lineNumber='56', destination='Strandbergsgatan', trafficType=BUS, departureTime=Sun Oct 22 15:43:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:44:00 CEST 2023), SingleDepartureData(lineNumber='56', destination='Strandbergsgatan', trafficType=BUS, departureTime=Sun Oct 22 16:13:00 CEST 2023, realtimeDeparture=null)]
            Direction 1 : [SingleDepartureData(lineNumber='56', destination='Essingetorget', trafficType=BUS, departureTime=Sun Oct 22 15:44:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:44:00 CEST 2023), SingleDepartureData(lineNumber='56', destination='Essingetorget', trafficType=BUS, departureTime=Sun Oct 22 16:14:00 CEST 2023, realtimeDeparture=null)]
            Got line 1275005400001 with directions:
            Direction 1 : [SingleDepartureData(lineNumber='54', destination='Motalavägen', trafficType=BUS, departureTime=Sun Oct 22 15:45:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:45:00 CEST 2023), SingleDepartureData(lineNumber='54', destination='Motalavägen', trafficType=BUS, departureTime=Sun Oct 22 16:05:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='54', destination='Motalavägen', trafficType=BUS, departureTime=Sun Oct 22 16:25:00 CEST 2023, realtimeDeparture=null)]
            Direction 2 : [SingleDepartureData(lineNumber='54', destination='Reimersholme', trafficType=BUS, departureTime=Sun Oct 22 15:47:00 CEST 2023, realtimeDeparture=Sun Oct 22 15:47:00 CEST 2023), SingleDepartureData(lineNumber='54', destination='Reimersholme', trafficType=BUS, departureTime=Sun Oct 22 16:07:00 CEST 2023, realtimeDeparture=Sun Oct 22 16:07:00 CEST 2023), SingleDepartureData(lineNumber='54', destination='Reimersholme', trafficType=BUS, departureTime=Sun Oct 22 16:27:00 CEST 2023, realtimeDeparture=null)]
            Got line 1277098400001 with directions:
            Direction 2 : [SingleDepartureData(lineNumber='.', destination='Arlanda terminal 2-3 buss', trafficType=BUS, departureTime=Sun Oct 22 15:49:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='.', destination='Arlanda terminal 2-3 buss', trafficType=BUS, departureTime=Sun Oct 22 16:09:00 CEST 2023, realtimeDeparture=null), SingleDepartureData(lineNumber='.', destination='Arlanda terminal 2-3 buss', trafficType=BUS, departureTime=Sun Oct 22 16:29:00 CEST 2023, realtimeDeparture=null)]
            */
        }
        assertThat(dep.departures).hasSize(110)
    }

    @Test
    fun testMultipleDepartures() {
        loadDeparturesFrom("hallsberg.json", 7)
        loadDeparturesFrom("malmo.json", 69)
        loadDeparturesFrom("centralen.json", 126)
        loadDeparturesFrom("karlstad.json", 80)
        loadDeparturesFrom("goteborg.json", 73)
        loadDeparturesFrom("orebro.json", 49)
        loadDeparturesFrom("copenhagen.json", 8)

        // Check for unexpected events.
        // TODO: We should be able to remove this by recyling direction_flag from previous departure.
        val allStats = getAllStats().filter { !it.key.contains("missing_metadata") }
        assertThat(allStats).isEqualTo(
            mapOf("departures.ResRobotKt/123_direction_Kungsträdgården_displayNumber11_missing_direction_flag" to 1))
    }

    @Test
    fun testDirectionId() {
        val data = DepartureDataTest::class.java.getResource("fridhemsplan.json")!!.readText(Charsets.UTF_8)
        val resRobot = fromJsonToResRobotData(data)
        val dep = DepartureData("123", resRobot, Clock.systemDefaultZone(), nameReplace)

        assertThat(directionId(dep.departures[0])).isEqualTo(1)
        assertThat(reverseDirectionId(directionId(dep.departures[0]))).isEqualTo("1")
    }

    private fun loadDeparturesFrom(depFile : String, expectedCount : Int) {
        try {
            val depFile = DepartureDataTest::class.java.getResource(depFile)!!.readText(Charsets.UTF_8)
            val deps = DepartureData("123", fromJsonToResRobotData(depFile), Clock.systemDefaultZone(), nameReplace)

            assertThat(deps.departures).hasSize(expectedCount)

            // Make it pass.
            for (departure in deps.departures) {
                departure.toDepartureData(metaDataFunction, ConfigProvider(Ng.ServerSideConfig.getDefaultInstance()))
            }
        } catch (e : Exception) {
            fail("Couldn't load departures from $depFile: $e")
        }
    }
}
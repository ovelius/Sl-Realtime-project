import com.google.protobuf.util.JsonFormat
import se.locutus.proto.Ng
import se.locutus.proto.Ng.ServerSideConfig
import se.locutus.proto.Ng.TrafficMetaData
import java.text.SimpleDateFormat
import java.util.*


fun main(args: Array<String>) {
    println("Hello World!")

    // Try adding program arguments via Run/Debug configuration.
    // Learn more about running applications: https://www.jetbrains.com/help/idea/running-applications.html.
    println("Program arguments: ${args.joinToString()}")

    val p : MainComponent = DaggerMainComponent.create()

    println("Hello :!")

    val config = ServerSideConfig.newBuilder()
        .putTrafficMetaData("test", TrafficMetaData.newBuilder().setColor(213).build())
        .putTrafficMetaData("test2", TrafficMetaData.newBuilder().setColor(213).build())
        .putVariableSettings("variable", Ng.VariableSetting.newBuilder().setIntValue(2).setStrValue("asd").build())
        .putVariableSettings("variable2", Ng.VariableSetting.newBuilder().setIntValue(22).setStrValue("asd").build())
        .build()


    val isoFormat = SimpleDateFormat("yyyy-MM-dd HH:mm Z")
    isoFormat.timeZone = TimeZone.getTimeZone("CEST")

    val d = isoFormat.parse("2023-10-26 23:10 CEST")

    println("Data is $d")

            //println(JsonFormat.printer().print(config))

}
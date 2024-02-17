import departures.departureBoardFUrlFor
import departures.stopSearchUrl
import net.DaggerHttpClient
import net.HttpClient
import net.HttpLoader
import org.junit.jupiter.api.Test
import java.net.URI
import kotlin.test.BeforeTest
import kotlin.test.Ignore

class HttpGetTest {

    lateinit var loader : HttpLoader

    @BeforeTest
    fun setup() {
        val p : HttpClient = DaggerHttpClient.create()
        loader = p.getHttpLoader()
    }

    @Test
    @Ignore
    fun testGetStop() {
        val url = stopSearchUrl("Nyköpin")
        val data = loader(url)

        println("Got data $data")
    }

    @Test
    @Ignore
    fun getDataForStop() {
        val url = departureBoardFUrlFor("740000050", 30)
        val data = loader(url)

        println("Got data $data")
    }

    @Test
    @Ignore
    fun testFailed() {
        val url = URI("https://www.snalltaget.se/img/favicons/snalltaget-32.png")
        val data = loader(url)

        println("Got data $data")
    }
}
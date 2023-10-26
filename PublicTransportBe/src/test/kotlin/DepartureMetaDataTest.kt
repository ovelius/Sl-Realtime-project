import dagger.Component
import db.DatabaseComponent
import db.DepartureMetaData
import org.assertj.core.api.Assertions.assertThat
import se.locutus.proto.Ng
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class DepartureMetaDataTest {

    lateinit var db : TestDb
    lateinit var testDb : TestDbModule.TestDbCreator

    @Component(modules = [TestDbModule::class])
    interface TestDb : DatabaseComponent {
    }

    @BeforeTest
    fun createTable() {
        db = DaggerDepartureMetaDataTest_TestDb.create()
        testDb = TestDbModule.TestDbCreator(db.getConnection())
        testDb.createTables()
    }

    @AfterTest
    fun dropTable() {
        testDb.dropTables()
    }

    @Test
    fun testPersistence() {
        val meta = DepartureMetaData("123", Ng.TrafficMetaData.newBuilder().setColor(123).build())

        meta.persistToDb(db.getConnection())

        assertThat(meta.persisted).isTrue()

        val meta2 = DepartureMetaData("123", db.getConnection())

        assertThat(meta2.persisted).isTrue()
        assertThat(meta.data).isEqualTo(meta2.data)

        meta.data = Ng.TrafficMetaData.newBuilder().setColor(333).build()

        meta.updateToDb(db.getConnection())

        val meta3 = DepartureMetaData("123", db.getConnection())
        assertThat(meta2.data).isNotEqualTo(meta3.data)
    }
}
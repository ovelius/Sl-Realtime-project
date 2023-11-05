import dagger.Component
import db.DatabaseComponent
import db.OperatorConfigDb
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
        val config = OperatorConfigDb(Ng.ResRobotOperatorEnum.BAS4YOU, Ng.OperatorConfig.newBuilder()
            .putDepartureMetadata("test", Ng.TrafficMetaData.newBuilder().setColor(123).build())
            .build())

        config.updateOrPersist(db.getConnection())

        assertThat(config.persisted).isTrue()

        val config2 = OperatorConfigDb(Ng.ResRobotOperatorEnum.BAS4YOU, db.getConnection())

        assertThat(config2.persisted).isTrue()
        assertThat(config.data).isEqualTo(config2.data)

        config.data = Ng.OperatorConfig.newBuilder()
            .putDepartureMetadata("test", Ng.TrafficMetaData.newBuilder()
                .setColor(456)
                .build())
            .build()

        config.updateOrPersist(db.getConnection())

        val config3 = OperatorConfigDb(Ng.ResRobotOperatorEnum.BAS4YOU, db.getConnection())
        assertThat(config3.data).isEqualTo(config.data)
        assertThat(config3.data).isNotEqualTo(config2.data)
    }
}
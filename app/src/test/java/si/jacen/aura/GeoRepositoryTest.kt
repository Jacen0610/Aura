package si.jacen.aura

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import si.jacen.aura.data.network.AuraApi
import si.jacen.aura.data.repository.GeoRepositoryImpl

class GeoRepositoryTest {

    private val server = MockWebServer()
    private lateinit var repository: GeoRepositoryImpl

    @Before
    fun setup() {
        server.start()
        val json = Json { ignoreUnknownKeys = true }
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(AuraApi::class.java)
        repository = GeoRepositoryImpl(api)
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `城市搜索不限定国家`() = runBlocking {
        server.enqueue(
            MockResponse().setBody(
                """{"code":"200","location":[{"name":"London","id":"81CD7","lat":"51.50","lon":"-0.12","country":"United Kingdom"}]}""",
            ),
        )

        assertEquals(listOf("London"), repository.search("london").map { it.name })
        assertNull(server.takeRequest().requestUrl!!.queryParameter("range"))
    }

    @Test
    fun `查无地点返回空列表`() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(400).setBody(
                """{"error":{"status":400,"type":"https://dev.qweather.com/docs/resource/error-code/#no-such-location","title":"No Such Location"}}""",
            ),
        )
        assertTrue(repository.search("London").isEmpty())
    }

    @Test
    fun `其他 400 错误照常抛出`() {
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"error":{"title":"Invalid Parameter"}}"""))
        assertThrows(HttpException::class.java) { runBlocking { repository.search("x") } }
    }
}

package si.jacen.aura.data.repository

import retrofit2.HttpException
import si.jacen.aura.data.local.SettingsDataStore
import si.jacen.aura.data.network.AuraApi
import si.jacen.aura.data.network.dto.AirSnapshotDto
import si.jacen.aura.data.network.dto.WeatherSnapshotDto
import si.jacen.aura.data.network.dto.toAirQuality
import si.jacen.aura.data.network.dto.toDomain
import si.jacen.aura.data.network.dto.toWeatherBundle
import si.jacen.aura.domain.model.AirQuality
import si.jacen.aura.domain.model.Coordinate
import si.jacen.aura.domain.model.GeoCity
import si.jacen.aura.domain.model.MinutelyPrecip
import si.jacen.aura.domain.model.WeatherWarning
import si.jacen.aura.domain.model.WeatherBundle
import si.jacen.aura.domain.repository.AiRepository
import si.jacen.aura.domain.repository.AirRepository
import si.jacen.aura.domain.repository.GeoRepository
import si.jacen.aura.domain.repository.WeatherRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeatherRepositoryImpl @Inject constructor(
    private val api: AuraApi,
    private val settings: SettingsDataStore,
) : WeatherRepository {

    override suspend fun fetch(coordinate: Coordinate): WeatherBundle {
        val path = coordinate.latLonPath
        val current = api.weatherCurrent(path)
        val hourly = api.weatherHourly(path)
        val daily = api.weatherDaily(path)

        val snapshot = WeatherSnapshotDto(current, hourly, daily)
        runCatching { settings.saveWeatherSnapshot(snapshot) }

        return snapshot.toWeatherBundle()
    }

    override suspend fun fetchWarnings(coordinate: Coordinate): List<WeatherWarning> =
        api.weatherAlert(coordinate.latLonPath).alerts
            .mapNotNull { it.toDomain() }
            .filter { !it.isCancel }

    override suspend fun fetchMinutely(coordinate: Coordinate): MinutelyPrecip? =
        runCatching { api.minutely5m(coordinate.weatherQuery).toDomain() }.getOrNull()
}

@Singleton
class AirRepositoryImpl @Inject constructor(
    private val api: AuraApi,
    private val settings: SettingsDataStore,
) : AirRepository {

    override suspend fun fetch(coordinate: Coordinate): AirQuality {
        val path = coordinate.latLonPath
        val current = api.airCurrent(path)
        val hourly = runCatching { api.airHourly(path) }.getOrNull() ?: si.jacen.aura.data.network.dto.AirHourlyForecastDto()

        runCatching { settings.saveAirSnapshot(AirSnapshotDto(current, hourly)) }

        return AirSnapshotDto(current, hourly).toAirQuality()
    }
}

@Singleton
class GeoRepositoryImpl @Inject constructor(
    private val api: AuraApi,
) : GeoRepository {

    /** 查无结果返回空列表。 */
    override suspend fun search(query: String): List<GeoCity> = try {
        api.cityLookup(query).location.mapNotNull { it.toDomain() }
    } catch (e: HttpException) {
        // 和风查无地点时返回 HTTP 400 而非空列表
        if (e.isNoSuchLocation()) emptyList() else throw e
    }

    private fun HttpException.isNoSuchLocation(): Boolean =
        code() == 400 && response()?.errorBody()?.string()?.contains("no-such-location") == true

    override suspend fun reverseGeocode(coordinate: Coordinate): GeoCity? =
        search(coordinate.weatherQuery).firstOrNull()
}


@Singleton
class AiRepositoryImpl @Inject constructor(
    private val api: AuraApi,
) : AiRepository {
    override suspend fun ask(coordinate: si.jacen.aura.domain.model.Coordinate, question: String): String =
        api.ask(coordinate.weatherQuery, question.take(100)).answer
}

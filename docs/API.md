# Open-Meteo API

The app uses the free [Open-Meteo forecast API](https://open-meteo.com/en/docs). It needs no API key.

- Address: `https://api.open-meteo.com/v1/forecast`
- Method: `GET`
- Answer: JSON
- Free use: non-commercial projects, less than 10,000 requests per day ([terms](https://open-meteo.com/en/terms))
- License of the data: CC BY 4.0, so the app shows the source on the details and settings screens

## Example request (Almaty)

```
https://api.open-meteo.com/v1/forecast?latitude=43.2389&longitude=76.8897&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max&timezone=auto&forecast_days=7
```

You can open this address in a browser and see the same JSON that the app gets.

## Parameters

| Parameter | Value | Why |
| --- | --- | --- |
| `latitude`, `longitude` | position of the city | The API works with coordinates, not with names |
| `current` | `temperature_2m, relative_humidity_2m, apparent_temperature, precipitation, weather_code, wind_speed_10m` | Weather at this moment |
| `daily` | `weather_code, temperature_2m_max, temperature_2m_min, precipitation_probability_max, wind_speed_10m_max` | One value per day |
| `timezone` | `auto` | Days start at midnight in the city, not in London |
| `forecast_days` | `7` | Length of the forecast |

## Units

Temperature is in °C, wind is in km/h, precipitation is in mm, probability and humidity are in %.
The database always keeps °C. Fahrenheit is calculated only when the text is shown.

## From JSON to the app

| JSON field | DTO field | Domain field |
| --- | --- | --- |
| `current.temperature_2m` | `CurrentWeatherDto.temperature` | `CurrentWeather.temperatureC` |
| `current.apparent_temperature` | `apparentTemperature` | `apparentTemperatureC` |
| `current.relative_humidity_2m` | `relativeHumidity` | `humidityPercent` |
| `current.precipitation` | `precipitation` | `precipitationMm` |
| `current.wind_speed_10m` | `windSpeed` | `windSpeedKmh` |
| `current.weather_code` | `weatherCode` | `condition` |
| `daily.time[i]` | `DailyForecastDto.dates[i]` | `DailyForecast.date` |
| `daily.temperature_2m_min[i]` | `minTemperatures[i]` | `minTemperatureC` |
| `daily.temperature_2m_max[i]` | `maxTemperatures[i]` | `maxTemperatureC` |
| `daily.precipitation_probability_max[i]` | `precipitationProbabilities[i]` | `precipitationProbabilityPercent` (can be null) |
| `daily.wind_speed_10m_max[i]` | `maxWindSpeeds[i]` | `windSpeedKmh` |
| `daily.weather_code[i]` | `weatherCodes[i]` | `condition` |

## Weather codes

| Code | Meaning in the app | Icon |
| --- | --- | --- |
| 0 | Clear sky | sun |
| 1 | Mainly clear | sun, small cloud |
| 2 | Partly cloudy | sun behind a cloud |
| 3 | Overcast | clouds |
| 45, 48 | Fog | fog |
| 51, 53, 55 | Drizzle | light drops |
| 56, 57 | Freezing drizzle | rain and snow |
| 61, 63, 65 | Rain | rain |
| 66, 67 | Freezing rain | rain and snow |
| 71, 73, 75, 77 | Snow | snow |
| 80, 81, 82 | Rain showers | rain |
| 85, 86 | Snow showers | snow |
| 95, 97 | Thunderstorm | lightning |
| 96, 99 | Thunderstorm with hail | lightning |
| other | Unknown weather | question mark |

## Errors

`NetworkErrors.kt` turns every exception into one `WeatherError`.

| What happened | Exception | `WeatherError` |
| --- | --- | --- |
| No Wi-Fi or mobile data | `IOException` (for example `UnknownHostException`) | `NO_INTERNET` |
| No connection in 10 s or no data for 15 s | `SocketTimeoutException` | `TIMEOUT` |
| HTTP code 4xx or 5xx | `HttpException` | `SERVER` |
| Empty answer or broken JSON | `EOFException`, `JsonParseException`, `MalformedJsonException` | `INVALID_DATA` |
| Correct JSON without important values | `InvalidWeatherDataException` | `INVALID_DATA` |
| Anything else | – | `UNKNOWN` |

If only one day is incomplete, this day is skipped and the other days are shown.

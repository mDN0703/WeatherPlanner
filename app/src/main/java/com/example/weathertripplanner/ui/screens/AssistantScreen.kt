package com.example.weathertripplanner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.logic.AnswerDay
import com.example.weathertripplanner.domain.logic.LocalAnswer
import com.example.weathertripplanner.domain.logic.TripAdvisor
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.ui.components.BarIconButton
import com.example.weathertripplanner.ui.components.ClothesList
import com.example.weathertripplanner.ui.components.DayRatingChip
import com.example.weathertripplanner.ui.components.InlineTopBar
import com.example.weathertripplanner.ui.components.OutfitAdvice
import com.example.weathertripplanner.ui.components.SpaceScaffold
import com.example.weathertripplanner.ui.format.formatDateRange
import com.example.weathertripplanner.ui.format.formatDay
import com.example.weathertripplanner.ui.format.formatFullDay
import com.example.weathertripplanner.ui.format.formatTemperature
import com.example.weathertripplanner.ui.format.labelRes
import com.example.weathertripplanner.ui.format.windSpeedMetersPerSecond
import com.example.weathertripplanner.viewmodel.AssistantUiState
import com.example.weathertripplanner.viewmodel.ChatMessage
import java.time.LocalDate

/** Офлайн көмекшімен чат: киім, сапар және ауа райы туралы сұрақтар. */
@Composable
fun AssistantScreen(
    uiState: AssistantUiState,
    temperatureUnit: TemperatureUnit,
    onCitySelect: (cityId: String) -> Unit,
    onSend: (text: String) -> Unit,
    onClearChat: () -> Unit,
) {
    // Жазылып жатқан сұрақ осында сақталады: телефонды бұрғанда ол жоғалмайды.
    var question by rememberSaveable { mutableStateOf("") }
    val chips: @Composable () -> Unit = {
        CityChips(uiState.cities, uiState.selectedCityId, onCitySelect)
    }
    val suggestions: @Composable () -> Unit = {
        Suggestions(enabled = !uiState.isThinking, onClick = onSend)
    }
    val questionField: @Composable () -> Unit = {
        QuestionField(
            text = question,
            onTextChange = { question = it },
            isThinking = uiState.isThinking,
            onSend = onSend,
            modifier = Modifier.widthIn(max = MAX_CONTENT_WIDTH),
        )
    }
    SpaceScaffold(
        topBar = {
            InlineTopBar(
                title = stringResource(R.string.assistant_title),
                navigationAction = { ModeBadge() },
                actions = {
                    if (uiState.messages.isNotEmpty()) {
                        BarIconButton(
                            iconRes = R.drawable.ic_clear,
                            description = stringResource(R.string.assistant_clear),
                            onClick = onClearChat,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            // Өлшем пернетақтасыз алынады, сондықтан ол ашылғанда орналасу ауыспайды.
            if (maxWidth > maxHeight && maxHeight < SHORT_CHAT_HEIGHT) {
                // Бұрылған телефон: чат сол жақта, сұрақ қою оң жақта.
                Row(modifier = Modifier.fillMaxSize().imePadding()) {
                    Messages(
                        uiState = uiState,
                        temperatureUnit = temperatureUnit,
                        showGreetingIcon = false,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            chips()
                            suggestions()
                        }
                        questionField()
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    chips()
                    Messages(
                        uiState = uiState,
                        temperatureUnit = temperatureUnit,
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = MAX_CONTENT_WIDTH),
                    )
                    suggestions()
                    questionField()
                }
            }
        }
    }
}

/** Осыдан аласа экранда чат пен сұрақ өрісі қатар тұрады. */
private val SHORT_CHAT_HEIGHT = 400.dp

/** Көмекші интернетсіз жұмыс істейтінін еске салады. */
@Composable
private fun ModeBadge() {
    Text(
        text = stringResource(R.string.assistant_source_local),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp),
    )
}

@Composable
private fun CityChips(cities: List<City>, selectedId: String?, onSelect: (String) -> Unit) {
    if (cities.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        cities.forEach { city ->
            val isSelected = city.id == selectedId
            val scheme = MaterialTheme.colorScheme
            Text(
                text = city.name,
                style = MaterialTheme.typography.titleSmall,
                color = if (isSelected) scheme.onPrimary else scheme.onSurface,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isSelected) scheme.primary else scheme.surfaceContainer)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(city.id) },
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

// ---------- Хабарламалар ----------

@Composable
private fun Messages(
    uiState: AssistantUiState,
    temperatureUnit: TemperatureUnit,
    modifier: Modifier = Modifier,
    showGreetingIcon: Boolean = true,
) {
    if (uiState.messages.isEmpty()) {
        Greeting(showGreetingIcon, modifier)
        return
    }
    val listState = rememberLazyListState()
    val itemCount = uiState.messages.size + if (uiState.isThinking) 1 else 0
    // Жаңа хабарлама шыққанда, тізім соның басына айналады.
    LaunchedEffect(itemCount) { listState.animateScrollToItem(itemCount - 1) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(uiState.messages, key = { it.id }) { message ->
            when (message) {
                is ChatMessage.User -> UserBubble(message.text)
                is ChatMessage.Answer -> AnswerBubble(message, temperatureUnit)
            }
        }
        if (uiState.isThinking) {
            item(key = "thinking") { ThinkingBubble() }
        }
    }
}

@Composable
private fun Greeting(showIcon: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        if (showIcon) {
            Icon(
                painter = painterResource(R.drawable.ic_tab_assistant),
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        CenteredText(
            text = stringResource(R.string.assistant_greeting_title),
            isTitle = true,
        )
        CenteredText(stringResource(R.string.assistant_greeting))
    }
}

@Composable
private fun CenteredText(text: String, isTitle: Boolean = false) {
    Text(
        text = text,
        style = if (isTitle) {
            MaterialTheme.typography.headlineSmall
        } else {
            MaterialTheme.typography.bodyMedium
        },
        color = if (isTitle) {
            MaterialTheme.colorScheme.onBackground
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 340.dp),
    )
}

/** Пайдаланушының сұрағы оң жақта тұрады. */
@Composable
private fun UserBubble(text: String) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Surface(
            modifier = Modifier.padding(start = 48.dp),
            shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}

/** Көмекшінің жауабы сол жақта тұрады. [source] – жауапты кім бергені. */
@Composable
private fun AssistantBubble(source: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 24.dp),
        shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = source,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun ThinkingBubble() {
    AssistantBubble(source = stringResource(R.string.assistant_thinking)) {
        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
    }
}

@Composable
private fun AnswerBubble(message: ChatMessage.Answer, unit: TemperatureUnit) {
    AssistantBubble(source = stringResource(R.string.assistant_source_local)) {
        LocalAnswerContent(message.answer, unit)
    }
}

/** Офлайн көмекшінің жауабын қазақша мәтінге айналдырады. */
@Composable
private fun LocalAnswerContent(answer: LocalAnswer, unit: TemperatureUnit) {
    when (answer) {
        is LocalAnswer.Clothes -> {
            BubbleText(
                stringResource(
                    R.string.answer_clothes,
                    answer.city.name,
                    dayText(answer.day),
                    formatTemperature(answer.outfit.weather.coldestFeelsLikeC, unit),
                ),
            )
            OutfitAdvice(answer.outfit)
        }

        is LocalAnswer.Rain -> BubbleText(rainText(answer))

        is LocalAnswer.DayWeather -> BubbleText(
            stringResource(
                R.string.answer_weather,
                answer.city.name,
                dayText(answer.day),
                stringResource(answer.forecast.condition.labelRes),
                formatTemperature(answer.forecast.maxTemperatureC, unit),
                formatTemperature(answer.forecast.minTemperatureC, unit),
                windSpeedMetersPerSecond(answer.forecast.windSpeedKmh),
            ),
        )

        is LocalAnswer.BestDay -> {
            BubbleText(
                stringResource(
                    R.string.answer_best_day,
                    answer.city.name,
                    dayText(answer.day),
                    stringResource(answer.forecast.condition.labelRes),
                    formatTemperature(answer.forecast.maxTemperatureC, unit),
                ),
            )
            DayRatingChip(TripAdvisor.rate(answer.forecast))
        }

        is LocalAnswer.Packing -> {
            BubbleText(
                stringResource(
                    R.string.answer_packing,
                    answer.trip.destination.city.name,
                    formatDateRange(answer.trip.startDate, answer.trip.endDate),
                ),
            )
            ClothesList(answer.items)
        }

        is LocalAnswer.TripWithoutForecast -> BubbleText(tripWithoutForecastText(answer))
        is LocalAnswer.CityNotSaved -> BubbleText(
            stringResource(R.string.answer_city_not_saved, answer.city.name),
        )

        is LocalAnswer.NoForecast -> BubbleText(
            stringResource(R.string.answer_no_forecast, answer.city.name),
        )

        LocalAnswer.NoTrips -> BubbleText(stringResource(R.string.answer_no_trips))
        LocalAnswer.NoCities -> BubbleText(stringResource(R.string.answer_no_cities))
        LocalAnswer.Help -> BubbleText(stringResource(R.string.answer_help))
    }
}

@Composable
private fun BubbleText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun rainText(answer: LocalAnswer.Rain): String {
    val percent = answer.forecast.precipitationProbabilityPercent ?: 0
    val condition = answer.forecast.condition
    return stringResource(
        when {
            condition.isSnowy -> R.string.answer_rain_snow
            condition.isRainy || percent >= 50 -> R.string.answer_rain_yes
            percent >= 25 -> R.string.answer_rain_maybe
            else -> R.string.answer_rain_no
        },
        answer.city.name,
        dayText(answer.day),
        percent,
    )
}

@Composable
private fun tripWithoutForecastText(answer: LocalAnswer.TripWithoutForecast): String {
    val trip = answer.trip
    val city = trip.destination.city.name
    val availableFrom = trip.forecastAvailableFrom()
    return if (availableFrom > LocalDate.now()) {
        stringResource(R.string.answer_trip_wait, city, formatDay(availableFrom))
    } else {
        stringResource(R.string.answer_no_forecast, city)
    }
}

/** «бүгін», «ертең» немесе «Сенбі, 19 желтоқсан». */
@Composable
private fun dayText(day: AnswerDay): String = when (day.daysFromToday) {
    0 -> stringResource(R.string.answer_today)
    1 -> stringResource(R.string.answer_tomorrow)
    else -> formatFullDay(day.date)
}

// ---------- Сұрақ қою ----------

/** Дайын сұрақтар. Офлайн режимде де олардың бәріне жауап бар. */
@Composable
private fun Suggestions(enabled: Boolean, onClick: (String) -> Unit) {
    val questions = listOf(
        R.string.question_today,
        R.string.question_umbrella,
        R.string.question_trip,
        R.string.question_best_day,
        R.string.question_tomorrow,
    ).map { stringResource(it) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        questions.forEach { question ->
            Text(
                text = question,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(enabled = enabled) { onClick(question) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            )
        }
    }
}

@Composable
private fun QuestionField(
    text: String,
    onTextChange: (String) -> Unit,
    isThinking: Boolean,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val canSend = text.isNotBlank() && !isThinking
    val send = {
        if (canSend) {
            onSend(text)
            onTextChange("")
        }
    }
    val colors = MaterialTheme.colorScheme

    BasicTextField(
        value = text,
        onValueChange = onTextChange,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 10.dp),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
        keyboardActions = KeyboardActions(onSend = { send() }),
        maxLines = 4,
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surfaceContainerHighest)
                    .heightIn(min = 48.dp)
                    .padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
                    if (text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.assistant_input_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    innerTextField()
                }
                IconButton(onClick = send, enabled = canSend) {
                    Icon(
                        painter = painterResource(R.drawable.ic_send),
                        contentDescription = stringResource(R.string.assistant_send),
                        modifier = Modifier.size(24.dp),
                        tint = if (canSend) colors.primary else colors.outline,
                    )
                }
            }
        },
    )
}

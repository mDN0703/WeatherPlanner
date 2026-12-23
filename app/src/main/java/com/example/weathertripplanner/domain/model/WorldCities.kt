package com.example.weathertripplanner.domain.model

/**
 * Ауа райы картасындағы қала.
 * [rank] – маңыздылығы: 1 – картада әрқашан, 2 және 3 – карта жақындағанда ғана көрінеді.
 */
data class MapCity(
    val city: City,
    val rank: Int,
    /** Орысша немесе бұрынғы атауы, егер қазақшасынан өзгеше болса. */
    val otherName: String? = null,
)

/**
 * Ауа райы картасында тұратын қалалар: әр құрлықтан, Қазақстанның облыс орталықтары толық.
 *
 * Тізім қолданбаның ішінде, сондықтан қаланың атауы мен орны интернетсіз де белгілі.
 * Қалған кез келген қаланы картадағы іздеу арқылы табуға болады.
 */
object WorldCities {

    val all: List<MapCity> = predefined() + buildList {
        country("Қазақстан") {
            city("taraz", "Тараз", 42.9, 71.37, rank = 3)
            city("pavlodar", "Павлодар", 52.29, 76.95, rank = 3)
            city("oskemen", "Өскемен", 49.98, 82.61, rank = 2, otherName = "Усть-Каменогорск")
            city("semey", "Семей", 50.41, 80.23, rank = 3, otherName = "Семипалатинск")
            city("kyzylorda", "Қызылорда", 44.85, 65.51, rank = 3)
            city("kostanay", "Қостанай", 53.21, 63.62, rank = 3)
            city("petropavl", "Петропавл", 54.88, 69.16, rank = 3, otherName = "Петропавловск")
            city("atyrau", "Атырау", 47.12, 51.88, rank = 2)
            city("aktau", "Ақтау", 43.65, 51.16, rank = 2)
            city("kokshetau", "Көкшетау", 53.28, 69.4, rank = 3)
            city("zhezkazgan", "Жезқазған", 47.78, 67.71, rank = 3)
            city("turkistan", "Түркістан", 43.3, 68.25, rank = 3)
            city("taldykorgan", "Талдықорған", 45.02, 78.37, rank = 3)
            city("konaev", "Қонаев", 43.87, 77.06, rank = 3, otherName = "Капчагай")
            city("balkhash", "Балқаш", 46.84, 74.98, rank = 3)
        }
        country("Франция") {
            city("paris", "Париж", 48.85, 2.35, rank = 1)
        }
        country("Испания") {
            city("madrid", "Мадрид", 40.42, -3.7, rank = 1)
            city("barcelona", "Барселона", 41.39, 2.16, rank = 3)
        }
        country("Португалия") {
            city("lisbon", "Лиссабон", 38.72, -9.14, rank = 2)
        }
        country("Италия") {
            city("rome", "Рим", 41.89, 12.51, rank = 1)
            city("milan", "Милан", 45.46, 9.19, rank = 3)
        }
        country("Германия") {
            city("berlin", "Берлин", 52.52, 13.41, rank = 1)
            city("munich", "Мюнхен", 48.14, 11.58, rank = 3)
        }
        country("Нидерланд") {
            city("amsterdam", "Амстердам", 52.37, 4.89, rank = 3)
        }
        country("Бельгия") {
            city("brussels", "Брюссель", 50.85, 4.35, rank = 3)
        }
        country("Аустрия") {
            city("vienna", "Вена", 48.21, 16.37, rank = 2)
        }
        country("Швейцария") {
            city("zurich", "Цюрих", 47.37, 8.55, rank = 3)
        }
        country("Чехия") {
            city("prague", "Прага", 50.09, 14.42, rank = 3)
        }
        country("Польша") {
            city("warsaw", "Варшава", 52.23, 21.01, rank = 2)
        }
        country("Венгрия") {
            city("budapest", "Будапешт", 47.5, 19.04, rank = 3)
        }
        country("Грекия") {
            city("athens", "Афина", 37.98, 23.73, rank = 2)
        }
        country("Румыния") {
            city("bucharest", "Бухарест", 44.43, 26.11, rank = 3)
        }
        country("Болгария") {
            city("sofia", "София", 42.7, 23.32, rank = 3)
        }
        country("Сербия") {
            city("belgrade", "Белград", 44.8, 20.47, rank = 3)
        }
        country("Украина") {
            city("kyiv", "Киев", 50.45, 30.52, rank = 2)
        }
        country("Беларусь") {
            city("minsk", "Минск", 53.9, 27.57, rank = 3)
        }
        country("Литва") {
            city("vilnius", "Вильнюс", 54.69, 25.28, rank = 3)
        }
        country("Латвия") {
            city("riga", "Рига", 56.95, 24.11, rank = 3)
        }
        country("Эстония") {
            city("tallinn", "Таллин", 59.44, 24.75, rank = 3)
        }
        country("Финляндия") {
            city("helsinki", "Хельсинки", 60.17, 24.94, rank = 3)
        }
        country("Швеция") {
            city("stockholm", "Стокгольм", 59.33, 18.06, rank = 2)
        }
        country("Норвегия") {
            city("oslo", "Осло", 59.91, 10.75, rank = 3)
        }
        country("Дания") {
            city("copenhagen", "Копенгаген", 55.68, 12.57, rank = 3)
        }
        country("Исландия") {
            city("reykjavik", "Рейкьявик", 64.14, -21.9, rank = 1)
        }
        country("Ирландия") {
            city("dublin", "Дублин", 53.33, -6.25, rank = 3)
        }
        country("Түркия") {
            city("istanbul", "Ыстанбұл", 41.01, 28.95, rank = 1, otherName = "Стамбул")
            city("ankara", "Анкара", 39.92, 32.85, rank = 3)
            city("antalya", "Анталья", 36.91, 30.7, rank = 3)
        }
        country("Ресей") {
            city("moscow", "Мәскеу", 55.75, 37.62, rank = 1, otherName = "Москва")
            city("saint-petersburg", "Санкт-Петербург", 59.94, 30.31, rank = 2)
            city("murmansk", "Мурманск", 68.98, 33.09, rank = 3)
            city("kazan", "Қазан", 55.79, 49.12, rank = 3)
            city("sochi", "Сочи", 43.6, 39.73, rank = 3)
            city("yekaterinburg", "Екатеринбург", 56.85, 60.61, rank = 3)
            city("omsk", "Омбы", 54.99, 73.37, rank = 3, otherName = "Омск")
            city("novosibirsk", "Новосібір", 55.04, 82.93, rank = 2, otherName = "Новосибирск")
            city("norilsk", "Норильск", 69.35, 88.2, rank = 2)
            city("irkutsk", "Иркутск", 52.3, 104.3, rank = 3)
            city("yakutsk", "Якутск", 62.03, 129.73, rank = 1)
            city("vladivostok", "Владивосток", 43.11, 131.87, rank = 2)
        }
        country("Өзбекстан") {
            city("tashkent", "Ташкент", 41.26, 69.22, rank = 1)
            city("samarkand", "Самарқан", 39.65, 66.96, rank = 3, otherName = "Самарканд")
        }
        country("Қырғызстан") {
            city("bishkek", "Бішкек", 42.87, 74.59, rank = 2)
        }
        country("Тәжікстан") {
            city("dushanbe", "Душанбе", 38.54, 68.78, rank = 3)
        }
        country("Түрікменстан") {
            city("ashgabat", "Ашғабат", 37.95, 58.38, rank = 3, otherName = "Ашхабад")
        }
        country("Әзірбайжан") {
            city("baku", "Баку", 40.38, 49.89, rank = 2)
        }
        country("Грузия") {
            city("tbilisi", "Тбилиси", 41.69, 44.83, rank = 3)
        }
        country("Армения") {
            city("yerevan", "Ереван", 40.18, 44.51, rank = 3)
        }
        country("Ауғанстан") {
            city("kabul", "Кабул", 34.53, 69.17, rank = 2)
        }
        country("Қытай") {
            city("beijing", "Бейжің", 39.91, 116.4, rank = 1, otherName = "Пекин")
            city("shanghai", "Шанхай", 31.22, 121.46, rank = 2)
            city("urumqi", "Үрімші", 43.8, 87.6, rank = 2, otherName = "Урумчи")
            city("guangzhou", "Гуанчжоу", 23.12, 113.25, rank = 3)
            city("chengdu", "Чэнду", 30.67, 104.07, rank = 3)
            city("harbin", "Харбин", 45.75, 126.65, rank = 3)
            city("lhasa", "Лхаса", 29.65, 91.1, rank = 2)
        }
        country("Моңғолия") {
            city("ulaanbaatar", "Ұланбатыр", 47.91, 106.88, rank = 1, otherName = "Улан-Батор")
        }
        country("Оңтүстік Корея") {
            city("seoul", "Сеул", 37.57, 126.98, rank = 1)
            city("busan", "Пусан", 35.1, 129.04, rank = 3)
        }
        country("Жапония") {
            city("osaka", "Осака", 34.69, 135.5, rank = 3)
            city("sapporo", "Саппоро", 43.07, 141.35, rank = 2)
        }
        country("Таиланд") {
            city("bangkok", "Бангкок", 13.75, 100.5, rank = 1)
            city("phuket", "Пхукет", 7.89, 98.4, rank = 3)
        }
        country("Вьетнам") {
            city("hanoi", "Ханой", 21.02, 105.84, rank = 2)
            city("ho-chi-minh", "Хошимин", 10.82, 106.63, rank = 3)
        }
        country("Камбоджа") {
            city("phnom-penh", "Пномпень", 11.56, 104.92, rank = 3)
        }
        country("Мьянма") {
            city("yangon", "Янгон", 16.81, 96.16, rank = 3)
        }
        country("Сингапур") {
            city("singapore", "Сингапур", 1.29, 103.85, rank = 1)
        }
        country("Малайзия") {
            city("kuala-lumpur", "Куала-Лумпур", 3.14, 101.69, rank = 3)
        }
        country("Индонезия") {
            city("jakarta", "Джакарта", -6.21, 106.85, rank = 1)
            city("denpasar", "Бали", -8.65, 115.22, rank = 2, otherName = "Денпасар")
        }
        country("Филиппин аралдары") {
            city("manila", "Манила", 14.6, 120.98, rank = 1)
        }
        country("Үндістан") {
            city("delhi", "Дели", 28.65, 77.23, rank = 1, otherName = "Нью-Дели")
            city("mumbai", "Мумбаи", 19.07, 72.88, rank = 1)
            city("kolkata", "Калькутта", 22.56, 88.36, rank = 3)
            city("bengaluru", "Бангалор", 12.97, 77.59, rank = 3)
        }
        country("Пәкістан") {
            city("karachi", "Карачи", 24.86, 67.01, rank = 2)
            city("islamabad", "Исламабад", 33.72, 73.04, rank = 3)
        }
        country("Бангладеш") {
            city("dhaka", "Дакка", 23.71, 90.41, rank = 2)
        }
        country("Непал") {
            city("kathmandu", "Катманду", 27.7, 85.32, rank = 3)
        }
        country("Шри-Ланка") {
            city("colombo", "Коломбо", 6.93, 79.85, rank = 2)
        }
        country("Мальдив аралдары") {
            city("male", "Мале", 4.17, 73.51, rank = 2, otherName = "Мальдивы")
        }
        country("Иран") {
            city("tehran", "Тегеран", 35.69, 51.42, rank = 1)
        }
        country("Ирак") {
            city("baghdad", "Бағдат", 33.34, 44.4, rank = 2, otherName = "Багдад")
        }
        country("Сауд Арабиясы") {
            city("riyadh", "Эр-Рияд", 24.69, 46.72, rank = 1)
            city("mecca", "Мекке", 21.43, 39.83, rank = 2, otherName = "Мекка")
            city("medina", "Мәдине", 24.47, 39.61, rank = 3, otherName = "Медина")
        }
        country("Біріккен Араб Әмірліктері") {
            city("dubai", "Дубай", 25.08, 55.31, rank = 1)
        }
        country("Катар") {
            city("doha", "Доха", 25.29, 51.53, rank = 3)
        }
        country("Кувейт") {
            city("kuwait", "Эль-Кувейт", 29.37, 47.98, rank = 3)
        }
        country("Иордания") {
            city("amman", "Амман", 31.96, 35.95, rank = 3)
        }
        country("Израиль") {
            city("tel-aviv", "Тель-Авив", 32.08, 34.78, rank = 3)
        }
        country("Мысыр") {
            city("cairo", "Каир", 30.06, 31.25, rank = 1)
        }
        country("Ливия") {
            city("tripoli", "Триполи", 32.89, 13.19, rank = 3)
        }
        country("Тунис") {
            city("tunis", "Тунис", 36.82, 10.17, rank = 3)
        }
        country("Алжир") {
            city("algiers", "Алжир", 36.74, 3.09, rank = 2)
        }
        country("Марокко") {
            city("casablanca", "Касабланка", 33.59, -7.62, rank = 2)
        }
        country("Сенегал") {
            city("dakar", "Дакар", 14.69, -17.44, rank = 2)
        }
        country("Мали") {
            city("bamako", "Бамако", 12.61, -7.98, rank = 3)
        }
        country("Нигерия") {
            city("lagos", "Лагос", 6.45, 3.39, rank = 1)
        }
        country("Чад") {
            city("ndjamena", "Нджамена", 12.11, 15.04, rank = 2)
        }
        country("Конго ДР") {
            city("kinshasa", "Киншаса", -4.33, 15.31, rank = 1)
        }
        country("Ангола") {
            city("luanda", "Луанда", -8.84, 13.23, rank = 2)
        }
        country("Судан") {
            city("khartoum", "Хартум", 15.55, 32.53, rank = 2)
        }
        country("Эфиопия") {
            city("addis-ababa", "Аддис-Абеба", 9.02, 38.75, rank = 2)
        }
        country("Кения") {
            city("nairobi", "Найроби", -1.28, 36.82, rank = 1)
        }
        country("Танзания") {
            city("dar-es-salaam", "Дар-эс-Салам", -6.82, 39.27, rank = 3)
        }
        country("Замбия") {
            city("lusaka", "Лусака", -15.41, 28.29, rank = 2)
        }
        country("Оңтүстік Африка") {
            city("johannesburg", "Йоханнесбург", -26.2, 28.04, rank = 1)
            city("cape-town", "Кейптаун", -33.93, 18.42, rank = 1)
        }
        country("Намибия") {
            city("windhoek", "Виндхук", -22.56, 17.08, rank = 3)
        }
        country("Мадагаскар") {
            city("antananarivo", "Антананариву", -18.91, 47.54, rank = 2)
        }
        country("АҚШ") {
            city("new-york", "Нью-Йорк", 40.71, -74.01, rank = 1)
            city("washington", "Вашингтон", 38.9, -77.04, rank = 3)
            city("miami", "Майами", 25.77, -80.19, rank = 2)
            city("chicago", "Чикаго", 41.85, -87.65, rank = 1)
            city("houston", "Хьюстон", 29.76, -95.36, rank = 3)
            city("denver", "Денвер", 39.74, -104.98, rank = 2)
            city("las-vegas", "Лас-Вегас", 36.17, -115.14, rank = 3)
            city("los-angeles", "Лос-Анджелес", 34.05, -118.24, rank = 1)
            city("san-francisco", "Сан-Франциско", 37.77, -122.42, rank = 3)
            city("seattle", "Сиэтл", 47.61, -122.33, rank = 2)
            city("anchorage", "Анкоридж", 61.22, -149.9, rank = 1)
            city("honolulu", "Гонолулу", 21.31, -157.86, rank = 1)
        }
        country("Канада") {
            city("toronto", "Торонто", 43.7, -79.42, rank = 2)
            city("montreal", "Монреаль", 45.51, -73.59, rank = 3)
            city("winnipeg", "Виннипег", 49.88, -97.15, rank = 2)
            city("vancouver", "Ванкувер", 49.25, -123.12, rank = 3)
            city("yellowknife", "Йеллоунайф", 62.46, -114.35, rank = 2)
        }
        country("Гренландия") {
            city("nuuk", "Нуук", 64.18, -51.72, rank = 1)
        }
        country("Мексика") {
            city("mexico-city", "Мехико", 19.43, -99.13, rank = 1)
            city("cancun", "Канкун", 21.17, -86.85, rank = 3)
        }
        country("Куба") {
            city("havana", "Гавана", 23.13, -82.38, rank = 2)
        }
        country("Гватемала") {
            city("guatemala", "Гватемала", 14.64, -90.51, rank = 3)
        }
        country("Панама") {
            city("panama", "Панама", 8.99, -79.52, rank = 3)
        }
        country("Колумбия") {
            city("bogota", "Богота", 4.61, -74.08, rank = 1)
        }
        country("Венесуэла") {
            city("caracas", "Каракас", 10.49, -66.88, rank = 3)
        }
        country("Эквадор") {
            city("quito", "Кито", -0.23, -78.52, rank = 3)
        }
        country("Перу") {
            city("lima", "Лима", -12.04, -77.03, rank = 1)
        }
        country("Боливия") {
            city("la-paz", "Ла-Пас", -16.5, -68.15, rank = 2)
        }
        country("Бразилия") {
            city("manaus", "Манаус", -3.1, -60.03, rank = 1)
            city("brasilia", "Бразилиа", -15.78, -47.93, rank = 2)
            city("rio", "Рио-де-Жанейро", -22.91, -43.18, rank = 1)
            city("sao-paulo", "Сан-Паулу", -23.55, -46.64, rank = 3)
        }
        country("Парагвай") {
            city("asuncion", "Асунсьон", -25.29, -57.65, rank = 3)
        }
        country("Чили") {
            city("santiago", "Сантьяго", -33.46, -70.65, rank = 1)
        }
        country("Аргентина") {
            city("buenos-aires", "Буэнос-Айрес", -34.61, -58.38, rank = 1)
            city("ushuaia", "Ушуая", -54.81, -68.31, rank = 1)
        }
        country("Уругвай") {
            city("montevideo", "Монтевидео", -34.9, -56.19, rank = 3)
        }
        country("Аустралия") {
            city("perth", "Перт", -31.95, 115.86, rank = 1)
            city("darwin", "Дарвин", -12.46, 130.84, rank = 2)
            city("sydney", "Сидней", -33.87, 151.21, rank = 1)
            city("melbourne", "Мельбурн", -37.81, 144.96, rank = 3)
            city("brisbane", "Брисбен", -27.47, 153.03, rank = 3)
        }
        country("Жаңа Зеландия") {
            city("auckland", "Окленд", -36.85, 174.76, rank = 1)
            city("wellington", "Веллингтон", -41.29, 174.78, rank = 3)
        }
        country("Папуа – Жаңа Гвинея") {
            city("port-moresby", "Порт-Морсби", -9.44, 147.18, rank = 2)
        }
        country("Фиджи") {
            city("suva", "Сува", -18.14, 178.44, rank = 2)
        }
    }

    /** Атауында, елінде немесе ағылшынша атауында [query] бар қалалар. */
    fun search(query: String): List<City> {
        val text = query.trim().simplified()
        if (text.isEmpty()) return emptyList()
        return all
            .filter { (city, _, otherName) ->
                val englishName = city.id.replace('-', ' ')
                listOfNotNull(city.name, city.country, otherName, englishName)
                    .any { text in it.simplified() }
            }
            .map { it.city }
    }

    /** Басты экрандағы дайын қалалар картада да сол id-мен тұрады. */
    private fun predefined(): List<MapCity> {
        val mostImportant = setOf("astana", "almaty", "london", "tokyo")
        return PredefinedCities.all.map { city ->
            MapCity(city, rank = if (city.id in mostImportant) 1 else 2)
        }
    }

    private fun MutableList<MapCity>.country(name: String, addCities: CountryScope.() -> Unit) {
        CountryScope(name, this).addCities()
    }

    private class CountryScope(
        private val country: String,
        private val cities: MutableList<MapCity>,
    ) {
        fun city(
            id: String,
            name: String,
            latitude: Double,
            longitude: Double,
            rank: Int,
            otherName: String? = null,
        ) {
            cities += MapCity(City(id, name, country, latitude, longitude), rank, otherName)
        }
    }
}

/**
 * Мәтінді салыстыруға ыңғайлы түрге келтіреді: кіші әріптер, ал қазақ әріптерінің орнында
 * ұқсас орыс әріптері. Сонда «Караганда» деп жазса да, «Қарағанды» табылады.
 */
fun String.simplified(): String = lowercase().map { KAZAKH_LETTERS[it] ?: it }.joinToString("")

private val KAZAKH_LETTERS = mapOf(
    'ә' to 'а', 'ғ' to 'г', 'қ' to 'к', 'ң' to 'н', 'ө' to 'о',
    'ұ' to 'у', 'ү' to 'у', 'һ' to 'х', 'і' to 'и',
)

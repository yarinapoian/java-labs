# Лабораторна робота 5: Інтероп між Java 25 та Kotlin

Проєкт аналізує логи серверів. Він складається з двох шарів:

- Java (`ua.kpi.comsys.polyglot.java`): моделі даних і репозиторій логів.
- Kotlin (`ua.kpi.comsys.polyglot.kotlin`): сервіс, який паралельно читає частини логів на корутинах.

Клієнт на Java `ua.kpi.comsys.java.HybridApp` викликає Kotlin-код.

### Java-шар

- `LogChunkRequest` — record з компактним конструктором. `serverId` не може бути `null`,
  а межі частин мають бути правильні (`0 <= startChunk <= endChunk`).
- `LogAnalysisReport` — record з кількістю помилок і попереджень.
- `JavaServerLogRepository.fetchLogChunk` імітує I/O затримку 150–250 мс і повертає частину логу.
  Якщо сервер або номер частини невідомі, повертає `null`.
- Пакет позначено `@NullMarked` (JSpecify) у `package-info.java`, а `fetchLogChunk` повертає
  `@Nullable String`. Тому в Kotlin цей метод має тип `String?`, і без обробки `null`
  проєкт не компілюється.

### Kotlin-шар

- `ServerTelemetryProcessor.analyzeServerLogs` у `coroutineScope` запускає `async` для кожної частини логу
  на `LoomDispatcher` (`Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()`)
  і чекає на всі через `awaitAll()`. Якщо репозиторій повернув `null`, використовується порожній рядок (`?: ""`).
  Потім рахує слова `ERROR` і `WARN`.
- `analyzeLogsAsync` — фасад для Java, який повертає `CompletableFuture`.
  `@JvmOverloads` створює версії методу для параметрів за замовчуванням, а `@Throws(IOException::class)`
  додає `throws IOException` у сигнатуру, тому Java-код обробляє цей виняток.
- Extension-функція `JavaServerLogRepository.clusterBadge()` у файлі `JavaServerLogRepositoryExtensions.kt`.
  З Java вона викликається як статичний метод `JavaServerLogRepositoryExtensionsKt.clusterBadge(repo)`.

## Варіант

- Номер залікової книжки: N = 22
- Варіант: V = N mod 3 = 22 mod 3 = **1**
- Завдання: варіант 1, аналітика розподілених логів та телеметрії вузлів

## Налаштування проєкту

- Система збірки: Gradle (Kotlin DSL, `build.gradle.kts`)
- Плагіни: `java`, `application`, `kotlin("jvm")`
- Версії бібліотек і плагінів задані в каталозі версій: `gradle/libs.versions.toml`
- Залежності: JSpecify, `kotlinx-coroutines-core`, `kotlinx-coroutines-jdk8`
- Бібліотека для тестів: JUnit 5
- Java 25 для Java і Kotlin (`jvmToolchain(25)`)

Gradle wrapper вже є в проєкті, тому окремо встановлювати Gradle не потрібно.

## Запуск

```bash
./gradlew run
```

Результат:

```
=== Java 25 - Kotlin Polyglot Interop Application ===
Extension Result: === CLUSTER: EU-WEST-COMSYS ===
Processed result; LogAnalysisReport[serverId=SRV-01, totalErrors=3, totalWarnings=3, durationMs=250]
```

## Перевірка версії байткоду

```bash
./gradlew build
javap -v build/classes/kotlin/main/ua/kpi/comsys/polyglot/kotlin/*.class | grep "major version"
```

Для всіх класів результат `major version: 69`, тобто байткод Java 25.

## Тести

Тести написані на Java і викликають Kotlin-код так само, як `HybridApp`.
Вони перевіряють підрахунок `ERROR` і `WARN`, обробку `null` для невідомих частин,
паралельне читання частин, перевірку вхідних даних і виклик extension-функції.

## Як запустити тести

На macOS або Linux:

```bash
./gradlew test
```

На Windows:

```bash
gradlew.bat test
```

Зібрати проєкт і запустити всі тести:

```bash
./gradlew build
```

Звіт про тести: `build/reports/tests/test/index.html`.

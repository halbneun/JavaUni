# Лабораторна робота №5. Мультивалютний агрегатор

Порядковий номер у списку групи — 12. Варіант `12 mod 3 = 0`. Java 25 описує запити на конвертацію та надає курси, Kotlin паралельно обробляє пакет, а клієнт на Java отримує результат через `CompletableFuture<List<BigDecimal>>`.

## Обчислення

Результат для кожного запиту дорівнює `amount × rate × (1 + feePercent)`. Репозиторій імітує блокуюче читання тривалістю 150–250 мс. Курси в ньому навчальні. Для невідомої пари сервіс використовує резервний курс, за замовчуванням 1. За умовою комісія для STANDARD і VIP однакова — 1%. Порядок результатів відповідає порядку запитів.

Приклад із `HybridApp`:

| Запит | Застосований курс | Сума з комісією |
|---|---:|---:|
| 10 USD → UAH | 40,00 | 404,00 UAH |
| 20 GBP → UAH | 1 (резервний) | 20,20 UAH |

## Межа між Java та Kotlin

- Java records перевіряють параметри в компактних конструкторах. Пакет позначено `@NullMarked`, а метод пошуку курсу повертає `@Nullable BigDecimal`. У строгому режимі JSpecify Kotlin вимагає врахувати можливе значення `null`.
- Для кожного запиту Kotlin запускає `async` на диспетчері віртуальних потоків. `runInterruptible` дозволяє переривати блокуюче читання, `awaitAll()` збирає результати, а `use` закриває диспетчер після завершення пакета.
- У Java можна викликати `service.convertBatchAsync(requests)` або статичний `CurrencyRiskProcessor.convertBatchAsync(repository, requests)`. Обидва підтримують резервний курс і рівень клієнта. Нульовий чи від’ємний резервний курс викликає `IllegalArgumentException` під час виклику фасаду. Помилка асинхронного читання завершує future з винятком.
- Kotlin-розширення викликається з Java як `RepositoryExtensionsKt.formattedHeader(repository)`.

## Збірка та запуск

Потрібні JDK 25 і `JAVA_HOME`, що вказує на його каталог. Виконайте з папки `Lab5` у PowerShell:

```powershell
.\gradlew.bat clean build
.\gradlew.bat test
.\gradlew.bat run
```

Для Linux/macOS використовуйте `sh gradlew`. Під час першого запуску Gradle завантажує залежності. Версії перелічено у `gradle/libs.versions.toml`. Тести викликають Kotlin API з Java й перевіряють резервний курс, комісію, порядок відповідей, валідацію та паралельне виконання на віртуальних потоках.

## Перевірка байткоду

Після збірки у PowerShell:

```powershell
Get-ChildItem build/classes/kotlin/main,build/classes/java/main -Recurse -Filter *.class |
    ForEach-Object { & "$env:JAVA_HOME/bin/javap" -v $_.FullName | Select-String 'major version' }
```

Для класів Java 25 та Kotlin із цільовою версією JVM 25 значення має бути `major version: 69`.

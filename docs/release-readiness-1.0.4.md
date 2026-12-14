# Выпуск v1.0.4 — 14.12.2026

[GitHub Release](https://github.com/volmir/personal_finance/releases/tag/v1.0.4) опубликован в 12:44 UTC. Подписанный тег `v1.0.4` указывает на `76b4682dfce0621c8c4e1b263d2e07ec12122553`. Версия APK — `1.0.4 / 5`, пакет — `io.github.volmir.personalfinance`, minSdk 24, targetSdk 36. APK работает офлайн, без разрешения `INTERNET`. Флаги `debuggable` и `testOnly` выключены.

| Проверка | Результат |
| --- | --- |
| JVM и Robolectric | 470 тестов прошли, один opt-in тест скриншотов пропущен. Самопроверка оркестратора прошла 92 теста |
| Android Lint | 0 ошибок, 15 предупреждений |
| Две unsigned сборки | Совпали побайтово, включая полный SHA исходников в APK. SHA-256 `9959d3b5898cf059beb6673dd2d48d83561d27781269f878afe91220e07f824c` |
| Скачанный APK | Контрольная сумма и сравнение `apksigcopier` прошли. SHA-256 `9bdd4b590d2a92be3bbf8e416049bbe0f70fb3b9a26ff339942dcf448856b829` |
| Сертификат APK | Совпадает с `v1.0.3`. SHA-256 `d67a62a233c26662269925955c653464820bf121e155ca827359c3b99d9b6609` |
| Эмуляторы API 24 и 36 | Опубликованный APK установился поверх `1.0.3 / 4`, `dumpsys` подтвердил `1.0.4 / 5`, холодный запуск завершился `Status: ok` на обоих API. `FATAL EXCEPTION` не обнаружен |
| Метаданные магазинов | Шесть заметок `changelogs/5.txt` до 500 символов и 30 скриншотов, подготовленных и проверенных на этапе EXP-10 |

Локальные APK, лог проверки Git-тега, JUnit XML, Lint, вывода `adb` и `apksigner` сохранены в `build/releases/1.0.4/`. Установка проверена на образах AOSP x86_64. Физическое устройство не использовалось.

## F-Droid

- `fdroid rewritemeta`, `fdroid lint` и `fdroid checkupdates --auto` прошли. Проверка обновлений сохранила рецепт без изменений.
- `fdroid build --verbose io.github.volmir.personalfinance:5` выполнил 48 задач Gradle. Сборка прошла проверку `Binaries` и разрешённого сертификата. Unsigned APK из контейнера побайтово совпал с двумя локальными сборками. Контейнер `registry.gitlab.com/fdroid/fdroidserver@sha256:dee12d536b891127ee984a699ce6542486f652b740f9f8ed56a9fa5b9c8a2bf2`, fdroidserver `cdfdce835a8231996b02392bc79c1879e6bef501`, Gradle 9.3.1, OpenJDK 21.0.13.1.
- Ветка `submit-personal-finance-1.0.1` форка GitLab обновлена коммитом [`319368d51f`](https://gitlab.com/volmir561/fdroiddata/-/commit/319368d51f4a9f970436a29193bed9971c5da2ea). Описание [MR !56526](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/56526) обновлено и проверено через API. MR остаётся закрытым до выполнения условия мейнтейнера. GitLab хранит снимок diff закрытого MR на прежнем коммите.
- В [pipeline 3195985662](https://gitlab.com/volmir561/fdroiddata/-/pipelines/3195985662) на коммите ветки форка прошли все 9 заданий, включая официальную контейнерную сборку и проверку APK.

[Процедура обновления MR](../FDROID_SETUP.md#обновление-существующего-mr-f-droid). Исходники `fdroiddata`, `fdroidserver` и `apksigcopier` находятся в `$HOME/src/`, конфигурация без секретов — в `$HOME/src/personal-finance-fdroid.env`. Изолированная конфигурация сборки, рецепт, описание MR и журналы сохранены в каталоге артефактов выпуска.

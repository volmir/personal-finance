# Выпуск v1.0.6 — 02.01.2027

[GitHub Release](https://github.com/volmir/personal-finance/releases/tag/v1.0.6) опубликован в 10:06 UTC. Подписанный аннотированный тег `v1.0.6` указывает на `579bd3e18c436e701e2ebc91c5d4628bd8a5361e`; подпись SSH проверена. Версия APK — `1.0.6 / 7`, пакет — `io.github.volmir.personalfinance`, minSdk 24, targetSdk 36. APK работает офлайн, разрешение `INTERNET` отсутствует, флаги `debuggable` и `testOnly` выключены.

Изменения относительно `v1.0.5`: переработанный календарь жизни перенесён на вкладку FIRE, добавлен экран «О программе», сокращено описание КФС на экране «Показатели» во всех шести языках. Описание для магазина у вкладки FIRE уже указывает, что пламя открывает календарь жизни. Формулы, пороги, баллы, сценарии и формат сохранённых данных не менялись.

| Проверка | Результат |
| --- | --- |
| JVM и Robolectric | 495 тестов: 494 прошли, 1 ожидаемый пропуск (`StoreScreenshotsTest` в обычном прогоне) |
| Android Lint | `lintRelease`: 0 ошибок, 28 предупреждений |
| Скриншоты | Генератор выполнен: 30 PNG 1080×2400; файлы не изменились относительно `1.0.5` |
| Две unsigned сборки | Побайтово совпали, SHA-256 `a475417e87ddb5cdf4485d8aab838d5818d2b4653f24e743a405278b606c7b73` |
| Подпись и сравнение | `apksigner`: v2 и v3, сертификат SHA-256 `d67a62a233c26662269925955c653464820bf121e155ca827359c3b99d9b6609`; `apksigcopier compare --unsigned` успешно |
| Опубликованный APK | SHA-256 `8e656244efe3712c54b1460c3f0416cc8f5f59cf66fa6780f569963b1cd90c86`; скачанные `SHA256SUMS.txt` и `SIGNING_CERTIFICATE.txt` совпали с локальными, сумма и сертификат подтверждены |
| Состав релиза | `PersonalFinance-v1.0.6.apk`, `SHA256SUMS.txt`, `SIGNING_CERTIFICATE.txt` |
| Эмуляторы API 24 и 36 | Установка поверх `1.0.5` прошла, `dumpsys` подтвердил `1.0.6 / 7`, холодный запуск завершился `Status: ok` на обоих API, `FATAL EXCEPTION` не найден |

Локальные артефакты, подписанный и unsigned APK, логи проверок, JUnit XML, Lint и вывод `adb` сохранены в `build/releases/1.0.6/`.

## F-Droid

- Рецепт `metadata/io.github.volmir.personalfinance.yml` обновлён записью `1.0.6 / 7` на полный SHA релизного коммита.
- В официальном контейнере `registry.gitlab.com/fdroid/fdroidserver@sha256:dee12d536b891127ee984a699ce6542486f652b740f9f8ed56a9fa5b9c8a2bf2` (fdroidserver `cdfdce835a8231996b02392bc79c1879e6bef501`) успешно прошли `fdroid rewritemeta`, `fdroid lint` и `fdroid build --verbose io.github.volmir.personalfinance:7`: 48 задач Gradle, проверка `Binaries` и разрешённого сертификата. Unsigned APK сборки F-Droid совпал с двумя локальными сборками побайтово, SHA-256 `a475417e87ddb5cdf4485d8aab838d5818d2b4653f24e743a405278b606c7b73`.
- Ветка `submit-personal-finance-1.0.1` форка GitLab обновлена коммитом [`d229baee96`](https://gitlab.com/volmir561/fdroiddata/-/commit/d229baee96a83957375dce79aa9d316edf83a50e). Описание [MR !56526](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/56526) обновлено и сверено через API; MR остаётся закрытым, GitLab хранит снимок diff на прежнем коммите.
- В [pipeline 3273519680](https://gitlab.com/volmir561/fdroiddata/-/pipelines/3273519680) на коммите ветки форка прошли все 9 заданий, включая официальную контейнерную сборку (`fdroid build`) и проверку APK. Задание `checkupdates` завершилось успешно и не изменило рецепт.

[Процедура обновления MR](../FDROID_SETUP.md#обновление-существующего-mr-f-droid). Конфигурация сборки, рецепт, логи и артефакты заданий сохранены в `build/releases/1.0.6/`.

# Выпуск v1.0.5 — 01.01.2027

[GitHub Release](https://github.com/volmir/personal-finance/releases/tag/v1.0.5) опубликован в 21:11 UTC. Подписанный аннотированный тег `v1.0.5` указывает на `68fc0cd6e4423dda6feccb67cba26fcc7778ec37`; подпись SSH проверена. Версия APK — `1.0.5 / 6`, пакет — `io.github.volmir.personalfinance`, minSdk 24, targetSdk 36. APK работает офлайн, разрешение `INTERNET` отсутствует, флаги `debuggable` и `testOnly` выключены.

Изменения относительно `v1.0.4`: календарь жизни, уточнения описаний КФС и ориентиров Fidelity во всех шести языках, актуализированные описания магазинов. Формулы, пороги, баллы, сценарии и формат сохранённых данных не менялись.

| Проверка | Результат |
| --- | --- |
| JVM и Robolectric | 486 тестов: 485 прошли, 1 ожидаемый пропуск (`StoreScreenshotsTest` в обычном прогоне) |
| Android Lint | `lintRelease`: 0 ошибок, 27 предупреждений |
| Скриншоты | Генератор выполнен: 30 PNG 1080×2400; файлы не изменились относительно `1.0.4` |
| Две unsigned сборки | Побайтово совпали, SHA-256 `5c1f440239c1e30e4c98a3e2bda303d14f92e08451a478699576657824bbad30` |
| Подпись и сравнение | `apksigner`: v2 и v3, сертификат SHA-256 `d67a62a233c26662269925955c653464820bf121e155ca827359c3b99d9b6609`; `apksigcopier compare --unsigned` успешно |
| Опубликованный APK | SHA-256 `67f52772718d207b5c0a96e7f59ce3d3e2e4c77861e5781ada26c56d166f5f5f`; скачанные `SHA256SUMS.txt` и `SIGNING_CERTIFICATE.txt` совпали с локальными, сумма и сертификат подтверждены |
| Состав релиза | `PersonalFinance-v1.0.5.apk`, `SHA256SUMS.txt`, `SIGNING_CERTIFICATE.txt` |
| Эмуляторы API 24 и 36 | Установка поверх прежней версии прошла, `dumpsys` подтвердил `1.0.5 / 6`, холодный запуск завершился `Status: ok` на обоих API, `FATAL EXCEPTION` не найден |

Локальные артефакты, подписанный и unsigned APK, логи проверок, JUnit XML, Lint и вывод `adb` сохранены в `build/releases/1.0.5/`.

## F-Droid

- Рецепт `metadata/io.github.volmir.personalfinance.yml` обновлён записью `1.0.5 / 6` на полный SHA релизного коммита.
- В официальном контейнере `registry.gitlab.com/fdroid/fdroidserver@sha256:dee12d536b891127ee984a699ce6542486f652b740f9f8ed56a9fa5b9c8a2bf2` (fdroidserver `cdfdce835a8231996b02392bc79c1879e6bef501`) успешно прошли `fdroid rewritemeta`, `fdroid lint` и `fdroid build --verbose io.github.volmir.personalfinance:6`: 48 задач Gradle, проверка `Binaries` и разрешённого сертификата. Unsigned APK сборки F-Droid совпал с двумя локальными сборками побайтово, SHA-256 `5c1f440239c1e30e4c98a3e2bda303d14f92e08451a478699576657824bbad30`.
- Ветка `submit-personal-finance-1.0.1` форка GitLab обновлена коммитом [`a23612179e`](https://gitlab.com/volmir561/fdroiddata/-/commit/a23612179e11285f7713a666f0b7609ebe2d6718). Описание [MR !56526](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/56526) обновлено и сверено через API; MR остаётся закрытым, GitLab хранит снимок diff на прежнем коммите.
- В [pipeline 3272162481](https://gitlab.com/volmir561/fdroiddata/-/pipelines/3272162481) на коммите ветки форка прошли все 9 заданий, включая официальную контейнерную сборку (`fdroid build`) и проверку APK. Задание `checkupdates` завершилось успешно и не изменило рецепт.

[Процедура обновления MR](../FDROID_SETUP.md#обновление-существующего-mr-f-droid). Конфигурация сборки, рецепт, описание MR, журналы, артефакты заданий и итоговый `job-19462982551` с unsigned и эталонным APK сохранены в `build/releases/1.0.5/`.

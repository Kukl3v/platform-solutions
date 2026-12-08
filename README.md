# Распределённая сортировка столбцов матрицы

Приложение на Java 21, Micronaut CLI и Apache Ignite 2.18.0 упорядочивает столбцы по возрастанию их минимальных элементов. Master и Worker запускают серверные узлы встроенного Ignite. Master генерирует матрицу в формате `matrix[столбец][строка]` и через Ignite Compute распределяет непустые блоки между узлами в порядке, предоставленном Ignite. Узлы параллельно сортируют свои блоки, а Master последовательно сливает результаты. Порядок столбцов с одинаковыми минимумами зависит от порядка получения блоков.

## Сборка

Установите JDK 21 и соберите проект через Gradle Wrapper.

```bash
./gradlew build shadowJar
```

На Windows используйте `gradlew.bat build shadowJar`. Скопируйте один и тот же `build/libs/app.jar` в оба контейнера. В каталоге запуска нужна возможность записи в `ignite/work`.

## Запуск в LXC

Разрешите между контейнерами входящие TCP-подключения на порты **47500** (Discovery) и **47100** (Communication). Ignite привязывается к заданным портам. Запускайте по одному процессу на контейнер с 1 ГБ ОЗУ. Для JVM используйте `-Xms128m -Xmx384m -XX:ActiveProcessorCount=2`. В Ignite ограничены основные пулы потоков и два региона off-heap. Для региона по умолчанию задано 32–64 МиБ, для системного — 16–32 МиБ.

На Rocky Linux (`192.168.26.127`) запустите Worker.

```bash
java -Xms128m -Xmx384m -XX:ActiveProcessorCount=2 \
  -Dignite.local-address=192.168.26.127 -jar app.jar worker
```

На Debian (`192.168.26.126`) запустите Master.

```bash
java -Xms128m -Xmx384m -XX:ActiveProcessorCount=2 \
  -Dignite.local-address=192.168.26.126 -jar app.jar master \
  --rows=2000 --cols=2000 --min=0 --max=10000
```

Master выводит фрагменты матрицы размером до 10 × 10 и время в миллисекундах от вызова Ignite Compute до получения слитой матрицы. При подключении и отключении узлов Ignite пишет в журнал изменения топологии и текущее число серверов. Worker остаётся доступен для следующих запусков Master. Для остановки Worker используйте Ctrl+C или SIGTERM.

Для `java -jar` список открываемых пакетов Java 21 записан в атрибут `Add-Opens` манифеста. При запуске через classpath передайте `--add-opens=<модуль>/<пакет>=ALL-UNNAMED` для каждого пакета из списка `igniteOpens` в [build.gradle](build.gradle). Gradle передаёт их при запуске через `run` и `test`. [Параметры Java в Ignite 2.18.0](https://github.com/apache/ignite/blob/2.18.0/bin/include/jvmdefaults.sh)

## Конфигурация

Значения заданы в [application.properties](src/main/resources/application.properties). Для отдельного процесса их можно переопределить параметрами JVM перед `-jar`, как в примерах выше.

| Свойство | По умолчанию | Назначение |
|---|---|---|
| `ignite.discovery-addresses` | `192.168.26.126:47500,192.168.26.127:47500` | Список адресов Discovery через запятую |
| `ignite.local-address` | `0.0.0.0` | Локальный адрес привязки |
| `ignite.discovery-port` | `47500` | Локальный порт Discovery |
| `ignite.communication-port` | `47100` | Локальный порт обмена заданиями и результатами |
| `ignite.expected-server-nodes` | `2` | Минимальное число серверных узлов перед стартом сортировки, включая Master |
| `ignite.topology-timeout-seconds` | `60` | Максимальное ожидание топологии после запуска Master, в секундах |

Для локального запуска двух процессов задайте обоим `-Dignite.local-address=127.0.0.1` и `-Dignite.discovery-addresses=127.0.0.1:47500,127.0.0.1:47501`. Выберите для Worker `-Dignite.discovery-port=47501 -Dignite.communication-port=47101`.

# ShareCheck

[![Delivery](https://github.com/jizqwe/sharecheck-ci/actions/workflows/delivery.yml/badge.svg)](https://github.com/jizqwe/sharecheck-ci/actions/workflows/delivery.yml)

Java 21 API делит счёт между участниками. Суммы задаются целым числом копеек. Первые участники получают по одной дополнительной копейке, пока не распределён остаток. Разница между долями не превышает копейки.

| GET | Ответ |
| --- | --- |
| `/health` | HTTP 200 и статус ok |
| `/split/10000/3` | `{"total":10000,"people":3,"shares":[3334,3333,3333]}` |
| `/split/10000/0` | HTTP 400. Допустимы 1–100 участников и положительная сумма в диапазоне long |

## Локальная проверка

Нужны JDK 21, Maven 3.9, Docker и Python 3. Команды для Bash из корня проекта.

```bash
mvn -B verify
docker build -t sharecheck:local .
docker run --rm -d --name sharecheck-local -p 127.0.0.1:8080:8080 sharecheck:local
curl -fsS --retry 10 --retry-all-errors --retry-delay 1 http://127.0.0.1:8080/health
python3 tests/e2e.py
docker stop sharecheck-local
```

Пять unit-тестов проверяют границы и арифметику. Интеграционный тест поднимает настоящий HTTP-сервер на свободном порту и проверяет сериализацию Gson. Внешних БД и очередей нет. Два E2E-теста обращаются к контейнеру по HTTP.

## Доставка

[Запуски и отчёты](https://github.com/jizqwe/sharecheck-ci/actions) · [Workflow](.github/workflows/delivery.yml) · [Playbook](deploy/site.yml)

1. Pull request в main, push в main и ручной запуск инициируют параллельно Maven и три проверки. Semgrep применяет p/java, Gitleaks сканирует историю с маскированием, Trivy анализирует CycloneDX SBOM с прямыми и транзитивными зависимостями. Блокируют находки Semgrep и Gitleaks, HIGH/CRITICAL в Trivy и неполный список компонентов. Результаты доступны в Artifacts.
2. После всех проверок Docker собирает приложение в Maven и переносит в JRE только JAR и runtime-зависимости. Процесс работает от UID 10001. При ошибке E2E публикация блокируется.
3. Только main вне PR публикует проверенный образ без пересборки. Полный тег — `ghcr.io/jizqwe/sharecheck-ci:sha-<полный SHA коммита>`. Следующее задание получает неизменяемую ссылку с digest из сводки image. При закрытом GHCR нужен доступ на чтение пакета. Войдите через `docker login ghcr.io` с read:packages, затем для проверенного коммита выполните:

```bash
image="ghcr.io/jizqwe/sharecheck-ci:sha-$(git rev-parse HEAD)"
docker pull "$image"
docker run --rm -d --name check-release -p 127.0.0.1:8080:8080 "$image"
curl -fsS --retry 10 --retry-all-errors --retry-delay 1 http://127.0.0.1:8080/split/10000/3
docker stop check-release
```

4. Задание deploy управляет Linux через SSH с проверкой ключа хоста. Ansible скачивает отсутствующий digest, удаляет временные данные авторизации, поддерживает один контейнер sharecheck и проверяет ответ изнутри сервера. Повторный запуск обязан вернуть changed=0, failed=0 и unreachable=0. Оба результата доступны в Job summary.

## Выбор сервера

По умолчанию [vm.sh](deploy/vm.sh) запускает на хосте задания deploy временную Debian 12 в QEMU/KVM. Гостевая ОС имеет собственное ядро, SSH и Docker Engine. Порт 2222 на loopback контроллера перенаправлен на SSH гостя. Одноразовые ключи генерируются в закрытом временном каталоге во время запуска. Сравнение boot ID проверяет границу между ОС. После теста ВМ выключается, публичного URL нет.

Для постоянного сервера с Python 3, python3-requests, Docker Engine и sudo без пароля добавьте в Settings → Secrets and variables → Actions:

| Secret | Назначение |
| --- | --- |
| DEPLOY_HOST | Адрес сервера, доступный по SSH с runner. Включает режим постоянного сервера |
| DEPLOY_PORT | Порт SSH, по умолчанию 22 |
| DEPLOY_USER | Пользователь SSH |
| DEPLOY_KEY | Приватный ключ для отдельной учётной записи деплоя |
| DEPLOY_KNOWN_HOSTS | Проверенная запись known_hosts с учётом порта |

После настройки запустите Actions → ShareCheck delivery → Run workflow на main. Ошибка подключения остановит деплой. Автоматического перехода с указанного сервера на временную ВМ нет. Для GHCR используется краткоживущий GITHUB_TOKEN. Порт приложения привязан к loopback сервера. На сервере выполните `curl -fsS http://127.0.0.1:8080/split/10000/3`.

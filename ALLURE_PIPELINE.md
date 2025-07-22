# Allure Test Reports в GitLab CI Pipeline

## Обзор

Добавлена новая джоба `professional_testing` в GitLab CI пайплайн, которая выполняет все тесты и генерирует профессиональные Allure отчеты.

## Структура пайплайна

```
stages:
  - build      # Сборка для разных платформ
  - test       # 🆕 Профессиональное тестирование с Allure
  - package    # Упаковка multi-platform JAR
```

## Новая джоба: `professional_testing`

### Что выполняет:

1. **Установка Allure CLI** - Автоматическая загрузка и настройка Allure 2.24.0
2. **Выполнение тестов** - Запуск всех unit, integration и performance тестов
3. **Генерация отчетов** - Создание HTML отчета с детальной статистикой
4. **Публикация** - Развертывание отчетов в pub_cellframe репозиторий

### Технические детали:

```yaml
professional_testing:
  extends: .test
  image: demlabs/debian/amd64:java11
  needs:
    - job: debian:amd64:glibc17:build
      artifacts: true
```

### Выполняемые команды:

```bash
# 1. Установка Allure
curl -o allure-2.24.0.tgz -L "https://repo.maven.apache.org/.../allure-commandline-2.24.0.tgz"
tar -xzf allure-2.24.0.tgz
export PATH=$PWD/allure-2.24.0/bin:$PATH

# 2. Переключение на ветку с тестами
git checkout feature/professional-test-coverage

# 3. Запуск тестов с Allure
./gradlew clean testWithAllureReport --stacktrace --info

# 4. Генерация HTML отчета
allure generate build/allure-results --output build/allure-report --clean

# 5. Публикация отчетов
/opt/buildtools/deploy_files.sh pub_cellframe java/java-cellframe/$CI_COMMIT_REF_NAME/test-reports/ build/allure-report.tar.gz
```

## Артефакты

Джоба создает следующие артефакты:

- `build/allure-results/` - Raw результаты тестов (JSON)
- `build/allure-report/` - HTML отчет для просмотра
- `build/allure-report.tar.gz` - Архив отчета для скачивания
- `build/test-results/` - JUnit XML результаты
- JUnit reports для GitLab UI

## Где найти отчеты

### 1. В GitLab Interface
- **Pipeline** → **Jobs** → **professional_testing** → **Browse artifacts**
- **Tests** tab в Merge Request (JUnit integration)

### 2. В публичном репозитории
```
https://pub.cellframe.net/java/java-cellframe/{BRANCH_NAME}/test-reports/
├── allure-report.tar.gz          # Архив отчета
└── allure-report-{BRANCH}/       # Распакованный отчет
    ├── index.html               # Главная страница отчета
    ├── data/                    # Данные тестов
    ├── plugins/                 # Allure плагины
    └── static/                  # CSS/JS ресурсы
```

### 3. Прямой доступ к HTML отчету
```
https://pub.cellframe.net/java/java-cellframe/{BRANCH_NAME}/test-reports/allure-report-{BRANCH}/index.html
```

## Gradle Tasks для Allure

### Новые задачи:

```bash
# Запуск тестов с генерацией Allure отчета
./gradlew testWithAllureReport

# Только генерация отчета (если результаты уже есть)
./gradlew allureReport

# Кастомная задача для CI
./gradlew generateAllureReport
```

### Конфигурация:

- **Allure Version**: 2.24.0
- **Results Directory**: `build/allure-results`
- **Report Directory**: `build/allure-report`
- **Parallel Execution**: Включено для faster builds
- **Memory**: 2GB heap для тестов

## Содержимое Allure отчетов

### 📊 Dashboard
- Общая статистика тестов (пройдено/провалено/пропущено)
- Время выполнения
- Диаграммы успешности

### 📋 Suites
- Тесты сгруппированы по пакетам
- Детализация по классам и методам
- Время выполнения каждого теста

### 📈 Graphs  
- Severity distribution
- Duration trends
- Categories breakdown

### 🏷️ Categories
- Epic → Feature → Story hierarchy
- Теги (crypto, integration, performance)
- Severity levels (Critical, Normal, Minor)

### 📝 Timeline
- Хронология выполнения тестов
- Параллельное выполнение visualization
- Performance bottlenecks

### 🔗 Links
- Issues в GitLab
- Test management links
- Documentation references

## Test Categorization

### Epic Level:
- **Core Utilities** - Базовые утилиты
- **Cryptographic Operations** - Криптографические функции  
- **Wallet Management** - Управление кошельками
- **CLI Interface** - Интерфейс командной строки

### Feature Level:
- **Algorithm Validation**
- **Error Handling** 
- **Performance Testing**
- **Input Validation**

### Tags:
- `@Tag("crypto")` - Криптографические тесты
- `@Tag("integration")` - Интеграционные тесты
- `@Tag("performance")` - Performance тесты
- `@Tag("error-handling")` - Тестирование ошибок

## Запуск локально

```bash
# 1. Переключение на ветку с тестами
git checkout feature/professional-test-coverage

# 2. Установка Allure CLI (если не установлен)
# macOS
brew install allure

# Linux
wget https://repo.maven.apache.org/maven2/io/qameta/allure/allure-commandline/2.24.0/allure-commandline-2.24.0.tgz
tar -xzf allure-commandline-2.24.0.tgz
export PATH=$PWD/allure-2.24.0/bin:$PATH

# 3. Запуск тестов с генерацией отчета  
./gradlew clean testWithAllureReport

# 4. Открытие отчета в браузере
allure serve build/allure-results
```

## Configuration Files

### `src/test/resources/allure.properties`
```properties
allure.results.directory=build/allure-results
allure.link.tms.pattern=https://gitlab.demlabs.net/cellframe/java-cellframe/-/issues/{}
allure.link.issue.pattern=https://gitlab.demlabs.net/cellframe/java-cellframe/-/issues/{}
```

### `src/test/resources/environment.properties`
```properties
Project=Java Cellframe SDK
Version=1.4.0
Platform=Multi-platform
Framework=JUnit 5
Build.Tool=Gradle
```

## Troubleshooting

### Джоба падает с ошибкой native libraries
- Это ожидаемо в CI environment
- Тесты адаптированы для graceful degradation
- Основные unit тесты выполнятся успешно

### Нет Allure отчета в artifacts
- Проверьте что джоба `professional_testing` выполняется
- Убедитесь что ветка `feature/professional-test-coverage` существует
- Проверьте логи установки Allure CLI

### Отчет пустой
- Убедитесь что тесты выполняются с Allure listener
- Проверьте `build/allure-results` directory на наличие JSON файлов
- Validate JUnit platform configuration

## Интеграция с существующими тестами

Новая джоба **дополняет** существующее тестирование:

- **Bash тесты** (в `debian:amd64:glibc17:build`) - Продолжают работать как раньше
- **Java тесты** (в `professional_testing`) - Добавляют unit-level покрытие
- **Оба подхода** дают comprehensive test coverage

## Планы развития

- [ ] **Test History** - Интеграция с GitLab для historical trends
- [ ] **Coverage Reports** - Добавление JaCoCo coverage в Allure
- [ ] **Custom Categories** - Настройка failed test categorization
- [ ] **Notifications** - Slack/Email уведомления о test failures
- [ ] **Performance Trends** - Tracking performance degradation over time

## Полезные ссылки

- [Allure Documentation](https://docs.qameta.io/allure/)
- [Allure JUnit 5 Integration](https://docs.qameta.io/allure/#_junit_5)
- [GitLab CI Artifacts](https://docs.gitlab.com/ee/ci/artifacts.html)
- [Проект Wiki](https://wiki.cellframe.net/Resources/Manual/Cellframe+Tool+Sign+(Java)) 
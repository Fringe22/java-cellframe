# Cellframe Java SDK - Test Suite

Комплексная система тестирования для Cellframe Java SDK, организованная по модульному принципу.

## 🏗️ Структура Тестов

```
tests/
├── run_all_tests.sh              # Главный скрипт запуска
├── test_basic_functionality.sh   # Базовая функциональность (help, version)
├── test_glibc_compatibility.sh   # GLIBC совместимость 
├── test_wallet_operations.sh     # Операции с кошельками
├── test_transaction_signing.sh   # Подпись транзакций
├── utils/
│   └── test_helpers.sh           # Общие функции
└── README.md                     # Эта документация
```

## 🚀 Быстрый Старт

### Запуск Всех Тестов
```bash
# Из корня проекта
./tests/run_all_tests.sh
```

### Запуск Конкретного Теста
```bash
./tests/run_all_tests.sh test_basic_functionality
./tests/run_all_tests.sh test_wallet_operations
```

### Запуск Нескольких Тестов
```bash
./tests/run_all_tests.sh test_basic test_glibc
```

## 📋 Доступные Тесты

### 1. Basic Functionality (`test_basic_functionality.sh`)
**Назначение**: Проверка базовой функциональности JAR файла
- ✅ Help output - корректность справки
- ✅ Version check - работа команды `--version`
- ✅ JAR integrity - целостность JAR файла и наличие компонентов

### 2. GLIBC Compatibility (`test_glibc_compatibility.sh`)
**Назначение**: Анализ совместимости нативных библиотек
- ✅ Library extraction - извлечение нативной библиотеки
- ✅ GLIBC analysis - анализ требований GLIBC
- ✅ GLIBC compatibility - проверка совместимости с GLIBC 2.17
- 📊 Library properties - анализ свойств библиотеки

### 3. Wallet Operations (`test_wallet_operations.sh`)
**Назначение**: Операции создания кошельков и получения адресов
- ✅ Wallet creation - создание кошелька с seed фразой
- ✅ Address generation - получение адреса из кошелька
- ✅ Seed address generation - получение адреса из seed
- ✅ Multiple networks - тестирование разных сетей

### 4. Transaction Signing (`test_transaction_signing.sh`)
**Назначение**: Подпись транзакций в различных режимах
- ✅ File transaction signing - подпись с файлами ввода/вывода
- ✅ Stdin transaction signing - подпись через stdin/stdout
- ✅ Beautified output - форматированный JSON вывод
- ✅ Transaction validation - валидация формата транзакций

## ⚙️ Опции Запуска

### Основные Опции
```bash
./tests/run_all_tests.sh [OPTIONS] [TESTS...]

-h, --help          # Показать справку
-f, --fail-fast     # Остановка при первой ошибке
-p, --parallel      # Параллельный запуск (экспериментально)
-l, --list          # Список доступных тестов
-v, --verbose       # Подробный вывод
```

### Примеры Использования
```bash
# Все тесты
./tests/run_all_tests.sh

# С остановкой при ошибке
./tests/run_all_tests.sh --fail-fast

# Параллельный запуск
./tests/run_all_tests.sh --parallel

# Список тестов
./tests/run_all_tests.sh --list

# Конкретные тесты
./tests/run_all_tests.sh test_basic test_wallet

# Подробный вывод
./tests/run_all_tests.sh -v test_glibc
```

## 🔧 Запуск Отдельных Тестов

Каждый тест можно запускать независимо:

```bash
# Базовая функциональность
./tests/test_basic_functionality.sh

# GLIBC совместимость  
./tests/test_glibc_compatibility.sh

# Операции с кошельками
./tests/test_wallet_operations.sh

# Подпись транзакций
./tests/test_transaction_signing.sh
```

## 📊 Интерпретация Результатов

### Статусы Тестов
- ✅ **PASS** - тест прошел успешно
- ❌ **FAIL** - тест завершился с ошибкой
- ⚠️ **WARNING** - тест прошел с предупреждениями (известные проблемы)

### Типичные Результаты

#### Успешное Выполнение
```
🎉 ALL TESTS PASSED!
The Cellframe Java SDK is working correctly.
```

#### Частичный Успех
```
📊 Results:
   Total tests: 4
   Passed: 3
   Failed: 1
```

#### Критические Тесты
Обязательными для прохождения считаются:
- Basic Functionality (help, version, JAR integrity)
- Wallet Operations (создание кошелька)

## 🛠️ Требования

### Системные Зависимости
- **Java 11+** - для запуска JAR
- **python3** - для валидации JSON
- **objdump** - для анализа библиотек  
- **nm** - для анализа символов
- **unzip** - для извлечения файлов

### Файлы Проекта
- `build/libs/*.jar` - собранный JAR файл
- `build.gradle.kts` - для определения корня проекта

## 🔍 Отладка Тестов

### Включение Подробного Вывода
```bash
./tests/run_all_tests.sh -v test_name
```

### Проверка Зависимостей
```bash
# Проверка Java
java -version

# Проверка Python
python3 --version

# Проверка утилит
objdump --version
nm --version
```

### Ручная Проверка JAR
```bash
# Проверка наличия JAR
ls -la build/libs/

# Тест базовой работы
java -jar build/libs/*.jar --version
```

### Временные Файлы
Тесты создают временные файлы в `/tmp/`:
- `/tmp/test_wallet_ci.dwallet` - тестовый кошелек
- `/tmp/test_transaction*.json` - файлы транзакций
- `/tmp/test_wallet_address.txt` - сохраненный адрес кошелька

## 🏃‍♂️ Интеграция с CI/CD

### GitLab CI
Замените в `.gitlab-ci.yml`:
```yaml
# Старый способ
- bash ci-test-glibc.sh

# Новый способ  
- ./tests/run_all_tests.sh
```

### GitHub Actions
```yaml
- name: Run Tests
  run: ./tests/run_all_tests.sh
```

### Jenkins
```groovy
sh './tests/run_all_tests.sh'
```

## 📝 Добавление Новых Тестов

### 1. Создание Теста
```bash
# Создать новый файл теста
cp tests/test_basic_functionality.sh tests/test_my_feature.sh
```

### 2. Настройка Теста
```bash
#!/bin/bash
# Load helpers
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/utils/test_helpers.sh"

main() {
    print_section "MY FEATURE TESTING"
    
    # Ваши тесты здесь
    if my_test_function; then
        record_test "My test" "✓"
    else
        record_test "My test" "✗"
    fi
}

# Only run if called directly
if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then
    init_test_environment
    main
    print_test_summary
    cleanup_test_files
    exit $?
fi
```

### 3. Регистрация в Главном Скрипте
Добавить в `run_all_tests.sh`:
```bash
AVAILABLE_TESTS=(
    "test_basic_functionality.sh"
    "test_glibc_compatibility.sh" 
    "test_wallet_operations.sh"
    "test_transaction_signing.sh"
    "test_my_feature.sh"          # ← Новый тест
)
```

## 🔄 Миграция со Старого Скрипта

Старый `ci-test-glibc.sh` можно заменить на новую систему:

### Что Перенесено
- ✅ Все функциональные тесты
- ✅ GLIBC анализ
- ✅ Создание кошельков
- ✅ Подпись транзакций
- ✅ Обработка ошибок

### Улучшения
- 🔧 Модульная структура
- 📊 Лучшая отчетность  
- ⚡ Параллельное выполнение
- 🎯 Выборочный запуск
- 🛠️ Единые утилиты

### Обратная Совместимость
Старый скрипт по-прежнему работает, но рекомендуется переход на новую систему.

---

**Создано**: Для улучшения поддержки и масштабируемости тестирования Cellframe Java SDK 
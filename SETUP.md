# Lyra: настройка окружения и запуск

Инструкция для первого запуска проекта на новом Mac. Пройди по шагам сверху вниз — после шага 16 проект готов к сборке.

## Что понадобится

| Компонент | Версия | Зачем |
|---|---|---|
| macOS | актуальная | — |
| JDK | 17 (Temurin) | Android Gradle Plugin 9 требует Java 17+ |
| Android SDK Platform | 36 | `compileSdk = 36` |
| Android SDK Build-Tools | 36.0.0 | сборка ресурсов и упаковка APK |
| Android SDK Platform-Tools | любая свежая | `adb`, установка и запуск на телефоне |
| Gradle | 9.1.0 | скачивается автоматически через `./gradlew` |

Технологии самого проекта: Kotlin 2.3.20, Jetpack Compose (BOM 2026.03.01), AGP 9.0.1, `minSdk = 26`, `targetSdk = 36`.

---

## 1. Устанавливаем Homebrew

Homebrew понадобится для установки остальных инструментов.

Открой Terminal и выполни:

```bash
/bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"
```

После установки добавь Homebrew в PATH:

```bash
echo 'eval "$(/opt/homebrew/bin/brew shellenv)"' >> ~/.zprofile
eval "$(/opt/homebrew/bin/brew shellenv)"
```

Проверь:

```bash
brew --version
```

> На Intel Mac путь к Homebrew будет `/usr/local/bin/brew` — проверь, какой у тебя, и поправь строку в `~/.zprofile`.

## 2. Устанавливаем Git

Git нужен для работы с репозиторием.

```bash
xcode-select --install
```

macOS предложит установить Command Line Tools. Подтверди установку и дождись завершения.

Проверь:

```bash
git --version
```

## 3. Устанавливаем Java JDK 17

Android-проект использует Java 17.

```bash
brew install --cask temurin@17
```

Проверь:

```bash
java -version
```

В выводе должна быть версия 17 (`openjdk version "17..."`).

## 4. Устанавливаем Android CLI

Android CLI позволяет управлять Android SDK из терминала. Android Studio для этого не нужна.

```bash
curl -fsSL https://dl.google.com/android/cli/latest/darwin_arm64/install.sh | bash
```

> На Intel Mac замени `darwin_arm64` на `darwin_x86_64`.

Проверь:

```bash
android --version
```

Если команда не найдена, открой новое окно терминала. Если проблема осталась, проверь, добавлен ли `~/.local/bin` в PATH.

## 5. Устанавливаем Android SDK

SDK содержит инструменты, необходимые для сборки и запуска Android-приложений.

Для Lyra нужны:

- Android Platform 36
- Android Build Tools 36.0.0
- Android Platform Tools (включают ADB)

Установи их одной командой:

```bash
android sdk install platforms/android-36 build-tools/36.0.0 platform-tools
```

Если установщик попросит принять лицензии, соглашайся.

Проверь, что всё установилось:

```bash
android sdk list
```

В списке должны быть строки `platforms/android-36`, `build-tools/36.0.0`, `platform-tools`.

Добавь переменную окружения `ANDROID_HOME`:

```bash
cat <<'EOF' >> ~/.zshrc

# Android SDK
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
EOF
```

Примени изменения:

```bash
source ~/.zshrc
```

Проверь:

```bash
echo $ANDROID_HOME
adb version
```

Ожидаемый путь к SDK:

```text
/Users/имя_пользователя/Library/Android/sdk
```

## 6. Устанавливаем VS Code

```bash
brew install --cask visual-studio-code
```

Чтобы открывать проекты командой `code .`:

1. Открой VS Code.
2. Нажми `Cmd + Shift + P`.
3. Найди `Shell Command: Install 'code' command in PATH`.
4. Выбери эту команду.

Проверь:

```bash
code --version
```

## 7. Устанавливаем OpenCode

OpenCode будет использоваться для работы с кодом через AI-агента.

```bash
curl -fsSL https://opencode.ai/v2/install | bash
```

Проверь:

```bash
opencode --version
```

После установки открой проект и запусти:

```bash
opencode
```

Далее нужно подключить провайдера OpenCode Go и выбрать доступную модель. Для проекта мы используем MiniMax M3.1 Flash.

## 8. Клонируем проект

Создадим папку для проектов:

```bash
mkdir -p ~/Projects
cd ~/Projects
```

Клонируем репозиторий:

```bash
git clone https://github.com/anna-kry/lyra-android-widget.git
```

Переходим в папку проекта:

```bash
cd lyra-android-widget
```

Открываем VS Code:

```bash
code .
```

Если репозиторий приватный, GitHub попросит пройти авторизацию.

## 9. Собираем проект

Отдельная команда установки зависимостей не нужна.

В JavaScript-проектах мы привыкли к `npm install`. В Android-проекте за зависимости отвечает Gradle. В репозитории уже лежит Gradle Wrapper (`gradlew`), который сам скачает нужную версию Gradle (9.1.0) и зависимости проекта.

Первая сборка:

```bash
./gradlew assembleDebug
```

При первом запуске скачивание может занять несколько минут — это нормально. Нужен интернет.

Не нужно отдельно устанавливать Gradle. Используем только `./gradlew`, чтобы все компьютеры собирали проект одной и той же версией Gradle.

Готовый debug APK появится здесь:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## 10. Подключаем телефон по USB

Для тестирования будем использовать Samsung Galaxy A56.

### Включаем режим разработчика

На телефоне:

1. Открой настройки.
2. Перейди в «Сведения о телефоне».
3. Открой «Сведения о ПО».
4. Найди «Номер сборки».
5. Нажми на него семь раз.
6. При необходимости введи PIN-код.

Теперь в настройках появится раздел «Параметры разработчика».

### Включаем USB debugging

1. Открой «Параметры разработчика».
2. Найди «Отладка по USB».
3. Включи её.

### Подключаем телефон

1. Подключи телефон к Mac кабелем USB.
2. Разблокируй телефон.
3. Если появится запрос «Разрешить отладку по USB?», подтверди его.
4. Можно отметить «Всегда разрешать с этого компьютера».

Проверь подключение:

```bash
adb devices
```

В списке должно появиться устройство со статусом `device`:

```text
List of devices attached
XXXXXXXXXXXX    device
```

Если вместо `device` написано `unauthorized`, разблокируй телефон и подтверди запрос на отладку.

Если список пустой:

- проверь, что кабель поддерживает передачу данных;
- проверь, включена ли отладка по USB;
- попробуй переподключить телефон;
- перезапусти ADB:

```bash
adb kill-server
adb start-server
adb devices
```

## 11. Устанавливаем приложение на телефон

Когда телефон подключён, из корня проекта выполни:

```bash
./gradlew installDebug
```

Gradle соберёт приложение и установит его на телефон.

Запустить приложение вручную можно командой:

```bash
adb shell am start -n com.anna.lyra/.MainActivity
```

Также можно просто найти Lyra в списке приложений телефона.

## 12. Подключаем телефон по Wi-Fi

Можно работать без USB-кабеля. Для этого понадобится Wireless debugging.

Условие: Mac и телефон должны быть подключены к одной Wi-Fi сети.

На телефоне:

1. Открой «Параметры разработчика».
2. Включи «Беспроводная отладка».
3. Нажми «Подключить устройство с помощью кода сопряжения».
4. На экране появятся IP-адрес, порт и код сопряжения.

На Mac выполни:

```bash
adb pair IP:PAIRING_PORT
```

Например:

```bash
adb pair 192.168.1.15:37123
```

Введи код, который показан на телефоне.

После сопряжения вернись на основной экран «Беспроводной отладки». Там будет указан IP-адрес и отдельный порт для подключения.

```bash
adb connect IP:DEBUG_PORT
```

Проверь:

```bash
adb devices
```

Если устройство отображается со статусом `device`, можно устанавливать приложение:

```bash
./gradlew installDebug
```

Если подключение пропало, проверь IP и порт: они могут измениться после переподключения к сети.

## 13. Полезные команды

| Команда | Что делает |
|---|---|
| `./gradlew assembleDebug` | Собирает debug APK |
| `./gradlew assembleRelease` | Собирает release APK (без подписи) |
| `./gradlew installDebug` | Собирает и устанавливает приложение на телефон |
| `./gradlew testDebugUnitTest` | Запускает unit-тесты |
| `./gradlew connectedDebugAndroidTest` | Запускает UI-тесты на подключённом устройстве |
| `./gradlew lint` | Статический анализ проекта |
| `./gradlew clean` | Удаляет результаты предыдущих сборок |
| `adb devices` | Показывает подключённые устройства |
| `adb install -r путь/к.apk` | Устанавливает APK или обновляет существующее приложение |

Готовый debug APK находится здесь:

```text
app/build/outputs/apk/debug/app-debug.apk
```

> Unit-тестов в проекте пока нет — `testDebugUnitTest` завершается как `NO-SOURCE`. UI-тест (`MainScreenTest`) требует подключённого телефона или эмулятора.

## 14. Повседневная работа

Когда нужно продолжить работу над проектом на домашнем компьютере:

```bash
cd ~/Projects/lyra-android-widget
git pull
code .
```

Запускаем OpenCode:

```bash
opencode
```

После изменений можно собрать и установить приложение:

```bash
./gradlew installDebug
```

Git-коммиты и push выполняем самостоятельно.

## 15. Что делать, если что-то не работает

### `java: command not found`

Проверь установку JDK:

```bash
brew install --cask temurin@17
```

Открой новое окно терминала и проверь `java -version`.

### `android: command not found`

Перезапусти терминал. Проверь, что каталог установки Android CLI добавлен в PATH.

### `adb: command not found`

Проверь `ANDROID_HOME` и наличие platform-tools:

```bash
echo $ANDROID_HOME
ls "$ANDROID_HOME/platform-tools"
```

### `SDK location not found`

Gradle не нашёл SDK. Проверь переменную окружения:

```bash
echo $ANDROID_HOME
```

Если Gradle всё равно не находит SDK, создай локальный файл `local.properties` в корне проекта:

```properties
sdk.dir=/Users/имя_пользователя/Library/Android/sdk
```

Путь нужно заменить на свой. Этот файл индивидуален для каждого компьютера и не должен попадать в Git.

### `Failed to find target with hash string 'android-37'`

В проекте не установлена нужная версия Android Platform. Сейчас `compileSdk = 36`, поэтому должна быть установлена платформа 36:

```bash
android sdk install platforms/android-36
```

### `Permission denied` при запуске `./gradlew`

```bash
chmod +x gradlew
```

И повтори сборку.

### Сборка долго ничего не делает

При первой сборке Gradle скачивает инструменты и зависимости. Проверь интернет-соединение и дай ему время.

## 16. Проверка установки

Когда всё установлено, выполни:

```bash
brew --version
git --version
java -version
android --version
adb version
code --version
opencode --version
```

Затем в корне проекта:

```bash
./gradlew assembleDebug
```

Если сборка завершилась с `BUILD SUCCESSFUL`, окружение готово. 🚀

---

Небольшая заметка про Git: `local.properties`, папки `.gradle` и `build` не нужно коммитить. Это локальные настройки и результаты сборки, а не исходники проекта.

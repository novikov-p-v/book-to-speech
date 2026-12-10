# Publishing on Google Play

Application ID: **`io.github.novikovpv.booktts`** (permanent — never change it after the first upload).

## 1. Create the upload key (once)

Keep the keystore and passwords **outside the repository** and back them up. If you lose the upload key,
Google can reset it, but it takes days.

```bash
mkdir -p ~/keys
keytool -genkeypair -v -keystore ~/keys/booktts-upload.jks -alias booktts \
        -keyalg RSA -keysize 4096 -validity 10000
```

Then create `keystore.properties` in the project root (it is git-ignored):

```properties
storeFile=/home/<you>/keys/booktts-upload.jks
storePassword=...
keyAlias=booktts
keyPassword=...
```

Alternatively set `BOOKTTS_STORE_FILE`, `BOOKTTS_STORE_PASSWORD`, `BOOKTTS_KEY_ALIAS`, `BOOKTTS_KEY_PASSWORD`.
Without either, release builds are signed with the debug key (OK for your own phone, rejected by Play) and
Gradle prints a warning.

## 2. Build

```bash
./gradlew bundleRelease     # app/build/outputs/bundle/release/app-release.aab  -> upload to Play
./gradlew assembleRelease   # app/build/outputs/apk/release/app-<abi>-release.apk -> sideloading
```

Run these as **separate** commands: per-ABI APK splits are switched off whenever a bundle task is requested.

Before each upload, increase `versionCode` (and usually `versionName`) in `app/build.gradle.kts` — Play rejects
a `versionCode` it has already seen. Rebuild after changing it, then verify the bundle:

```bash
keytool -printcert -jarfile app/build/outputs/bundle/release/app-release.aab | grep SHA1   # = upload key
grep -rho 'android:version\(Code\|Name\)="[^"]*"' app/build/intermediates/merged_manifest/release/
```

Release notes in Play Console use language tags (≤ 500 chars per language):

```
<ru-RU>
• ...
</ru-RU>
<en-US>
• ...
</en-US>
```

## 3. Play Console checklist

- [ ] Developer account (one-time $25, identity verification).
- [ ] Create app: name "Book to Speech", default language, *App*, *Free*.
- [ ] **App signing:** let Google manage the app signing key; upload the `.aab` signed with your upload key.
- [ ] **Store listing:** texts below, 512×512 icon, 1024×500 feature graphic, ≥ 2 phone screenshots (`docs/store/screenshots/`).
- [ ] **Privacy policy URL:** `https://github.com/novikov-p-v/book-to-speech/blob/main/PRIVACY.md`
- [ ] **Data safety:** no data collected, no data shared. (Downloads go directly to GitHub.)
- [ ] **Ads:** no. **Content rating:** questionnaire (reference/education, no user content shared).
- [ ] **Target audience:** 13+ (simplest; avoids the Families program requirements).
- [ ] **Foreground service declaration** (Android 14+):
  - *Media playback* — "Reads the user's book aloud with the screen off; controlled from the media notification."
  - *Data sync* — "Downloads a voice model the user requested and exports a book to audio files the user requested."
  Google may ask for a short screen recording of each.
- [ ] **Closed testing** (new personal accounts): ≥ 12 testers opted in for 14 consecutive days, then apply for production.

## 4. Licensing notes

- **Licences:** the project's own source code is **MIT** (`LICENSE`). The built app also contains espeak-ng
  (GPL-3.0, inside sherpa-onnx 1.13.8), so the app package as distributed is covered by **GPL-3.0**: users must be
  able to get the complete corresponding source. The public GitHub repository satisfies this; keep it in sync
  with released versions (tag each release, e.g. `v0.1.0`). MIT is GPL-compatible, so nothing else changes.
- Voices are **downloaded by the user** from their original hosting, not bundled. The catalog
  (`app/src/main/assets/voices.json`) only lists voices whose licences allow redistribution and any use
  (CC0, public domain, CC BY / CC BY-SA with credit, Apache-2.0, OpenRAIL-M). Credits are shown in the app's
  *About* dialog. Removed for licence reasons: Piper *ru_RU-irina* (unknown), *ru_RU-ruslan* and *en_US-ryan*
  (non-commercial), *en_US-lessac* (research only) — they can still be imported manually from a `.tar.bz2`.
- Supertonic 3 is under **OpenRAIL-M** (use-based restrictions, e.g. no deceptive impersonation); the app's use
  (reading the user's own books) is compatible.
- The bundled RUAccent ё dictionary is MIT (`app/src/main/assets/ru/LICENSE-ruaccent.txt`).

## 5. Store listing

Keywords worked in naturally (Play penalises keyword lists): text to speech / TTS, audiobook, read aloud,
e-book reader, offline, voice reader, PDF/FB2/TXT; RU: озвучка книг, синтез речи, читалка, аудиокниги, чтение вслух,
без интернета. Don't add "epub" until EPUB is supported; don't name competitors.

**Title (≤ 30):**
- EN (en-US): Book to Speech: Offline TTS
- RU (ru-RU, default): Книга вслух: озвучка офлайн

**Short description (≤ 80):**
- EN: Text to speech book reader: listen to TXT, FB2, PDF as audiobooks offline
- RU: Озвучка книг TXT, FB2, PDF: читалка вслух и синтез речи без интернета

**Full description (EN):**
Book to Speech is an offline text to speech (TTS) reader that turns your own e-books into audiobooks right on your phone. No internet, no account, no ads.

Open a TXT, FB2 or PDF book and the app reads it aloud with natural neural voices that run entirely on your device. Listen while commuting, driving, working out or resting your eyes.

📚 BOOKS AND DOCUMENTS
• TXT in any encoding, FB2 / FB2.ZIP and PDF
• Chapters from the table of contents, PDF bookmarks or headings
• Remembers your reading position in every book
• Tap any sentence to start reading aloud from it; the current sentence is highlighted

🎧 AUDIOBOOK PLAYER
• Keeps reading in the background with the screen off
• Play / pause and skip chapters from the notification, lock screen, headphones or Bluetooth
• Adjustable reading speed
• Export a book or a single chapter to audio files (M4A, one per chapter) and listen in any music or audiobook player

🗣 NATURAL OFFLINE VOICES
• Supertonic: natural speech in 31 languages, several speakers
• Kokoro: high-quality English voices
• Piper: lightweight voices for older phones
• English, Russian, Ukrainian, German, French, Spanish, Italian, Polish and many more
• Language is detected automatically; choose a default voice per language or a voice per book
• Preview voices before downloading; import your own sherpa-onnx voice models
• Russian: restores «ё» and corrects word stress for accurate pronunciation

🔒 PRIVATE BY DESIGN
• Text-to-speech runs 100% on your device; your books never leave the phone
• No ads, no tracking, no analytics, no sign-up
• Free and open source

Each voice is downloaded once (20–350 MB). After that the reader works fully offline, even in airplane mode.

Book to Speech is a simple way to listen to books, articles and documents hands-free: a read-aloud app, e-book reader and offline voice reader in one.

**Full description (RU):**
«Книга вслух» — офлайн-читалка с синтезом речи (TTS), которая превращает ваши электронные книги в аудиокниги прямо на телефоне. Без интернета, без регистрации и без рекламы.

Откройте книгу TXT, FB2 или PDF — приложение прочитает её вслух естественными нейросетевыми голосами, которые работают полностью на устройстве. Слушайте книги в дороге, за рулём, на тренировке или когда устали глаза.

📚 КНИГИ И ДОКУМЕНТЫ
• TXT в любой кодировке, FB2 / FB2.ZIP и PDF
• Главы из оглавления, закладок PDF или заголовков
• Запоминает место чтения в каждой книге
• Нажмите на любое предложение, чтобы начать чтение вслух с него; текущее предложение подсвечивается

🎧 ПЛЕЕР АУДИОКНИГ
• Читает в фоне с выключенным экраном
• Пауза и переход по главам из уведомления, с экрана блокировки, наушников и Bluetooth
• Регулировка скорости чтения
• Экспорт книги или отдельной главы в аудиофайлы (M4A, по файлу на главу) — слушайте в любом плеере

🗣 ЕСТЕСТВЕННЫЕ ГОЛОСА БЕЗ ИНТЕРНЕТА
• Supertonic: естественная речь на 31 языке, несколько дикторов
• Kokoro: качественные английские голоса
• Piper: лёгкие голоса для слабых телефонов
• Русский, английский, украинский, немецкий, французский, испанский, итальянский, польский и многие другие
• Язык книги определяется автоматически; голос по умолчанию для языка или свой голос для книги
• Прослушивание голоса перед загрузкой; импорт своих моделей sherpa-onnx
• Русский язык: восстановление буквы «ё» и правильные ударения для точного произношения

🔒 ПРИВАТНОСТЬ
• Озвучка текста работает на 100% на устройстве; книги не покидают телефон
• Без рекламы, слежки, аналитики и регистрации
• Бесплатно и с открытым исходным кодом

Каждый голос скачивается один раз (20–350 МБ). После этого читалка работает полностью офлайн, даже в режиме полёта.

«Книга вслух» — простой способ слушать книги, статьи и документы: озвучка книг, чтение вслух, читалка и голосовой синтезатор речи в одном приложении.

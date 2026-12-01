# Token Harbor Manager

Android-এর একটি Native Kotlin + Jetpack Compose control panel, যা আপনার আগে থেকে থাকা Termux project-টি চালায়:

```bash
cd ~/tokenharbor-rotator
node server.cjs
```

অ্যাপটি Termux-এর `RUN_COMMAND` interface দিয়ে manager চালু করে। Manager `server.cjs`-কে child process হিসেবে চালায় এবং dashboard-কে status ও live logs দেয়। আপনার আসল `server.cjs`, `.env`, key file বা Token Harbor configuration এই ZIP-এ নেই এবং সেগুলো overwrite করা হয় না।

> **এটি প্রথম integration scaffold।** আপনার বাস্তব `server.cjs` ও key configuration না দেখে key file-এর প্রকৃত schema, valid/invalid key breakdown বা key rotation state নির্ভুলভাবে দেখানো সম্ভব নয়। বর্তমানে `keysLoaded` কেবল server-এর log-এ `12 keys loaded`, `loaded 12 keys` ইত্যাদি count পাওয়া গেলে দেখায়।

## কী আছে

- Native Android dashboard (Kotlin, Jetpack Compose, Material 3)
- Start / Stop / Restart
- Running state, process ID, uptime
- Live stdout/stderr logs
- Error / warning highlighting
- Log-এ প্রচলিত API key, token, bearer ও secret assignment format-এর জন্য basic masking
- Termux `RUN_COMMAND` integration with installed-package/service and permission diagnostics
- Token Harbor lighthouse logo in dashboard and Android launcher icon
- GitHub Actions workflow দিয়ে Debug APK build

## দরকার হবে

- Android-এ Termux ইনস্টল থাকতে হবে। সাধারণত Termux এবং plugin-গুলো একই trusted source থেকে ইনস্টল করা উচিত।
- Termux-এর ভেতরে Node.js ইনস্টল থাকতে হবে।
- আপনার আগের project এই path-এ থাকতে হবে: `~/tokenharbor-rotator/server.cjs`
- প্রথম setup-এর সময় ZIP extract করে একবার Termux-এ install script চালাতে হবে। এরপর প্রতিবার Termux-এ গিয়ে command লেখার দরকার হবে না; অ্যাপ থেকে Start/Stop/Restart করা যাবে।

## প্রথমবার Termux setup

১. ZIP extract করুন। Extract করা folder-এর ভেতরে `termux` directory থাকবে।

২. Termux খুলে storage access দিন:

```bash
termux-setup-storage
```

৩. ধরুন ZIP extract হয়েছে `Download/token-harbor-manager`-এ। তাহলে চালান:

```bash
bash ~/storage/downloads/token-harbor-manager/termux/install.sh
```

Extract folder-এর নাম বা location আলাদা হলে command-এ সেই path বসান। Script শুধু `android-manager` folder-এ manager files copy করবে; আপনার `server.cjs`, `.env` বা key files পরিবর্তন করবে না। এটি `~/.termux/termux.properties`-এ `allow-external-apps = true` যোগ/সেট করবে।

৪. Termux পুরোপুরি বন্ধ করে আবার খুলুন। পুরোনোভাবে `node server.cjs` চালু থাকলে সেটি আগে `Ctrl+C` দিয়ে বন্ধ করুন, যাতে একই server দুইবার start না হয়।

৫. Android app-এর APK install করার পর:

- Settings → Apps → Token Harbor Manager → Permissions → Additional permissions
- **Run commands in Termux environment** অনুমতি দিন।
- Termux app-এর battery setting-এ প্রয়োজন হলে Unrestricted / Don't optimize দিন। ডিভাইস অনুযায়ী background process বন্ধ হয়ে যেতে পারে।

৬. Token Harbor Manager খুলুন। প্রথমবার dashboard Termux-এর manager চালুর request পাঠাবে; manager `server.cjs` start করবে। এরপর Start / Stop / Restart ব্যবহার করা যাবে।

### Security সতর্কতা

`allow-external-apps = true` এবং `RUN_COMMAND` permission একসঙ্গে থাকলে অনুমতিপ্রাপ্ত অ্যাপ Termux environment-এ command চালাতে পারে। তাই এই permission কেবল নিজের build করা বা সম্পূর্ণ বিশ্বাসযোগ্য Token Harbor Manager APK-কে দিন। অচেনা APK-কে দেবেন না। Manager API শুধু `127.0.0.1` loopback address-এ bind করে; LAN-এ expose করে না।

Manager logs-এ পরিচিত token/secret pattern mask করার চেষ্টা করে, কিন্তু কোনো generic redaction শতভাগ নিশ্চয়তা দেয় না। আপনার `server.cjs` যেন secret বা সম্পূর্ণ key stdout/stderr-এ print না করে।

## APK build — ফোন থেকেই GitHub Actions

১. GitHub-এ নতুন repository তৈরি করুন, যেমন `token-harbor-manager`।
২. এই ZIP extract করে project-এর সব ফাইল repository-তে upload/push করুন।
৩. GitHub repository → Actions → **Build Android APK** → Run workflow চাপুন।
৪. Build শেষ হলে workflow-এর Artifacts থেকে `token-harbor-manager-debug-apk` download করুন।
৫. ZIP artifact extract করে `app-debug.apk` install করুন।

এই project Gradle 8.9, Android Gradle Plugin 8.7.3, Kotlin 2.0.21 এবং Java 17 ব্যবহার করে। GitHub Actions runner build-এর জন্য Android SDK install করে নেবে।

## Key count কীভাবে আসে

Manager server output-এ এই ধরনের log line চিনতে পারে:

```text
12 keys loaded
Loaded 12 keys
Detected 12 keys
keys: 12
```

আপনার Token Harbor এ অন্য wording ব্যবহার করলে count `—` দেখাতে পারে। প্রকৃত key list, valid/invalid status, rotation activity বা API response details যোগ করার আগে `server.cjs`-এর non-secret অংশ এবং key configuration-এর schema দেখতে হবে। Key/token value বা `.env` কখনো share করবেন না।

## Project structure

```text
TokenHarborManager/
├── app/                         # Native Android app
├── termux/
│   ├── manager.cjs              # Local control API + server process manager
│   ├── termux-start.sh          # Termux RUN_COMMAND launch script
│   └── install.sh               # One-time Termux installer
├── .github/workflows/build-apk.yml
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## Troubleshooting

- **Termux command service could not be started:** updated app এখন আলাদা করে দেখায় Termux package নেই, `RunCommandService` নেই, নাকি `RUN_COMMAND` permission দেওয়া হয়নি। Official Termux app (package `com.termux`) install/update করুন এবং একবার খুলুন।
- **RUN_COMMAND permission missing:** Android Settings → Apps → Token Harbor Manager → Permissions → Additional permissions → **Run commands in Termux environment** → Allow করুন। অ্যাপের FIRST-TIME SETUP অংশের shortcut এই App Info page খুলবে।
- **Termux service missing:** official Termux F-Droid বা GitHub build ব্যবহার করুন; service `com.termux.app.RunCommandService` থাকতে হবে।
- **OFFLINE / connection refused:** install script আবার চালান, Termux restart করুন, manager path ঠিক আছে কি না দেখুন।
- **allow-external-apps disabled:** Termux-এ `cat ~/.termux/termux.properties` দেখে property ঠিক আছে কি না যাচাই করুন।
- **server.cjs not found:** নিশ্চিত করুন ফাইলটি `~/tokenharbor-rotator/server.cjs` path-এ আছে।
- **Port already in use:** manager API-এর 18765 port আগে থেকেই অন্য process ব্যবহার করছে কি না পরীক্ষা করুন।
- **Keys Loaded = —:** server log-এ উপরের কোনো key-count format আছে কি না দেখুন। এটি key file scan করে না।

## Version 1.0.1 changes

- Fixed vague RUN_COMMAND startup failure reporting with checks for the Termux package, exported service, and permission.
- Added a shortcut to the app permission page.
- Added Token Harbor lighthouse branding to the dashboard and launcher icon.

## Current limitations

- App প্রথমবার manager start করতে Termux app এবং RUN_COMMAND permission দরকার।
- Android/OEM battery management Termux background process বন্ধ করে দিতে পারে।
- Server আগে থেকেই manual Termux session-এ চালু থাকলে প্রথম integration-এর আগে সেটি stop করতে হবে।
- Manager `server.cjs`-কে সরাসরি Node child process হিসেবে চালায়; আপনার server যদি নিজেই daemonize করে/নিজে background-এ fork করে, integration adjust করতে হবে।
- App-এর বর্তমান dashboard key count server logs থেকে অনুমান করে; key validity/rotation internals এখনও যুক্ত নয়।

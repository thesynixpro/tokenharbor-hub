# Token Harbor Manager — আপডেট নোট (v1.0.1)

## এই আপডেটে
- Termux package ও `RunCommandService` আছে কি না আগে যাচাই হয়।
- `com.termux.permission.RUN_COMMAND` না থাকলে Android Settings-এ ঠিক কোথায় Allow করতে হবে তা দেখায়।
- Service অনুপস্থিত/disabled হলে generic error-এর বদলে নির্দিষ্ট diagnostic দেখায়।
- Dashboard header ও Android launcher-এ Token Harbor lighthouse logo যুক্ত হয়েছে।
- FIRST-TIME SETUP card-এ permission settings shortcut যুক্ত হয়েছে।

## জরুরি সেটআপ
1. Official Termux (`com.termux`) install/update করে একবার খুলুন।
2. `termux/install.sh` চালিয়ে manager files install করুন; script `allow-external-apps = true` সেট করে।
3. Token Harbor Manager-এর App Info → Permissions → Additional permissions → `Run commands in Termux environment` Allow করুন।
4. `~/tokenharbor-rotator/server.cjs` এবং Node.js Termux-এ থাকতে হবে।

## নিরাপত্তা
শুধু নিজের তৈরি/বিশ্বস্ত APK-কে RUN_COMMAND permission দেবেন। `.env` বা আসল token/key কখনো ZIP, log বা screenshot-এ যোগ করবেন না।

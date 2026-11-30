# Project handoff note (বাংলা)

এই ZIP-এ Android app ও Termux-side manager scaffold আছে। বাস্তব Token Harbor source code এখানে অন্তর্ভুক্ত নয়। Termux-এর existing project path hardcoded হয়েছে `~/tokenharbor-rotator` ধরে, কারণ user-এর দেওয়া launch command ছিল:

```bash
cd ~/tokenharbor-rotator
node server.cjs
```

প্রথম build-এ dashboard start/stop/restart, local log stream, process status এবং log-derived key count implement করা হয়েছে। Key configuration-এর প্রকৃত schema অজানা থাকায় actual key values বা valid/invalid key analysis করা হয়নি।

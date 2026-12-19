# HL Helper

Android app that reads the MADFUT Higher or Lower screen and shows the odds in a small floating panel.

- Read only. It never taps or changes anything in the game.
- No INTERNET permission, so nothing can leave your phone.
- Odds come from `app/src/main/assets/cards.json`, the 21,185 cards exported from your game file.

## Get the APK (no Android Studio needed)
1. Create a new GitHub repository and upload everything in this folder (keep the `.github` folder).
2. Open the repository's **Actions** tab. The "Build APK" run starts by itself. Wait for the green tick.
3. Open the finished run and download **hl-helper-apk** under Artifacts. Unzip it to get `app-debug.apk`.
4. Copy the APK to your phone, open it and allow installing from this source.

## Use it
1. Open HL Helper and tap **Start**. Allow "Display over other apps", notifications, and screen capture.
2. Open the game and play. A panel at the bottom shows HIGHER, LOWER or COIN FLIP, the percentages, and what it read (for example "read pac 68, next card CAM").
3. If the "read" line shows the wrong number, ignore that round and tell whoever maintains this which stat and value it got wrong.
4. Stop it from the notification.

## What it reads
- The question line "WILL THE NEXT PAC BE HIGHER OR LOWER?" tells it which stat.
- The number under that stat label on the card is the current value.
- The position text in the strip on the right edge is the next card's position, used to narrow the odds.
- Goalkeeper stats (DIV, HAN, KIC, REF, SPD, POS) are matched to the GK cards.
- It does not read the next card's type, nation or club icons.

## Known limits
- Written without being able to build or run it on a phone. Text reading depends on your screen size, so expect to tune the positions in `ScreenParser.kt`.
- The odds assume the next card is drawn evenly from all cards in `cards.json`.
- Ties are shown as "Same" and not counted for either side.

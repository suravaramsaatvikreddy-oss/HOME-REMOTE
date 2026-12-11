# HomeRemote – LG webOS TV + Windows PC remote for Android

Kotlin + Jetpack Compose app (minSdk 26, compile/target SDK 34; runs on Android 11).
Controls **LG webOS TVs** over their LAN WebSocket API and **Windows 11 PCs** via a small Python receiver.
Multiple saved devices, pairing keys persisted on the phone.

## Repo layout
```
.github/workflows/android-apk.yml   CI: builds debug APK, uploads artifact
app/                                Android app (Compose)
  src/main/java/com/homeremote/app/
    data/   Device model + SharedPreferences repository
    net/    LgTvClient (webOS SSAP), PcClient, Discovery, WakeOnLan
    ui/     Device manager, TV remote, PC remote
receiver/windows/pc_receiver.py     Windows receiver (stdlib only)
gradlew, gradle/wrapper/            Gradle 8.9 wrapper
```

## Get the APK from GitHub
1. Create a repo, push this folder (`git init && git add . && git commit -m init && git push`).
2. Open **Actions → Build Android APK** (runs on every push; or *Run workflow*).
3. Download artifact **HomeRemote-debug-apk**, unzip, copy `app-debug.apk` to the phone and install
   (allow "install unknown apps").

Local build: JDK 17 + Android SDK, then `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`.

## LG webOS TV setup
- Phone and TV on the same Wi-Fi. Find the TV IP in Settings → Network.
- Enable *Settings → General → Devices/Network → LG Connect Apps* (wording varies by model/year).
- In the app: **Add device → LG webOS TV**, enter IP (or *Scan network*). Port **3000** (ws); try **3001** (wss) on newer models.
- Open the device. The TV shows a pairing prompt – accept it. The client-key is saved automatically; next time no prompt.
  If pairing gets stuck use **Re-pair**.
- *Power on* needs the TV's MAC address (optional field) and *Mobile TV On → Turn on via Wi-Fi* enabled on the TV; the app sends Wake-on-LAN.
- Not every command exists on every model/year (e.g. screen off, 3D toggle, channel keys on HDMI input). Unsupported ones simply do nothing.

## Windows 11 receiver
1. Install Python 3 (python.org or Microsoft Store). No packages needed.
2. Run `py -3 pc_receiver.py` (or double-click `start_receiver.bat`). It prints IP, port and **token**.
3. In the app: **Add device → Windows PC**, enter IP, port 8765 and the token.
4. **Firewall** (admin PowerShell, once):
   ```powershell
   New-NetFirewallRule -DisplayName "HomeRemote TCP" -Direction Inbound -Protocol TCP -LocalPort 8765 -Action Allow -Profile Private
   New-NetFirewallRule -DisplayName "HomeRemote Discovery" -Direction Inbound -Protocol UDP -LocalPort 8766 -Action Allow -Profile Private
   ```
   Make sure your Wi-Fi is set to a *Private* network.
5. Autostart at login (optional):
   `schtasks /Create /SC ONLOGON /TN "HomeRemote Receiver" /TR "pythonw.exe C:\path\to\pc_receiver.py" /RL LIMITED`

Notes: the token is stored in `%APPDATA%\HomeRemote\receiver.json` (`--new-token` rotates it). Input cannot be injected
into the lock screen, UAC prompts or elevated windows unless the receiver itself runs as administrator.
"Sleep" uses `SetSuspendState`; "Shut down/Restart" wait 5 s so **Cancel** works.
Test without Windows: `python pc_receiver.py --dry-run`.

## Security
Local network only. The PC receiver authenticates with a token but traffic is not encrypted – don't expose port 8765 to the internet.
The app accepts the TV's self-signed certificate (required for wss/3001) and allows cleartext traffic for LAN WebSockets.

## Extending
- New LG command: add a one-liner in `LgTvClient` (`request("ssap://…")`).
- New PC command: add a case in `dispatch()` in `pc_receiver.py` and a method in `PcClient`.
- New device type: add to `DeviceType`, a client in `net/`, and a screen in `ui/`.

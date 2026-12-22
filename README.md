# RemoteQueue

Control your **League of Legends** or **VALORANT** lobby and choose champions or agents from Android. RemoteQueue connects your phone to the PC client through a local Windows bridge.

The app focuses on the pre-match phase. The game client runs on the PC and determines which actions are available.

[Leer en español](README.es.md)

See [Security](SECURITY.md) for pairing, update verification and antivirus guidance.

**Version 0.8.4** · Android 8 or later · Windows x64

## Screenshots

### Windows

#### Connection

<img src="docs/screenshots/v084-windows-en-connection.png" width="850" alt="Connection">

#### Settings

<img src="docs/screenshots/v084-windows-en-settings.png" width="850" alt="Settings">

#### Developer

<img src="docs/screenshots/v084-windows-en-developer.png" width="850" alt="Developer">

### Android

| Home and pairing |
| --- |
| <img src="docs/screenshots/v084-en-start.png" width="230" alt="Home and pairing"> |

#### League of Legends

| Lobby | Game mode menu | Ready check |
| --- | --- | --- |
| <img src="docs/screenshots/v084-en-league-lobby.png" width="230" alt="Lobby"> | <img src="docs/screenshots/v084-en-league-modes.png" width="230" alt="Game mode menu"> | <img src="docs/screenshots/v084-en-league-ready.png" width="230" alt="Ready check"> |

| Champ Select | Champions | Rune pages |
| --- | --- | --- |
| <img src="docs/screenshots/v084-en-league-draft-sequential.png" width="230" alt="Champ Select"> | <img src="docs/screenshots/v084-en-league-champions.png" width="230" alt="Champions"> | <img src="docs/screenshots/v084-en-league-runes.png" width="230" alt="Rune pages"> |

| Create page | Rune editor |
| --- | --- |
| <img src="docs/screenshots/v084-en-league-create-rune.png" width="230" alt="Create page"> | <img src="docs/screenshots/v084-en-league-rune-editor.png" width="230" alt="Rune editor"> |

#### VALORANT

| Lobby | Game mode menu | Queue |
| --- | --- | --- |
| <img src="docs/screenshots/v084-en-valorant-lobby.png" width="230" alt="Lobby"> | <img src="docs/screenshots/v084-en-valorant-modes.png" width="230" alt="Game mode menu"> | <img src="docs/screenshots/v084-en-valorant-queue.png" width="230" alt="Queue"> |

| Agent Select | Collection | Skins |
| --- | --- | --- |
| <img src="docs/screenshots/v084-en-valorant-select.png" width="230" alt="Agent Select"> | <img src="docs/screenshots/v084-en-valorant-collection.png" width="230" alt="Collection"> | <img src="docs/screenshots/v084-en-valorant-skins.png" width="230" alt="Skins"> |

Android screenshots come from the local demos in the emulator. Windows shows the connected state without active pairing codes.

## Features

- **History and rank** — View recent matches and competitive rank for League or VALORANT. Both offline demos include sample data.
- **Android widget** — Add RemoteQueue from the home screen widget picker. Resize it to show the last verification time and open connection diagnostics.
- **Connection recovery** — The app retries the saved PC after network changes and reports missing networks, unreachable PCs and expired pairings. Android may suspend background work.
- **Connection** — Pair Android with the Windows bridge over QR or PIN on a private network. Reconnect a saved PC or disconnect the phone and generate new codes.
- **League** — Create lobbies, invite friends, search and respond to ready checks. Hover, ban and lock champions when the phase permits. View turns, chat and available role or pick-order swaps.
- **League modes** — Swiftplay configures champions and spells in the lobby. Classic uses its own catalog and position preferences. ARAM and ARAM Mayhem show initial choices and the bench for champion swaps, without role filters or the enemy team.
- **League loadout** — Change spells, see the equipped rune page, create or edit pages and select available skins. Client favorites are marked when data is available.
- **Alerts** — Enable League alerts for notifications during ready checks and Champ Select. Notifications disappear when each phase ends. Accept or decline matches manually. Android may limit background activity.
- **VALORANT** — Choose an available queue, invite friends, search or cancel, and manually select and lock agents. View allies’ chosen agents and equip owned weapon variants when the client allows it.
- **Windows** — View connection status, disconnect devices, change language and manage updates. Minimize to tray on close is enabled by default and can be turned off.
- **Language** — Android and Windows independently remember the choice of English or Spanish.

Available actions depend on the client, region and session phase. Demos reproduce the controls locally without changing accounts.

Tap the flag in Android to change language. In Windows, use the sidebar or Settings language selector. The tray menu can enable or disable automatic updates. Android asks for system confirmation to install an update.

## Connect

1. Download `DraftLink.apk` and `DraftLink-Windows.zip` from [Releases](https://github.com/turiDev7/RemoteQueue/releases) when a release is available. If there are no releases yet, build both packages using the development instructions below.
2. Extract **all** of `DraftLink-Windows.zip` and run `DraftLink.exe` from the portable folder. Open the desired game on the PC.
3. Double-click the Windows tray icon to show the QR code and PIN.
4. Install the APK on Android, allowing installation from your chosen source if prompted. Scan the QR code or enter the eight-digit PIN. Both devices must be on the same private network.
5. Choose **League of Legends** or **VALORANT**. With minimize to tray on close enabled, close the Windows window to keep the bridge in the tray. Clicking outside the window does not minimize it.

If PIN pairing fails, try the QR code and check the private network and firewall. Codes expire, and generating new ones invalidates the previous pairing. Do not open router ports or share active codes.

## Play with League of Legends

1. Open League on the PC, connect Android and choose **League of Legends**.
2. Select a mode and positions, invite friends or respond to invitations. The blue diamond marks priority positions reported by the client.
3. Optionally enable automatic acceptance, then tap **Search**. You can cancel the search or respond manually when a match is found.
4. During Champ Select, choose a champion and confirm your ban or pick. The timer shows the current phase and active players. Enemy picks are marked red, including simultaneous turns.
5. Use the loadout controls for spells and runes. After locking a champion, choose an available skin or chroma. Open Champ Select chat or tap an ally to request a position or pick order swap. Incoming requests can be accepted or declined. Use Dodge to leave Champ Select after reviewing the penalty warning.

Swiftplay configures two champions, positions and spells in the lobby and enters the game directly. Classic uses its own catalog and three position preferences. In ARAM and ARAM Mayhem, choose from the initial champions, swap with allies or take one from the bench. Bench swaps have a cooldown.

Background monitoring requires the Android app to remain connected. Android may stop the app in the background. Live acceptance depends on the PC client and network being available.

For a custom League installation, set `LEAGUE_LOCKFILE` to the lockfile path. Never publish that file or its credentials.

## VALORANT

1. Open VALORANT and sign in through Riot Client on the PC. Choose **VALORANT** in Android after pairing.
2. Open **Game modes** to choose an available queue. Invite friends, start the search or cancel it.
3. Select an available agent and lock manually. Allies' chosen agents refresh while the screen is open.
4. Open **Skin collection**, choose a weapon and select an owned variant to equip it when the client allows it.

The collection shows available owned cosmetics with catalog images. Change the equipped skin in the lobby or during queueing when Riot accepts the operation.

This integration uses unofficial Riot interfaces and the local VALORANT log to detect the region. Riot may change or restrict these interfaces. Review Riot’s policies before using third-party integrations with an account.

## Try without a PC

Tap **Try without a PC** in Android and choose League or VALORANT. The League demo simulates lobbies, search, ready checks, Champ Select, bans, swaps, chat, runes and skins. Tap ⇄ beside the phase timer to simulate an incoming request. You can also try Swiftplay, Classic, ARAM and ARAM Mayhem flows. The VALORANT demo includes modes, matchmaking, agent picks, invitations and a collection with simulated ownership. Changes are temporary and do not affect accounts.

## Development

### Windows

Build requirements are PowerShell, .NET Framework 4.8 and Node.js 24 x64.

```powershell
./windows/build.ps1
```

The script prepares the portable environment and creates `build/DraftLink-Windows.zip`.

### Android

Install Android SDK 36.1 and Gradle 9.3.1. From the repository root:

```sh
node artwork.mjs
gradle :app:assembleDebug
```

The artwork script downloads portraits from Data Dragon and CommunityDragon. The repository does not include a Gradle wrapper. Sign updates with the same key as the installed APK.

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The Windows build creates `build/DraftLink-Windows.zip`. These local builds can be used for testing when no release is published.

### Local development updates

The production connector can also deliver a newer Android APK over the paired, certificate-pinned local connection. Android verifies the APK hash, package, version and signing certificate before opening the system installer. Both devices must be on the same network with the connector open. Android requires installation permission and system confirmation.

To prepare a portable Windows build that also serves Android updates, sign the APK with the installed app's key and pass it to the build script.

```powershell
./windows/build.ps1 -AndroidApk <signed-apk-path>
```

For local Windows update testing, add `-StageLocalUpdate`. This stages the ZIP in `%LOCALAPPDATA%\DraftLink\updates\incoming` for the installed connector to check automatically. Increase the version first. The updater verifies the ZIP hash and executable version. GitHub updates require a published stable release.

Android release signing can be configured through the environment variables `DRAFTLINK_KEYSTORE`, `DRAFTLINK_KEY_ALIAS`, `DRAFTLINK_STORE_PASSWORD` and `DRAFTLINK_KEY_PASSWORD`. Keep the keystore and passwords private.

### Private updates for other PCs

After a Dev task, `outputs/RemoteQueue-Private-Setup.zip` contains a read-only invitation. Share it privately with `outputs/RemoteQueue-Dev.apk`. On the receiving PC, close other RemoteQueue instances, extract the ZIP and run `Instalar.cmd`. Then pair Android with that PC using its QR code or PIN.

Both PCs need to be on the same private network, with the source PC online. Windows checks every five minutes. Android receives updates from its paired PC and asks for installation confirmation. Allow TCP 18791 and UDP 18792 on the private network if needed.

The invitation contains a read-only credential. Run `scripts/revoke-dev-feed.ps1` to revoke it and `scripts/publish-dev-feed.ps1 -Enable` to create a new invitation. No GitHub release is required.

### Development watcher

Run `./scripts/dev.ps1` from PowerShell in the repository root. It watches source changes, rebuilds and restarts Windows Dev, and installs Android Dev through ADB when an authorized USB or wireless debugging device is connected. Pair the two Dev apps once using QR or PIN.

Windows Dev uses ports 18787 and 18788, allowing the production connector to remain open. Android Dev uses `dev.draftlink.dev` and connects to the Dev connector. Windows Dev keeps separate pairing credentials. Ctrl+C stops the watcher and leaves the Windows app running.

After installing a compatible Dev build once and pairing it using QR or PIN, use **Check for updates** to update over Wi-Fi. RemoteQueue Dev must be running on the PC and reachable on the local network. The app also checks for new builds every minute while its main screen is active. Android requests installation permission and confirmation. Dev APKs must use the same signing key.

To create the desktop shortcut, run `./scripts/create-dev-shortcut.ps1`. Open **RemoteQueue Dev** to start the watcher. Keep its console open for automatic local builds and ADB installation.

Requirements are .NET Framework 4.8, Node.js 24, Android SDK 36.1, Gradle 9.3.1 and ADB. Run `node artwork.mjs` once if artwork is missing. The first build may download dependencies. Windows dependencies are reused from `build/Windows` or the local ZIP in `outputs/`.

Use `-Once` for one deployment, `-BuildOnly -Once` to build only, `-SkipWindows` or `-SkipAndroid` for one platform, `-Serial <id>` to select an ADB device, and `-Gradle <path>` to specify Gradle. No GitHub release is required.

Connected client changes must also be reflected in the League and VALORANT demos. See [development guidelines](CONTRIBUTING.md).

### Android emulator for development

Open **RemoteQueue Android Dev** on the desktop to build the latest local Android Dev app, start the `Medium_Phone` virtual device, install the APK and open the app. Running it again reuses the emulator and updates the app while preserving its data. Close the emulator when finished.

To recreate the shortcut, run `./scripts/create-dev-shortcut.ps1`. You can also run `./scripts/open-android-dev.ps1` directly and pass `-Avd <name>` to choose another virtual device. The launcher log is in `build/dev/android-emulator-launch.log`.

### Tests

```sh
node --test pairing.test.mjs league.test.mjs loadout.test.mjs valorant.test.mjs valorant-artwork.test.mjs
```

Tests use simulated responses. League, VALORANT, notifications and the interface also require testing with real clients and devices.

### Publishing

Increment `versionCode` and `versionName` in `app/build.gradle` and the version and assembly attributes in `windows/Updates.cs`. Sign the APK with the same key as the installed production app. See [Security](SECURITY.md) for signing requirements. Build both packages and publish a stable release with `DraftLink.apk` and `DraftLink-Windows.zip`. The ZIP must contain the portable folder. Clients verify the GitHub SHA-256 digest.

## Credits

Independent project, unaffiliated with or endorsed by Riot Games. Game assets from [Data Dragon](https://developer.riotgames.com/docs/lol#data-dragon), [CommunityDragon](https://communitydragon.org/) and [Valorant API](https://valorant-api.com/). QR scanning uses [ZXing](https://github.com/zxing/zxing), and generation uses [QRCoder](https://github.com/codebude/QRCoder).

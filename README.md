# Mars Colony Manager

I built Mars Colony Manager as a seven-sol survival game in Kotlin and Jetpack Compose. I send crew on missions to keep the colony alive, manage repair jobs in Maintenance, and use NASA rover panoramas as references for planning. My account unlocks a Field Notebook where I can keep those references with my own notes.

## Setup

1. I open the repository root in Android Studio and sync Gradle using the bundled Gradle JDK. I install Android SDK **37** if Android Studio asks for it. The app runs on Android **8.0 (API 26)** or newer.
2. I install Python **3.10+** and start the account server from the repository root. It uses the Python standard library and creates its SQLite database in `backend/data/`.

   ```powershell
   py -3 backend/server.py
   ```

   On macOS or Linux I use `python3 backend/server.py`. I keep the terminal open for account actions. I can check the server at [its health endpoint](http://127.0.0.1:8787/health).

3. I run the **app** debug configuration on an Android Studio emulator. The debug app reaches my computer at `http://10.0.2.2:8787/`. I open **Account** using the profile icon in the top bar and create my own account. NASA requests go directly to the NASA API. [Android emulator networking](https://developer.android.com/studio/run/emulator-networking-address)

For a USB-connected Android device, I run the commands below from the repository root with `adb` (Android SDK Platform-Tools) on my path.

```powershell
adb reverse tcp:8787 tcp:8787
.\gradlew.bat :app:installDebug -PaccountApiUrl=http://127.0.0.1:8787/
```

I can also set `accountApiUrl` to an HTTPS URL for a deployed server. I set that URL when building a release with account access. The included server listens on loopback and I use an HTTPS reverse proxy if I deploy it. Account passwords and sessions are created during use and the backend database stays outside Git.

## Guest and signed-in features

| Access | What I can do |
|---|---|
| Guest | Play the expedition, assign crew, review mission reports, manage work orders, and browse or refresh the Mars Archive. |
| Signed in | Use the guest features, view my profile, and save NASA panoramas with private notes in my Field Notebook. |

I create an account with a call sign, email, and password. **Profile** retrieves my call sign, email, and joining date from the account server. My session survives an app restart. **Sign out** clears it on my device and revokes its token on the server when the server is reachable.

I open **Colony → Browse Mars Archive** and tap **Save** on a panorama. I can open the saved reference in **Field Notebook**, add or edit a note of up to 500 characters, or remove the reference and note after confirming. Each account has its own notebook on the device. I can still use it offline with a saved, unexpired session.

## How I play the expedition

I start with 65 oxygen, 60 energy, and 60 food. Each supply has a storage cap of 100.

1. I choose a mission leader on **Missions** or assign one from **Crew**.
2. I compare the forecasts, then launch one mission. It takes five seconds with most crew members and three with Sarah.
3. I open **Reports** to see the crew leader, research, and before/after supplies. The sol advances and the leader rests for one mission.
4. I survive by completing seven missions with all three supplies above zero. If any supply reaches zero, my expedition ends.

| Mission | Base supply reward | Energy cost | Matching skill |
|---|---:|---:|---|
| Search for Water | +38 oxygen | 8 | Geology |
| Solar Array Repair | +40 energy | 0 | Engineering |
| Greenhouse Expedition | +38 food | 6 | Biology |

Each completion consumes 14 oxygen, 12 energy, and 13 food. Matching a skill adds eight units of the main supply and 25 research. My score combines research with twice the remaining supplies, plus 300 points for surviving all seven sols. I can switch screens during a mission or restart the expedition after confirming.

## How I use Maintenance

1. I create a work order with a title and location and can add optional notes. The form validates input before saving.
2. I open an order to view or edit it. I move it from **Planned** to **In progress** by starting work.
3. I mark **Parts ready** and **Safety checked** to unlock **Complete work order**. I can see each change in the order’s timestamped history.
4. I confirm before deleting an order. Its history is removed with it.

## Remote data, offline use, and refresh alerts

- I use Retrofit and coroutines to search NASA’s Image and Video Library for Mars rover panoramas. The gallery displays a preview, title, credit, date, and description when available. Each card links to the original NASA record. [NASA Image and Video Library API](https://images.nasa.gov/docs/images.nasa.gov_api_docs.pdf)
- I save the archive records and last refresh result in Room. I can reopen the saved archive offline and view previews that Coil previously cached. I can also play, edit work orders, and work in my saved notebook without a connection.
- I use WorkManager to queue a refresh when I first open an empty or stale archive, and whenever I tap **Refresh**. A refresh waits for a network, runs if I leave the screen, and retries temporary failures with backoff. The newest successful results replace the gallery in one database transaction. Saved references stay in my notebook when an image drops out of the gallery.
- I see the queue, loading, empty, and error states in the archive. A failed fetch keeps the saved gallery available. When a manual refresh succeeds, the **Archive refreshes** notification opens the updated gallery. I can decline the Android 13+ notification prompt and still refresh. [WorkManager](https://developer.android.com/develop/background-work/background-tasks/persistent) · [Notification permission](https://developer.android.com/develop/ui/views/notifications/notification-permission)

## How I structured the code

| Area | What I use it for |
|---|---|
| `MainActivity.kt`, `ui/screens/`, `ui/components/` | Navigation Compose and reusable screens. The UI collects ViewModel state with `collectAsStateWithLifecycle()` and forwards actions through callbacks. |
| `viewmodel/` | Lifecycle-aware coroutines, form validation, loading and error states, and `StateFlow` for the UI. |
| `data/` | Repositories for the expedition, work orders, accounts, NASA archive, and notebook. I scope notebook reads and writes to the active account. |
| `data/remote/`, `model/` | Retrofit endpoints and Gson response classes, with separate models for the UI and application rules. |
| `ColonyDatabase.kt`, Room DAOs and entities | Local expedition progress, mission reports, work orders and events, archive records, and notes. Room `Flow` updates the UI after a write. The version 1 → 2 migration adds the new tables and preserves existing records. |
| `background/` | A unique WorkManager request fetches the archive using the same repository as the screen. The worker posts the completion alert after Room saves the results. |
| `backend/server.py`, `AccountSessionStore.kt` | My Python API serves registration, sign-in, profile, and logout. It hashes passwords with salted PBKDF2 and stores token digests. Android encrypts the saved session with a Keystore key. |

## Screenshots

| Colony | Missions |
|---|---|
| <img src="Screenshots/Endterm/colony.png" width="240" alt="Colony dashboard"> | <img src="Screenshots/Endterm/missions.png" width="240" alt="Missions and forecasts"> |
| I check my supplies and open the archive. | I compare missions and launch the next one. |

| Crew | Reports |
|---|---|
| <img src="Screenshots/Endterm/crew.png" width="240" alt="Crew and skills"> | <img src="Screenshots/Endterm/reports.png" width="240" alt="Mission report"> |
| I select a leader based on skills and availability. | I review the outcome of a completed mission. |

| Maintenance | Work order |
|---|---|
| <img src="Screenshots/Endterm/maintenance.png" width="240" alt="Maintenance list"> | <img src="Screenshots/Endterm/work-order.png" width="240" alt="Work order checklist"> |
| I see how many orders are planned, in progress, and completed. | I track the checklist and activity history. |

| New work order | Edit work order |
|---|---|
| <img src="Screenshots/Endterm/new-work-order.png" width="240" alt="New work order form"> | <img src="Screenshots/Endterm/edit-work-order.png" width="240" alt="Edit work order form"> |
| I enter the title, location, and notes. | I can correct details on an existing order. |

| Sign in | Create account |
|---|---|
| <img src="Screenshots/Endterm/sign-in.png" width="240" alt="Sign in screen"> | <img src="Screenshots/Endterm/create-account.png" width="240" alt="Account registration form"> |
| I sign in or continue as a guest. | I register with my own call sign and email. |

| Profile | Field Notebook |
|---|---|
| <img src="Screenshots/Endterm/profile.png" width="240" alt="Signed-in profile during a connection failure"> | <img src="Screenshots/Endterm/notebook.png" width="240" alt="Saved panorama and field note"> |
| My session is available after an offline restart. I can retry the profile fetch or open my notebook. | I read a saved NASA reference and add notes for a mission. |

| Mars Archive | Archive notification |
|---|---|
| <img src="Screenshots/Endterm/archive.png" width="240" alt="Mars Archive with cached panoramas"> | <img src="Screenshots/Endterm/refresh-notification.png" width="240" alt="Mars Archive refresh notification"> |
| I can browse cached NASA panoramas while my refresh is queued offline. | I tap the alert to open the refreshed archive. |

# 白い熊 ArcaneChat — changelog

The fork's own history, newest first. Upstream ArcaneChat's changelog is its own file,
[`CHANGELOG-upstream.md`](CHANGELOG-upstream.md), and is never touched.

Every release is built from the `custom` branch on the upstream release named in it: `foss`
flavor, `arm64-v8a`, app id `shiroikuma.arcanechat`, signed with the fork's key, so that it
installs beside official ArcaneChat.

## 2.69.0+009 — 2027-01-02

### 白い熊 ArcaneChat

Built on upstream **ArcaneChat v2.69.0**, the same release as 2.69.0+006. Contains the builds +007
to +009.

- **A file dialog of the app’s own** in place of Android’s picker, for opening, saving and choosing
  a directory: attachments, the gallery, profile and group pictures, the wallpaper, the picture of a
  QR code, the profile backup to import, files for Webxdc apps, fonts, the export directory, saving
  and importing on the UI page, and the tag list.
  - The list has five looks (columns, one column, compact, tiles, large tiles) and four orders (by
    name, newest, largest, by kind); hidden files are shown or not; several files can be marked at
    once where the app takes several.
  - It shows the storages with their free space and the directories used last, goes to a path that is
    typed, makes a new directory, and asks before it replaces a file.
  - **Search** in the directories below, by name, tags and regular expression, with filters.
  - It needs Android’s “All files access”. Without it, and below Android 11, Android’s own picker
    is used as before.
- **The access to all files is asked for at a start by hand**, over the chat list, as long as it is
  not given. “Not now”, or coming back without granting it, holds until the next start. Reopening
  the app from the recent apps after its process has ended counts as a start too.
- **A share dialog of the app’s own** in place of the system’s sheet, for invitations, the QR link,
  the proxy link, the log, attachments and the mail about a failed update. Every app is a pill with
  its icon, in two columns on a wide screen. Hold and move a pill to change the order; hold and let
  go for the menu: edit, to the top, to the bottom, reset the order, hide. The crash report keeps the
  system’s sheet.
  - **Direct targets:** a destination inside another 白い熊 app that offers them can be added as a pill
    of its own. A mail with a fixed receiver shows them too; the target gets the files or the text,
    never the address.
  - **The editor of a pill:** name, icon (the app’s own, 25 glyphs, any app’s icon, or any picture),
    and colour, for the glyph alone or for frame and text as well, with a live preview.
- **One colour picker for the whole app**, with swatches, sliders for red, green and blue with their
  values, a hex field and a live preview.
- **Folding, unfolding or turning the phone closes nothing:** the share dialog, its editor, the
  colour picker and the list of apps stay open with what was entered. The app’s screens are no
  longer made anew by a fold.
- **Screen reader:** the icons and colours of the editor and the colour picker have spoken names.
- **UI page:** the new sections “File dialog”, “Filters” and “Share dialog” with 47 new colour roles
  (176 roles in 20 sections), and “Reset filter order” in Maintenance. Orders, looks, edited pills, direct
  targets and the tag list travel in the export with the other UI customizations.

### Upstream ArcaneChat v2.69.0

Nothing new: the base is the release 2.69.0+002 was built on.

## 2.69.0+006 — 2026-12-30

### 白い熊 ArcaneChat

Built on upstream **ArcaneChat v2.69.0**, the same release as 2.69.0+005.

- **The call screen is a poster**, the same look as in 白い熊 臨電話. The other party’s picture is
  shown whole, without a frame, runs to the edges of the screen and fades into the ground, with the
  name over its lower end; without a picture there is a round stand-in. On the unfolded screen the
  picture is at the left, the name and the buttons at the right.
- **It says who, where and what:** the name, the address, this app’s own icon and name, the profile
  the call is on, and the status, which becomes the **running time** once the call is connected.
- **Ringing:** Silence, Message, On speaker and Block as small round buttons, and beneath them
  Decline (left, filled red) and Answer (right, filled green). A video call also has Video: answer
  it with the camera on, or without.
- **During a call:** Mute, Speaker, Video and More, each with its label, and End alone beneath
  them. A control that is on is filled. More holds the camera switch, the audio output and the way
  to the conversation.
- **No banner over the call screen.** With the permission “Display over other apps” the call
  screen comes up by itself also while the phone is in use, and the call rings without a banner;
  should the screen not come up within 1.5 seconds, the banner takes over.
- **Settings:** the section “Call screen” of the UI page has the permission, three button sizes,
  four fonts and sixteen colours. The default red of Decline and End is now `#D50000`.
- Ten new colour roles, all of the call screen (129 roles in 17 sections). The button sizes and
  fonts travel in the export with the other UI customizations.

### Upstream ArcaneChat v2.69.0

Nothing new: the base is the release 2.69.0+002 was built on.

## 2.69.0+005 — 2026-12-29

### 白い熊 ArcaneChat

Built on upstream **ArcaneChat v2.69.0**, the same release as 2.69.0+002. 2.69.0+003 and
2.69.0+004 were test builds and were not published; what they brought is listed here.

- **A screenshot of a conversation can lead back to it.** The automation provider answers the new
  method `screen_state`: while a conversation is in front, its name and a link,
  `shiroikuma-arcanechat://conversation/<profile>/<chat>` — and never a word of a message.
  白い熊 自由作業盤 asks it at the moment of a screenshot and keeps the link with the picture. The
  chat list, the settings and a call give no link; a conversation with a protected contact
  answers only that it is private.
- **The link opens the conversation** through a new exported activity that has no screen of its
  own and can send or change nothing. A conversation that is gone opens the chat list.
- The contract is described in `docs/automation.md`.
- **The theme's open items are closed.** The shapes the fork brought are drawn in code from the
  colour roles — the message bar's frame, the send button's ring, the file chip, the call
  screen's controls, and the panels of dialogs and menus (from Android 7 on) — so a changed role
  reaches them on every system, not only where the colour table works.
- **Upstream's last literal colours name a role**: the welcome screen is black instead of
  purple, the jump-to button has a ring, the close button of a quote, the list dividers, the
  frame of an attachment's preview, the delete disc of the avatar chooser, the tabs of the
  media, QR and sticker screens, and the name and status on the call screen.
- **Icons by role** on the action rows of a profile (mail, media, message) and on every row of
  the profile switcher (a person, a muted bell, the plus of “Add profile”); the muted glyph in
  the chat list is drawn in its role's colour instead of a grey bitmap.
- **Toasts in the theme.** Every toast of the app is a pill with a ground, a frame and a text
  colour of its own, set in the new section “Toasts” of the UI page — the one rose section. The
  bar that offers “undo” takes the same colours. A toast sent while the app is not in front is
  still the system's.
- **The duration lists of “Mute” and “Share location”** are icon pills like the rows of a menu;
  the rows of a choice list in a dialog take their label and mark colours from the roles.
- Five new colour roles: the ground of a quote's close button, the name and status of the call
  screen, and the toast's ground, frame and text (119 roles in 17 sections).
- The build moved to `tools/shiroikuma/build.sh`; the version code is now a plain number that
  rises by one with every build, and the build no longer leaves rebranded files in the tree.
- The build counter and the version code are kept in `gradle.properties`; signing reads its
  values from a `keystore.properties` that is not in the repository.
- The fork's history is this file, `CHANGELOG-shiroikuma.md`, one section per release; the
  repository is named `shiroikuma-arcanechat` on GitHub, and GitHub Actions is switched off
  for it, since every build is made locally.

### Upstream ArcaneChat v2.69.0

Nothing new: the base is the release 2.69.0+002 was built on.

## 2.69.0+002 — 2026-11-24

### 白い熊 ArcaneChat

Built on upstream **ArcaneChat v2.69.0** (up from v2.62.0), with the fork's look rebuilt on top:
the black-yellow theme of the 白い熊 family, with every colour a settable role. All 56
customization commits were replayed onto the new release (254 upstream commits; the native core
moved with it). 2.69.0+001 was a test build and was not published.

**The black-yellow theme, rebuilt**
- **114 colour roles in 16 sections** replace the dozen colours of before. Each kind of text,
  frame, ground, icon, divider and control state has a role of its own, set on the
  白い熊 ArcaneChat UI page in the section of its item, each with a **Default** button; **Reset all
  colours** is in Maintenance. The colours and the accent preset set in an earlier build are
  carried over, and the roles travel in the export.
- **The UI page is new**: a pill that opens the app's own settings, a **chip index** of all 19
  sections (tap to jump, long-press to drag the sections into a new order), **folding sections**
  with coloured heading icons, action rows as pills, an icon on every row. Order and fold state
  are remembered and exported. **Reset section order** is on the page.
- **Every button is an outlined pill** — in screens and in every dialog, the main action with a
  thick frame, delete actions in red. No filled and no bare-text button remains.
- **Every switch is the outlined pill with a dot**, never filled.
- **Every menu is a list of pill rows** with a role-coloured icon (drawn in code where upstream has
  none), a › on rows that open something, red delete rows and an outlined switch on toggle rows.
  The three platform context menus (relay list, account switcher, full-message view) became pill
  popups.
- **All settings screens** — upstream's too — draw their rows with icons and pills through one hook.
- **Japanese for every fork string**: 99 strings, 3 lists and 130 role and section labels.

**What behaves differently**
- **The app is always dark.** The theme picker under Appearance no longer changes the look.
- **The eight accent presets are gone**; the accent is a free colour under Foundation.
- **Answer, Decline and Hang up are unfilled rings** in green and red.
- **Below Android 11** the surfaces that upstream's layouts draw show the default colours only;
  the run-time colour table needs Android 11.

**Known gaps**
- About twenty of upstream's layouts and shapes still hold a literal colour that is not fed from a
  role; the fork's own XML shapes name a role resource instead of being drawn in code; profile
  rows and account-switcher rows have no role icons yet.

**Fork side**
- The build counter restarted at **+001** for the new upstream release; this is `2.69.0+002`,
  versionCode `300075802`.
- The fork's strings left `values/strings.xml` for files of their own (`sk_strings.xml`,
  `sk_role_strings.xml`, `sk_arrays.xml`, each with a Japanese twin), so `app_name` is the only
  line the fork changes in a file upstream edits constantly.
- The role table and the fork strings are generated: `tools/shiroikuma/gen_roles.py` and
  `tools/shiroikuma/gen_strings.py`.
- `values-night/colors.xml` is removed: a night-qualified copy of a colour beats the run-time
  colour table.

### Upstream ArcaneChat v2.62.0 – v2.69.0

- **Messages can be pinned in a chat**, with a banner over the conversation and a system message
  when someone unpins one.
- **A “Sending…” notification** lets a large message go on being sent in the background.
- **Mini-apps ask for permission per app** — camera, microphone, location, motion sensors — and
  new apps can be attached straight from a chat's apps gallery. Message Info shows a mini-app's
  last update time.
- **Message Info is easier to read**, and the “View Log” screen shows a waiting dialog while the
  log loads.
- The relay used for sending is chosen better; the “second device added” message comes back if it
  was deleted soon after a transfer; the app no longer registers for `mailto:` links.
- Fixes: rotated videos keep their aspect ratio, animated WebPs stay animated, Hebrew
  translations appear, mini-apps display properly.
- **New languages: Maltese and Burmese.** Updates to **core 2.69.0**.

## 2.62.0+001 — 2026-09-26

### 白い熊 ArcaneChat

Built on upstream **ArcaneChat v2.62.0** (up from v2.59.2). A pure upstream sync — no new fork
features; all 55 customization commits were replayed onto the new release and reconciled. This is a
large upstream jump: 822 commits, and the native core moved with it.

**Fork side**
- The build counter restarts at **+001** for the new upstream release, as the versioning scheme
  requires: `2.62.0+001`, versionCode `300075501`.
- Upstream left the per-ABI versionCode block alone for the first sync in three releases, so the
  override needed no re-porting; the APK still carries exactly the `defaultConfig` code.
- The contact's email row and the name long-press copy were re-established on the reworked profile
  screen: upstream deleted the whole small-text-item family they were nested in, so they now stand
  on their own.
- Scrubbed `rebrand.sh` output that had been committed by accident into `values/strings.xml` on
  2026-09-04. Those 32 strings are back to upstream's text; the rebranding is re-applied at build
  time as it always was, and `app_name` is once again the only upstream string the base file
  overrides.

### Upstream ArcaneChat v2.59.2 – v2.62.0

- **Your messages stop depending on one relay.** New profiles are onboarded on several randomly
  chosen relays instead of the hardcoded one, and sending picks a relay at random and retries
  others when one fails — so a relay going down no longer stops your mail. The manual "used for
  sending" main-relay setting is gone with it.
- **Sent images look sharper** — the encoder keeps more quality.
- **A video can be cancelled while it is still compressing**, instead of having to wait out a
  re-encode you no longer want. The file-size limit is applied as-is and re-checked after encoding.
- **An invitation link pasted into the "New Chat" search bar is offered as a link**, rather than
  searched for as text.
- **A group message that reached some members no longer shows the error sign** — partial delivery
  is not a failure.
- **The profile screen drops the verification icon and "Introduced By"** — end-to-end encryption is
  unconditional now, so neither said anything any more. In their place, a contact who has not been
  seen for a long time shows a freshness hint, in the contact list, the group-member list and the
  1:1 chat subtitle.
- **The conversation list talks to screen readers properly** — each row announces its unread, muted
  and delivery state.
- **Calls ask for the new local-network permission** on Android 17 before connecting.
- Notifications stay quiet for a blocked contact's reactions and missed calls.
- **New language: Belarusian.** Targets **Android 17 (SDK 37)**, and updates to **core 2.62.0**.

## 2.59.2+001 — 2026-09-05

### 白い熊 ArcaneChat

Built on upstream **ArcaneChat v2.59.2** (up from v2.59.1). A pure upstream sync — no new fork
features; all 53 customization commits were replayed onto the new release and reconciled.

**Fork side**
- The build counter restarts at **+001** for the new upstream release, as the versioning scheme
  requires: `2.59.2+001`, versionCode `300075401`.
- Upstream rewrote the block our per-ABI versionCode override lives in for the second release
  running, this time folding the APK file name into it. The override stays disabled — the APK still
  carries exactly the `defaultConfig` code — and the built file now names its ABI.

### Upstream ArcaneChat v2.59.1 – v2.59.2

- **A playback-speed button on voice messages** — tap to speed up a long voice message instead of
  waiting it out.
- **Audio messages now carry their own footer inside the bubble** — timestamp and delivery status
  sit with the player rather than below it, in the right colour for incoming and outgoing.
- **Mini-apps open and reopen without the random long stall**, and each one now shows its own name
  in the recent-apps switcher instead of a blank card.
- **A crashed mini-app renderer no longer takes the app down** — WebRTC is blocked per renderer
  rather than per app, and a renderer that dies closes only its own window.
- **Scanning a channel invite while creating a new profile works** — the QR is honoured instead of
  being dropped on the way through onboarding.
- Fixed the type check on WebXDC realtime data, and refreshed the build against **compileSdk 37**
  with newer AndroidX, Glide and Gradle plugin versions.

## 2.59.1+003 — 2026-09-04

### 白い熊 ArcaneChat

Backup automation, rebuilt around the case that actually matters: **putting this app back on a
phone that has just been wiped.**

**Backups now work out of the box**
- The **automation export switch ships ON**, and the authorization token is now **optional and off
  by default**. A pasted secret cannot survive a wipe, so a gate that only works once the phone is
  already set up was no gate for setting the phone up. You can still switch the token on if you
  would rather a caller had to present one — and it is shown only when it is actually being asked
  for, instead of sitting under an off switch inviting you to paste it somewhere it does nothing.
- A token sent by a companion that no longer needs to send one is **ignored rather than refused**,
  so a batch configured months ago does not half-fail for no visible reason.

**Backed up *with its data*, and restored**
- A second, **identified** door lets a companion app pull this app's whole state and put it back.
  It does not trust a name: it checks the caller's **exact package**, cross-checks the uid the
  kernel reports, and **pins the caller's signing certificate** — because on a wiped phone any
  package not yet installed is a name anyone could take.
- The backup travels through a **file descriptor the caller opens**, never a path, so it lands
  inside the companion's own encrypted and checksummed archive rather than beside it in plaintext.
- **Restores are accepted only through that door**, never by broadcast — an import overwrites
  everything, and no app on the phone should be able to trigger that.

**Two fixes that protect a restore you would otherwise have trusted**
- **A restore could report success over data that never reached disk.** Settings were written
  asynchronously, and the companion force-stops this app the moment it hears "done" — precisely so
  a running app cannot undo the restore at shutdown. That same stop killed the write still in
  flight, so the kill protecting the import was truncating it. Settings are now committed before
  the restore reports success.
- **A big backup could be declared dead while it was working.** A batch gives up on an app that
  goes quiet for two minutes, and exporting a whole chat profile is one long silent step — so a
  large profile could be failed mid-backup. Progress now keeps reporting through a long step, on
  both the batch export and the new door.

## 2.59.1+001 — 2026-08-26

### 白い熊 ArcaneChat

Built on upstream **ArcaneChat v2.59.1** (up from v2.58.1). A pure upstream sync — no new fork
features; all 49 customization commits were replayed onto the new release and reconciled.

**Build system**
- Upstream jumped to **AGP 9.3.1 and Gradle 9.5.0**. Nothing changes for the app, but the fork's
  disabled per-ABI `versionCode` override had to move to the new `androidComponents` API; the
  shipped APK carries `300075301` exactly as designed.
- Two long-standing fork patches became redundant: upstream adopted the `buildConfig` build-feature
  fix verbatim, and removed the obsolete Jetifier, RenderScript, AIDL and legacy-support
  dependencies on its own.

**Fork reconciliation**
- Galician was the only locale to conflict, and only because upstream retranslated the string next
  to ours — the fork label is kept, upstream's better translation is taken.
- The call screen's fork styling was untouched this round: upstream's call work landed in the
  coordinator, not in the activity the fork restyles.

### Upstream ArcaneChat v2.58.1 – v2.59.1

- **Call crashes fixed** — null-pointer and other exceptions that could kill the app while placing
  a call are gone; the call coordinator was substantially reworked.
- **Read messages sync across your devices even with "Read Receipts" turned off** — the core now
  sends read markers to your own devices regardless of that setting.
- Group and channel events phrased about *you* now read naturally ("You were added by …",
  "You were removed.") instead of naming you in the third person, and the join prompt works for
  channels as well as groups.
- A self-updater for installs that come from neither Google Play nor F-Droid. **It does nothing in
  this build** — it is gated on the `gplay` flavor and the fork ships `foss`, so it can never offer
  official ArcaneChat over your install.
- Fixed the second-device QR registration layout; tidied the QR, welcome, transport and progress
  screens.
- Native core 2.58.0 → **2.59.0** (hidden headers removed, old broadcast-list info messages no
  longer created, filtered reactions demoted from error to info in the device chat), plus a
  refreshed translation set.

## 2.58.1+001 — 2026-08-12

### 白い熊 ArcaneChat

Built on upstream **ArcaneChat v2.58.1** (up from v2.56.0). A pure upstream sync — no new fork
features; the whole customization stack was replayed onto the new release and reconciled.

**Fork reconciliation**
- Upstream restyled its dark-mode self-bubbles (`gray70` fill, `light_pink` timestamps). Ours are
  kept: the bubble fill stays `@color/white` — the identity `MULTIPLY` tint the bubble drawable
  depends on — and the timestamps stay `#FFFF00`.
- The unread-badge change was merged rather than overridden: upstream's human-readable count text
  now renders in our luminance-picked colour, so large counts stay black-on-yellow.
- Hebrew joined upstream, so `values-he` gets the fork label — the launcher would otherwise read
  "Delta Chat" under a Hebrew system locale.
**New versioning scheme**

- The build counter now **always restarts at `+001`** for a new upstream release. Previously the
  fork's `versionCode` was `upstreamCode + N`, which gave exactly one slot per upstream release —
  upstream's code moved by 2 across two releases while 16 builds were made — so each sync had to
  start the counter wherever the code stayed monotonic (`+4`, `+6`, `+015`) instead of at 1.
- `versionCode` is now `(upstreamCode − 27000000) × 100 + N`, giving 99 build slots per upstream
  release. The subtraction strips the constant prefix upstream's code carries, because Android's
  `versionCode` is a signed 32-bit int and a plain `× 100` would exceed it.
- The per-ABI `× 10 + abi` multiplier is disabled: it exists for multi-APK store listings, and this
  fork ships a single `arm64-v8a` APK, so it only cost a digit of headroom.
- This release is `300075101`, comfortably above the `300007652` that 2.56.0+016 carried, so it
  still installs as an upgrade.

### Upstream ArcaneChat v2.56.0 – v2.58.1

- **Reactions in channels**, with a reworked reactions-details overview, and channel owners can
  mute their own channel.
- **Four call fixes**: the mic stays active when the screen goes off on Android 14+, a call now
  renegotiates on a network change instead of dropping, calls support multiple profiles properly,
  and stray leave hints no longer dismiss the incoming-call prompt.
- Images can be picked without granting storage permission; video playback is truly fullscreen;
  videos are re-encoded correctly when sent from the file picker or in bulk; audio recording
  requests and respects audio focus.
- Search mode survives an incoming message instead of collapsing.
- Big unread counts are rendered human-readably instead of overflowing the badge.
- Relay handling reworked — up to 5 relays, the sending relay is a per-device setting, phased-out
  relays are shown as such, and connectivity counts as up if any one relay is connected.
- Native core 2.56 → **2.58.0**, plus reduced traffic (fewer keys on group chats, leaner read
  receipts) and a refreshed translation set including **Hebrew**.

## 2.56.0+016 — 2026-08-11

### 白い熊 ArcaneChat

Built on upstream **ArcaneChat v2.56.0**. The call screen, which had stayed stock, joins the rest of
the app.

**In-call controls**
- Mute, camera, speaker and switch-camera are now black discs with a 2 dp accent border and an
  accent-tinted glyph, replacing stock's gray `#6B6B6B` circles with white icons.
- They follow the **accent preset** like every other surface. `CallActivity` extends
  `AppCompatActivity` directly, so `DynamicTheme` never ran for it and `?attr/colorAccent` resolved
  to the Material3 default; the accent overlay is now applied in `onCreate` before the layout is
  inflated.
- The hang-up button is deliberately unchanged — still the red FAB with a white glyph.

**Speaker button is a toggle**
- A tap flips **speaker ⇄ earpiece** directly instead of opening the audio-device picker. Anything
  that is not the speaker counts as "not on speaker", so the first tap always lands on the speaker
  and the next one back on the earpiece.
- The full device picker moved to a **long press**, so bluetooth and wired headsets stay reachable.

**Incoming-call screen**
- The Audio / Video answer-mode chips are black with an accent border and label; the chosen one
  fills **solid accent with a black label** — a two-state fill rather than a translucent tint, which
  would read olive against black.
- The caller's avatar card gained an accent ring and a black background.
- Answer and Decline keep their **green and red** — accept and reject should not need a second look.

**Packaging**
- First release under the family-wide **three-digit build counter** (`+016`, not `+16`), so
  filenames and tags sort in build order. Earlier tags stay unpadded and are never renamed.

## 2.56.0+14 — 2026-07-31

### 白い熊 ArcaneChat

Built on upstream **ArcaneChat v2.56.0**. Two additions to the 保存復元 automation contract this app
answers for the companion backup app.

- **Every export category now states its own default** — the `LIST_CATEGORIES` reply carries a
  fourth positional field (`on`/`off`) per item, so the companion's picker reflects this app's
  answer instead of guessing. Every category here is `on`; account sub-options inherit their
  parent's flag, and the in-app picker is seeded from the same field.
- **`CANCEL_EXPORT`** — a running export can be stopped from outside. It unwinds at the next safe
  boundary (between categories, between accounts, between buffer chunks of a streaming account
  backup), deletes its partial file, and answers `ERROR:cancelled`. Fire-and-forget, and a silent
  no-op when nothing is running.

## 2.56.0+13 — 2026-07-29

### 白い熊 ArcaneChat

Built on upstream **ArcaneChat v2.56.0**.

- **Configurable delivery ticks** — one shared size (6–48 dp) for chat bubbles and the chat list,
  plus an independent colour and glyph per state: Sending, Sent, Received, Failed, and an optional
  group-only "received by all" rung. Nine vector glyphs (single/double/triple tick, clock, dot,
  tick-in-circle, up arrow, exclamation, hidden), each previewed at the real size and colour through
  the very code that draws it beside a message.
- **Pure `#000000` / `#FFFF00` across the dark theme** — toolbars, dialogs, the compose bar, date
  pills and the scroll-to-bottom button lost their near-black `#111111`, and the leftover ambers and
  grays (unread badge, incoming timestamps, quote text, connecting dot) went to pure yellow.
- **The teal dialog accent is fixed app-wide** — `Theme.AppCompat.Dialog.Alert` redefines
  `colorAccent` to Material teal, so every `AlertDialog` in the app drew a teal border. The dialog
  theme is now pinned per accent preset, declaratively, with no per-call-site code.

## 2.56.0+10 — 2026-07-25

### 白い熊 ArcaneChat

Built on upstream **ArcaneChat v2.56.0**.

- **Headless token-gated automation export** — a companion app can back this one up as part of a
  whole-device batch: `LIST_CATEGORIES` reports what can be exported (with each configured account
  offered separately), `EXPORT_STATE` runs the same category zip with no Activity and replies with
  the absolute path, byte count and human size. Progress is reported in real counts, never a
  percentage.
- The switch is **off** until turned on, and the shared token lives in its own device-local store
  that the export engine never reads, so it can never travel inside a backup.
- **Family backup-name grammar** — `shiroikuma-arcanechat_<yyyy-MM-dd_HH-mm-ss>.zip`, so every
  sister app's backups sort uniformly in one directory.

## 2.56.0+9 — 2026-07-24

### 白い熊 ArcaneChat

Built on upstream **ArcaneChat v2.56.0**.

- **Accounts in Export / Import** — a new first category embeds one core backup per configured
  account (profiles, chats, messages) in the same zip. Import restores each into a fresh account
  and skips addresses already on the device; existing accounts are never touched.
- The export engine became **streaming** (backups are too large to hold in memory), and the
  Export/Import dialogs now end in a success dialog that closes the whole chain.

## 2.56.0+6 — 2026-07-24

### 白い熊 ArcaneChat

**Rebased onto upstream ArcaneChat v2.56.0** (from v2.53.0). Upstream's multi-file-attach rework
removed `AttachButtonLongClickListener`, so the fork's attach buttons are click-only now. No fork
features changed.

## 2.53.0+8 — 2026-07-24

### 白い熊 ArcaneChat

Built on upstream **ArcaneChat v2.53.0**.

- **Export / Import of every setting** — a zip of per-category JSON (UI customizations, protected
  contacts, all app settings) written to a folder of your choice; import merges per key and never
  wipes, so exports travel across installs and versions.
- **The 白い熊 ArcaneChat UI page restyled** to the kxkb spec: accent section headers with
  text-width underlines, indented subgroups, tight rows, colour swatches on the right.
- **Chat-list toolbar accented** — title, subtitle and every menu icon; a **long press on the ⋮
  button** opens the UI page directly.

## 2.53.0+5 — 2026-07-02

### 白い熊 ArcaneChat

The first published fork release, built on upstream **ArcaneChat v2.53.0**. Everything the fork adds
to stock, as of that build:

**Identity & packaging**
- App id `shiroikuma.arcanechat` on the foss flavor, label 白い熊 ArcaneChat in every locale, so it
  installs side-by-side with official ArcaneChat.
- Launcher icon redrawn in the fork palette: a yellow-outlined Arcane leaf, black interior, black
  background — adaptive vector plus regenerated legacy rasters.
- `+N` build versioning adopted, and the build's Gradle/AGP/manifest warnings fixed at the source.

**Theming**
- A yellow-on-black palette across the dark theme: message text, bubbles, chat list, popup and
  overflow menus, dialogs, the compose bar and document chips.
- **Per-surface configurable colours** — message text, bubble fill and bubble border each split into
  incoming and outgoing, plus conversation background, chat-list title / preview / date, and the
  new-chat button, all picked with a live RGB/hex picker.
- **Per-category configurable fonts** — independent family, weight and size for chat messages, the
  conversation title, chat-list titles / previews / dates and the whole Settings UI; any `.ttf` or
  `.otf` file on storage can be picked and is referenced in place, sizes up to 300 sp.
- **Eight accent presets** (yellow, white, cyan, green, orange, red, magenta, blue) driving ripples,
  controls, dialogs and popup menus together.
- **Six chat-list row styles** — cards, filled cards, accent bar, dividers, inset dividers, plain.
- All of it consolidated onto one **白い熊 ArcaneChat UI** page, reachable from the chat-list
  overflow menu and from Settings, with a reset-to-defaults.

**Features**
- **Protected contacts** — a local broadcast channel lets a companion app mark contacts as
  protected; their messages post a content-free notification (no sender, no text, secret on the
  lockscreen) that still fires, carrying a marker extra so companion alerting keeps working.
- **Profile copy conveniences** — the contact profile shows the email address (tap to copy), and a
  long press on the name offers the real contact name, the nickname and the address.
- **In-app language picker** — switch the app language without touching the system locale.

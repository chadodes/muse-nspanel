# Muse NSPanel

A push-to-talk [Muse](https://muse.ai) agent for the **Sonoff NSPanel Pro**
(model NSPanel86PB, the 86 version: Rockchip PX30, Android 8.1, 480×480
touchscreen, dual mics, 1 W speaker). Hold the character on screen, speak,
release — Muse replies in text on screen and out loud through the panel
speaker.

This is a fork/backport of [cameronapak/muse-r1](https://github.com/cameronapak/muse-r1)
(a Muse gadget client for the Rabbit r1, MIT licensed — see `LICENSE`),
retargeted from the r1's Android 14 to the NSPanel Pro's Android 8.1
(minSdk 27). The pairing/transport core (BLE pairing bootstrap, then a Noise
session over Wi-Fi) comes from upstream; the NSPanel-specific fixes and
preparation steps below are this fork's.

> **Status:** working on real hardware as of v0.1.6 (Dec 2026) — paired,
> push-to-talk, spoken replies, autostart on boot. Early days; expect rough
> edges. Gadget replies from Muse are **text-only**: no server voice and no
> images arrive on this channel, so speech is local text-to-speech and the
> screen shows text.

## Preparing an NSPanel Pro

The NSPanel Pro is a completely different piece of hardware from the r1, with
different preparation steps. In particular, **do not enable eWeLink developer
mode** — on 4.x firmware it isn't needed for installing apps, and enabling it
permanently ends official OTA firmware updates.

1. **Update firmware first.** Let the panel update to the latest 4.x firmware
   (4.11 at time of writing). On 4.x, apps can be installed directly — no
   developer mode, no ADB.
2. **Install F-Droid** using the panel's built-in app-install path, then from
   F-Droid install **LocalSend**. LocalSend is how you get the APK (and later
   the token file) onto the panel from your computer.
3. **Build the APK** (below) or use a release build, LocalSend it to the
   panel, and install it. You'll need to grant the per-app "Install unknown
   apps" permission once. Updates signed with the same key install over the
   top and preserve pairing.
4. **Turn Bluetooth ON** in the panel's Android settings. Panels often ship
   with it off, and pairing can't start with the radio off. Grant the app the
   **Microphone** permission. (There is no Location permission to grant —
   Android 8.1 doesn't gate BLE advertising on it.)
5. **Import your SDK token.** Get a token from
   [gadgets.muse.ai](https://gadgets.muse.ai) → Account → SDK tokens. Save
   the token **alone** in a plain text file (e.g. `token.txt`) on your
   computer, LocalSend it to the panel, open Muse NSPanel, and tap
   **Import token file**. The token is stored encrypted on-device
   (Android Keystore AES-GCM); it is never displayed or logged. **Delete
   `token.txt` from both the panel and your computer afterwards. Never commit
   a token to a repo or paste it into chat.**
6. **Pair.** On the panel, long-press the empty background → **Pair with
   Muse**. On your phone, open the Muse app → Settings → Devices → add a
   gadget, pick the `MuseGadget…` name the panel shows, and choose your
   current Wi-Fi network. The pairing window is about two minutes; if it
   expires, just start pairing again. Bluetooth is only the credential
   bootstrap — voice then travels over Wi-Fi.

### Known gotchas (all hit on real hardware)

- **BLE advertising works despite the support flag.** The PX30 reports
  `isMultipleAdvertisementSupported = false`, but a single BLE advertisement
  works fine, and pairing only needs one. This fork tries advertising instead
  of trusting the flag.
- **Android 12+ Bluetooth permissions don't exist on 8.1.**
  `BLUETOOTH_CONNECT` / `BLUETOOTH_ADVERTISE` runtime requests silently
  auto-deny on Android 8.1 and pairing appears to do nothing. This fork only
  requests them on API 31+; the legacy install-time Bluetooth permissions
  cover 8.1.
- **"MICROPHONE ERROR"** usually means another app holds the mic — Android 8.1
  allows one recorder at a time. The Home Assistant companion app's wake-word
  detection ("Hey Jarvis") does exactly this. Disable wake-word detection or
  remove the HA app, then retry.
- **Spoken replies sound rough out of the box.** That's Pico TTS, the built-in
  engine. Install **RHVoice** from F-Droid plus an English voice (BDL or SLT),
  then set it as the preferred engine under **Accessibility →
  Text-to-speech output** (on this firmware it lives under Accessibility, not
  Language & input). Force-stop and reopen Muse NSPanel afterwards — the app
  binds to the system TTS engine at startup.
- **Reboot lands on the eWeLink home screen.** v0.1.6+ autostarts on boot
  (toggle in the long-press menu). The chevron on the screen edge is the
  firmware's gesture back to the eWeLink home screen from any app.
- **Signing key changes require one uninstall.** If you switch to a build
  signed with a different key, Android refuses the update ("App not
  installed") — uninstall the old app once, then install. Pairing/token are
  lost on uninstall, so re-import and re-pair.

## Building

Standard Android/Gradle project. minSdk 27, targetSdk 34, package
`ca.opus.musedeskpanel` (change this if you fork it for yourself — and use
your own signing key; never commit a keystore). The app shows its version
number in the bottom-right corner of the main screen; release APKs are named
`muse-deskpanel-v<version>.apk`.

Only dependencies are Kotlin coroutines and OkHttp; the Noise protocol crypto
is vendored pure Java (Southern Storm, see source headers).

## Credits and license

Original muse-r1 by Cameron Pak, MIT licensed — see `LICENSE`, which is kept
intact. The upstream character illustration was **not** covered by that
license, so it has been removed; the on-screen character and launcher icon
here are original, drawn from basic shapes. Upstream r1-specific docs
(including `docs/setup.md`, whose provisioning method doesn't apply to this
hardware) have been removed and replaced by the preparation steps above.

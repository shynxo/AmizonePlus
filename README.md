<p align="center"><img src="docs/media/banner.png" alt="Amizone+: your classes, attendance, results and files in one quick Android app" width="100%"></p>

<p align="center">
  <a href="../../releases/latest"><img src="https://img.shields.io/github/v/release/shynxo/AmizonePlus?style=for-the-badge&label=Download&color=F7C54A&labelColor=161617" alt="Download the latest version"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-8FDCAA?style=for-the-badge&labelColor=161617" alt="Android 8.0 or newer">
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-8C90F7?style=for-the-badge&labelColor=161617" alt="Kotlin and Jetpack Compose">
</p>

Amizone+ is a faster, friendlier Android app for Amity's **Amizone** student portal. Sign in once and it keeps your timetable, attendance, exams, results and study material up to date.

> **Unofficial.** Not affiliated with Amity University. Your login is encrypted on your phone (Android Keystore) and only ever sent to Amizone itself.

## The first minute

<p align="center"><img src="docs/media/onboarding.png" alt="The six welcome screens: Amizone, but nice to use; your day on one clock; know what you can miss; files, exams and results; and some company; your login stays yours" width="100%"></p>

## What's inside

<p align="center">
  <img src="docs/media/attendance.png" alt="Attendance at a glance: every day of the last few weeks against your target" width="49%">
  <img src="docs/media/schedule.png" alt="Your day on one clock: what's on now, what's next and which room" width="49%">
  <img src="docs/media/subjects.png" alt="Know what you can miss: classes you can skip or need to attend, per subject" width="49%">
  <img src="docs/media/results.png" alt="Every semester's results: SGPA, credits, grades and CGPA" width="49%">
  <img src="docs/media/timeline.png" alt="The day, class by class, with a live bar" width="49%">
  <img src="docs/media/clash.png" alt="A warning when two classes land in the same slot" width="49%">
  <img src="docs/media/badges.png" alt="24 badges to earn" width="49%">
  <img src="docs/media/pets-studio.png" alt="Pets that live in the app, with coats and outfits" width="49%">
</p>

<sub>Screenshots use a made-up student and made-up classes.</sub>

- **Attendance planning.** Set a target from 75% to 95% and see how many classes you can skip, or how many you need. The semester plan uses 15 × (L + T + P) from the Programme Structure.
- **Study material.** Your LMS courses, arranged the way teachers uploaded them, plus subject search on [Nexacad](https://nexacad.pages.dev/). PDFs and slides open in the app. Nexacad is its own project, and its material opens from its own site.
- **Reminders** before classes and exams, and an alert when attendance drops too low.
- **The rest of Amizone** (feedback, OD, fees, Wi-Fi and more) in one quick menu.
- **Every screen size**, from small phones to tablets and foldables, in light and dark.

## Meet the locals

<p align="center"><img src="docs/media/pets.svg" alt="A parade of pixel cats and dogs walking past" width="100%"></p>

A cat and a dog live in the app, with eight dog breeds to choose from. Tap them, pick them up, throw them, carry them between tabs, or dress them for graduation. If you'd rather study alone, each one can be switched off.

## Install

1. Download the latest `.apk` from **[Releases](../../releases/latest)**.
2. Open it on your phone, and allow "install unknown apps" when asked.
3. Sign in with your Amizone account.

After that, the app tells you when an update is out and installs it in two taps.

## Under the hood

Native Kotlin and Jetpack Compose, with no server in between: the app reads Amizone directly from your phone. The pets are drawn in code too; their source is in [`tools/pets`](tools/pets). [GUIDE.md](GUIDE.md) explains how the project is laid out.

Fonts are [Barlow Condensed](FONTS-OFL-Barlow.txt) and [DM Sans](FONTS-OFL-DMSans.txt), both under the SIL Open Font License.

## Licence

© 2026 Shynxo. All rights reserved. You're welcome to read the code and use the official app, but please don't copy, reuse or republish any of it without written permission. The full terms are in [LICENSE](LICENSE); to ask, [open an issue](../../issues).

---

<p align="center">Designed and put together by <b>Shynxo</b> ✦</p>

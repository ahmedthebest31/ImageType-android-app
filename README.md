# 🖼️ ImageType | Accessible Editor

> **Blind-First** image editing — add custom text to images with full screen-reader accessibility.

<div align="center">
  <a href="https://play.google.com/store/apps/details?id=com.ahmedsamy.imagetype">
    <img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" alt="Get it on Google Play" height="60">
  </a>
  &nbsp;&nbsp;
  <a href="https://apt.izzysoft.de/fdroid/index/apk/com.ahmedsamy.imagetype">
    <img src="https://gitlab.com/IzzyOnDroid/repo/-/raw/master/assets/IzzyOnDroid.png" alt="Get it on IzzyOnDroid" height="60">
  </a>
</div>

<p align="center">
  <a href="https://ahmedthebest31.github.io/ImageType/">🌐 Official Website</a>
  &nbsp;•&nbsp;
  <a href="https://github.com/ahmedthebest31/ImageType-android-app">📱 Android Source Code</a>
  &nbsp;•&nbsp;
  <a href="https://github.com/ahmedthebest31/ImageType-android-app/releases/latest">📦 Latest APK</a>
</p>

---

## 📖 Overview

Looking for a fast, easy, and fully accessible way to add text to your images? **ImageType** is your ultimate solution, built on a groundbreaking "Blind-First" philosophy. The interface is clean, simple, and intuitive — equally suitable for blind users relying on TalkBack and sighted users who prefer a straightforward, distraction-free experience. ImageType is fully offline, requires minimal permissions, collects no data, and uses zero AI — every operation relies on deterministic computational algorithms, from binary search font sizing to precise coordinate-based rendering.

> 💻 **ImageType is also available on Desktop!** Download the Windows, macOS, or Linux version from the [official website](https://ahmedthebest31.github.io/ImageType/) or visit the [desktop repository](https://github.com/ahmedthebest31/ImageType).

---

## ✨ Features

### ♿ Accessibility
- **Blind-First & 100% Screen-Reader Accessible** — Every element has a proper content description, role, and state. Checkboxes announce "On/Off". Sliders announce their value. Zoom controls have audible buttons. All interactive elements are accessible via TalkBack.
- **Announcements** — A render that fails, and a render that finishes while you are on the Preview tab, are both announced, so nothing changes silently.
- **Animated Tab Transitions** — Smooth scale+fade transitions with accessibility semantics.
- **Multilingual App Interface** — Navigate comfortably in **Arabic**, **English**, **French**, **Italian**, **Spanish**, **German**, and **Turkish**.

### 🌍 Text & Typography
- **Complex Multilingual Text & Emojis** — Type in any global language! Flawlessly mix complex **Right-to-Left (RTL)** languages like Arabic with English on the exact same image, plus full support for all **Emojis**.
- **Smart Font System** — Eight fonts ship inside the app: Cairo, Amiri, Noto Sans Arabic, Open Sans, Montserrat, Lato, Oswald and Raleway, plus the device's own font if you prefer it. Nothing is downloaded, so every font works with no connection. If you pick a Latin-only font and type in Arabic, the app switches that text to **Amiri** and tells you it did. Fonts are licensed under the SIL Open Font License; see `app/src/main/assets/fonts/NOTICE.md`.
- **Auto Fit Text (Binary Search Sizing)** — Just check the **"Fit Text"** box, and our smart algorithm instantly calculates the absolute maximum font size to fit your text perfectly within the image boundaries. ⚡

### 🎨 Customization
- **Limitless Text Customization** — Control text position (9 absolute anchors), size, font styles (**Bold, Italic**), and choose from a massive palette of text and background colors.
- **Adaptive Text Shadow** — Ensure your text is always readable. The app automatically applies a high-contrast shadow or outline based on your selected text color for visibility against any background.

### 🖼️ Canvas & Backgrounds
- **Multiple Canvas Sizes** — Generate **Standard HD**, **Square (1:1)**, **Portrait / Reels (9:16)**, or load any custom background image directly from your gallery using the secure **Android Photo Picker**.

### 📂 Productivity
- **Save & Load Templates** — Save your favorite typography setups as custom templates and load them instantly for your next design.
- **Quick Share Integration** — Receive text directly from other apps (like WhatsApp) via the **Share menu**, and share your final generated image instantly without cluttering your gallery. 🔄

---

## 🔒 Privacy & Permissions

- ✅ **No network, and no permissions on modern Android** — the app has no internet permission and never connects; every font is bundled, and background images come from the secure Android Photo Picker. On Android 10 and newer it asks for no permissions at all. On Android 7 to 9 it asks for storage permission only when you save an image to the gallery, explains why first, and offers to share the image if you refuse.
- ✅ **No Data Collection** — ImageType collects nothing. No telemetry, no analytics, no crash reports, no personal information — zero.
- ✅ **Fully offline** — The app never opens a network connection. No tracking, no ads, no remote servers, and your images and text never leave your device.
- ✅ **Zero AI** — ImageType relies entirely on deterministic computational algorithms — binary search for font sizing, coordinate math for positioning, and direct pixel manipulation for rendering. No neural networks, no cloud processing, no machine learning. Every operation is predictable, transparent, and instant.
- ✅ **100% Free, ad-free & open-source** — Fully transparent. No hidden agendas. No premium features — everything is free and always will be.
- ✅ **GPLv3 Licensed** — Compatible with **F-Droid** and **IzzyOnDroid** repositories. No proprietary dependencies or tracking SDKs.

---

## 💡 Perfect For

- ✉️ **Greeting Cards** — Design elegant cards for holidays and occasions.
- 📱 **Social Media Posts** — Craft engaging posts, promotional ads, and quotes for Facebook, Instagram, and X.
- 📖 **Stories & Statuses** — Create beautiful WhatsApp, Facebook, or Instagram stories and statuses.
- 🕌 **Quranic Verses & Poetry** — Add Arabic text, verses, or poetry to custom backgrounds with perfect RTL rendering.
- 🎬 **Video Thumbnails** — Produce rapid thumbnail text overlays for YouTube Shorts and Instagram Reels.

---

## 📲 Download

**ImageType is proudly available on [IzzyOnDroid](https://apt.izzysoft.de/fdroid/index/apk/com.ahmedsamy.imagetype)** — the trusted F-Droid alternative repository — and on Google Play.

| Source | Link |
|--------|------|
| ![Google Play](https://img.shields.io/badge/Google_Play-414141?logo=google-play&logoColor=white) | [Get it on Google Play](https://play.google.com/store/apps/details?id=com.ahmedsamy.imagetype) |
| ![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-00B4B4?logo=fdroid&logoColor=white) | [Get it on IzzyOnDroid](https://apt.izzysoft.de/fdroid/index/apk/com.ahmedsamy.imagetype) |
| ![GitHub](https://img.shields.io/badge/GitHub-181717?logo=github&logoColor=white) | [Latest APK from Releases](https://github.com/ahmedthebest31/ImageType-android-app/releases/latest) |

---

## 🔗 Links

- 🌐 **Website:** [ahmedthebest31.github.io/ImageType](https://ahmedthebest31.github.io/ImageType/)
- 📱 **Android Repo:** [github.com/ahmedthebest31/ImageType-android-app](https://github.com/ahmedthebest31/ImageType-android-app)
- 💻 **Desktop Repo:** [github.com/ahmedthebest31/ImageType](https://github.com/ahmedthebest31/ImageType)

---

## 🤝 Contributing

Your feedback is highly valued! If you have ideas, find bugs, or want to contribute:

- 🐛 **Open an Issue** — Report bugs or suggest features.
- 🔧 **Open a Pull Request** — Submit improvements.

---

## ⚖️ License

**GNU General Public License v3.0 (GPLv3)** — See the [LICENSE](LICENSE) file for details.

This license ensures ImageType remains **free, open-source, and transparent**. It is fully compatible with [F-Droid](https://f-droid.org/) and [IzzyOnDroid](https://apt.izzysoft.de/fdroid/) repositories. You are free to use, modify, and distribute the app under the terms of the GPLv3. No proprietary dependencies, no tracking SDKs, no ads.

---

<p align="center">
  <strong>ImageType</strong> — <em>Turn your words into beautiful graphics with absolute ease and accessibility.</em> ❤️
</p>

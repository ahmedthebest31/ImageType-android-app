# 🖼️ ImageType | Accessible Editor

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
  <a href="https://github.com/ahmedthebest31/ImageType-android-app/releases"><img src="https://img.shields.io/github/downloads/ahmedthebest31/ImageType-android-app/total?label=APK%20downloads" alt="APK downloads"></a>
  &nbsp;
  <a href="https://github.com/ahmedthebest31/ImageType-android-app/releases/latest"><img src="https://img.shields.io/github/v/release/ahmedthebest31/ImageType-android-app?label=latest%20release" alt="Latest release"></a>
</p>

> **Blind-First** image editing: put your own words on a picture, with a screen reader, on a phone, with no connection.

<p align="center">
  <a href="https://ahmedthebest31.github.io/ImageType/">🌐 Official Website</a>
  &nbsp;•&nbsp;
  <a href="https://github.com/ahmedthebest31/ImageType-android-app">📱 Android Source Code</a>
  &nbsp;•&nbsp;
  <a href="https://github.com/ahmedthebest31/ImageType-android-app/releases/latest">📦 Latest APK</a>
</p>

---

## 📖 What ImageType is

ImageType takes a sentence you type and turns it into a finished picture: your text, drawn in the font and colour you chose, over a solid colour, a transparent canvas, or a photo from your gallery. It was built for blind and low-vision people first, which means every control has a name a screen reader can read, every change is announced, and nothing depends on seeing where something is on the screen. It also suits anyone who wants a quick text-on-image without a heavy editor.

It is fully offline. It has no internet permission at all, so it cannot send anything anywhere even if it wanted to. There is no account, no analytics, no advertising, and no AI: the layout and the font sizing are arithmetic, not guesswork.

### How it works

1. **Editor.** Type or paste your text, pick a font, a style, a colour and a position, and choose the canvas and background.
2. **Preview.** The result renders as you work. Zoom in to look closer, or let the app tell you the image is ready.
3. **Save or share.** Write the picture to your gallery, or hand it straight to any app on your phone.

Three tabs, one screen each. Nothing is hidden behind a menu you have to hunt for.

---

## ✨ What it does

### ♿ Built for screen readers first

- Every control has a proper name, role and state. Switches say on or off, sliders say their value, dropdowns say what they hold and that a double tap changes them.
- Each switch is a whole row you can tap, not a small box at the edge, so you do not have to find a target the size of a pea.
- Names stay short and the explanation moves into the accessibility hint, which you can silence in your own screen reader settings if you want less talk. The outline switch, for example, is called Outline, and its hint explains that it draws a thin frame around every letter.
- Changes are announced, not left to be discovered: a finished render, a failed render, a saved or deleted template, text that arrived from another app, and a clipboard with nothing usable in it all say so.
- Error messages stay on screen long enough to be read, and a dialog that needs a decision takes focus when it opens.
- Nothing is conveyed only by colour or by position on the screen.

### 🌍 Text in any language

- Type in any language your phone can type. Mix Arabic and English in the same sentence and each script is drawn correctly, right to left and left to right, on the same picture. Emoji work too.
- **Nine font families ship inside the app:** Cairo, Amiri, Noto Sans Arabic, Reem Kufi, Aref Ruqaa, Lemonada, Open Sans, Montserrat and Oswald, plus the phone's own font if you prefer it. The picker groups them under Arabic fonts and Latin fonts, Arabic first.
- Nothing is downloaded, so the whole picker works in aeroplane mode.
- Cairo and Amiri carry a real 700 weight, so bold text is drawn from the font's own bold file instead of being faked by thickening the regular.
- If you choose a Latin-only font and then type Arabic, the app switches that text to Amiri and tells you it did. If a font cannot be read, it says so instead of quietly drawing something else.
- **Fit text** measures your sentence and shrinks it until the whole thing fits inside the image, so nothing is cut off and no word is broken in the middle.

### 🎨 Shaping the text

- **Outline** draws a thin frame around every letter, following the shape of the letters, so text stays readable over a busy photo.
- **Shadow** draws a soft shadow slightly below and to the right, which adds depth without changing the shape of the letters. It scales with the font size instead of sitting at a fixed size.
- Outline and shadow are separate switches. Turn on either, both, or neither.
- **Nine anchor positions** for the text: the four corners, the four edges and the centre.
- A size slider for when you want to set the size yourself rather than let fit text decide.
- **Regular, Bold, Italic and Bold Italic** styles.
- **23 named colours** for the text and for the background, from plain black and white to emerald green, royal navy, deep burgundy, warm gold and charcoal slate. Every colour name is translated, so it is read in your language rather than in English.

### 🖼️ The canvas

- **Backgrounds:** a solid colour, a transparent canvas for overlaying on something else, or a picture from your gallery chosen through Android's own photo picker, which hands over one image and nothing else.
- **Sizes named after where the picture is going:** Facebook Post, Facebook Story, Instagram Post, Instagram Story/Reels, YouTube Thumbnail, YouTube Shorts, X Post and LinkedIn Post. Each label carries the pixel size that platform asks for, so the number is visible before you make anything.
- The general shapes are there too: Standard, Standard HD, Square, Portrait/Reels, 4:3, 3:4, Ultrawide and Twitter Header.
- **Quality:** 100%, 80% or 60%, if you would rather have a smaller file.

### 📂 Templates

- Save the whole setup, text, font, style, colours, size, background and effects, as a template, and load it again in one tap for the next picture.
- A template keeps the background picture you chose, copied into the app when you save it, so it is still there after the app has been closed and reopened.
- If you save a template with a name you already used, the app asks before replacing anything: Replace, or change the name and keep both.
- Deleting a template asks first, and says which one you are about to lose.
- If a stored template is damaged, the ones that are fine still load, and the app tells you how many it could not read.

### 📤 Saving and sharing

- **Save** writes the picture to your gallery in a folder of its own.
- **Share** sends it straight to any app that accepts an image, without leaving a copy behind.
- Both save and share draw the picture from the text that is on screen at that moment, not from an older render, so what you see is what you get.
- Text shared into ImageType from another app, WhatsApp for example, arrives in the editor and is announced, even if the app was already open.

### ⚙️ Settings

- **Theme:** dark, light, or follow the system.
- **Language:** ten languages, or follow the system. Arabic, English, French, Italian, Spanish, German, Turkish, Portuguese, Russian and Indonesian, all complete, with a build check that fails if a translation goes missing.
- **Haptics:** a short vibration when a setting changes, if you want it.
- **App guide:** the welcome walkthrough, available again at any time.
- **App info:** the version you are running, which is the first thing anyone asks when you report a problem.
- **Support:** the app stays free and ad-free; there are PayPal and InstaPay links if you would like to help it continue.
- A rating prompt, a share prompt and a support prompt appear at sensible moments and can be dismissed for good.

---

## 🔒 Privacy and permissions

- ✅ **No network, and no permissions on modern Android.** The app has no internet permission and never connects. Every font is bundled, and background images come from the secure Android Photo Picker. On Android 10 and newer it asks for no permissions at all. On Android 7 to 9 it asks for storage permission only when you save an image to the gallery, explains why first, and offers to share the image if you refuse.
- ✅ **No Data Collection.** ImageType collects nothing. No telemetry, no analytics, no crash reports, no personal information. Zero.
- ✅ **Fully offline.** The app never opens a network connection. No tracking, no ads, no remote servers, and your images and text never leave your device.
- ✅ **Zero AI.** ImageType relies entirely on deterministic computational algorithms: binary search for font sizing, coordinate math for positioning, and direct pixel manipulation for rendering. No neural networks, no cloud processing, no machine learning. Every operation is predictable, transparent, and instant.
- ✅ **100% Free, ad-free & open-source.** Fully transparent. No hidden agendas. No premium features, everything is free and always will be.
- ✅ **GPLv3 Licensed.** Compatible with **F-Droid** and **IzzyOnDroid** repositories. No proprietary dependencies or tracking SDKs.

---

## 💡 Perfect For

- ✉️ **Greeting Cards.** Design elegant cards for holidays and occasions.
- 📱 **Social Media Posts.** Craft engaging posts, promotional ads, and quotes for Facebook, Instagram, and X.
- 📖 **Stories & Statuses.** Create beautiful WhatsApp, Facebook, or Instagram stories and statuses.
- 🕌 **Quranic Verses & Poetry.** Add Arabic text, verses, or poetry to custom backgrounds with perfect RTL rendering.
- 🎬 **Video Thumbnails.** Produce rapid thumbnail text overlays for YouTube Shorts and Instagram Reels.

---

## 💻 Also on desktop

ImageType is also available on Desktop. Download the Windows, macOS, or Linux version from the [official website](https://ahmedthebest31.github.io/ImageType/) or visit the [desktop repository](https://github.com/ahmedthebest31/ImageType).

---

## 📲 Download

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

Your feedback is highly valued. If you have ideas, find bugs, or want to contribute:

- 🐛 **Open an Issue.** Report bugs or suggest features.
- 🔧 **Open a Pull Request.** Submit improvements.

---

## ⚖️ License

**GNU General Public License v3.0 (GPLv3).** See the [LICENSE](LICENSE) file for details.

This license ensures ImageType remains **free, open-source, and transparent**. It is fully compatible with [F-Droid](https://f-droid.org/) and [IzzyOnDroid](https://apt.izzysoft.de/fdroid/) repositories. You are free to use, modify, and distribute the app under the terms of the GPLv3. No proprietary dependencies, no tracking SDKs, no ads.

---

<p align="center">
  <strong>ImageType</strong>: <em>Turn your words into beautiful graphics with absolute ease and accessibility.</em> ❤️
</p>

# Privacy Policy for ImageType

**Effective Date:** June 1, 2026

Thank you for choosing ImageType. This Privacy Policy explains how we handle your information when you use our Android application.

## 1. Data Collection and Usage
**We do not collect, store, or transmit any personal data.** ImageType operates 100% locally on your device. All image processing, text rendering, and file saving happen directly on your smartphone. We do not use remote servers to process your images, and we do not track your usage.

## 2. Device Permissions
ImageType asks for no permissions at all on Android 10 and newer.
* **Internet:** the app does not have the internet permission and never opens a network connection. Every font is bundled inside the app, so nothing is downloaded, ever.
* **Photo Picker:** background images are chosen through the secure Android Photo Picker. The app reads only the specific images you pick, and asks for no storage access to do it.
* **Saving Images:** on Android 7 to 9, saving to your gallery needs `WRITE_EXTERNAL_STORAGE`. The app declares it for those versions only (`maxSdkVersion="28"`) and asks for it at the moment you press save, after explaining why. If you refuse, the image is not saved and the app offers to share it instead. On Android 10 and newer the app saves through MediaStore and asks for nothing.

## 3. Third-Party Services and Analytics
ImageType does not integrate any third-party analytics trackers, crash reporting tools, or advertising SDKs. The app is completely ad-free and tracking-free.

## 4. Open Source Transparency
ImageType is a fully open-source project. You can inspect the complete source code to verify our privacy practices. 
GitHub Repository: https://github.com/ahmedthebest31/ImageType-android-app

## 5. Changes to This Privacy Policy
We may update our Privacy Policy from time to time. Since the app does not collect user data, any changes will likely reflect updates to operating system requirements or new local features. 

## 6. Contact Us
If you have any questions or concerns about this Privacy Policy, please open an issue on our official GitHub repository.
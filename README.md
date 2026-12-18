 <div align="center">

<img width="1920" height="1080" alt="compass_banner" src="https://github.com/user-attachments/assets/c2f7beec-c2d7-41f9-8771-b494e627c302" />

<h1>Compass</h1>

<p>A simple compass for Android, with an inclinometer and level.</p>

<br>

<a href="https://github.com/Earendel-lab/Compass/releases/latest">
  <img src="https://img.shields.io/badge/Download-Latest%20Release-blue?style=for-the-badge&logo=github" alt="Download Latest Release">
</a>

</div>

## Overview

Compass is an Android app for checking direction and measuring angles. It combines a compass, an inclinometer, and a level meter in one straightforward interface.

## Features

- **Compass:** Displays your heading and cardinal direction.
- **True north:** Corrects for magnetic declination using your location.
- **Magnetic north:** Use magnetic north without location access.
- **Inclinometer:** Measure the angle of your device.
- **Level:** Check whether a surface is level.
- **Sensor status:** View sensor accuracy and get calibration guidance.
- **Customization:** Adjust the appearance, theme, and other display settings.
- **Haptic feedback:** Optional vibration when the compass direction changes.
- **Multiple languages:** Interface translations for different languages.

## Download and install

The latest APK is available on the [GitHub Releases page](https://github.com/Earendel-lab/Compass/releases/latest).

1. Open the latest release.
2. Download the APK.
3. Install it on your Android device.

Your device must have the required compass sensor.

## Location permission

Location access is only needed when using **True North**. It allows the app to calculate magnetic declination and correct the compass heading.

Without location access, the compass can still use magnetic north.

## Build from source

You can build the project using Android Studio.

1. Clone this repository:

   ```bash
   git clone https://github.com/Earendel-lab/Compass.git
   ```

2. Open the cloned `Compass` folder in Android Studio.
3. Allow Gradle to sync and install any missing SDK components.
4. Build the app using **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

The project uses the included Gradle wrapper and Android SDK 36.

## Acknowledgements

Compass is based on [Kr0oked Compass](https://github.com/Kr0oked/Compass), originally created by **Phillip Bobek**. Thanks to the original author and contributors for their work.

## License

This project is licensed under the **GNU General Public License v3.0**. See the [LICENSE](LICENSE) file for details.
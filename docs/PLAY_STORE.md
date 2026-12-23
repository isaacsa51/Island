# Play Store submission

Answers for Play Console. Update this file whenever permissions, accessibility use or data handling change.

## Before the first upload

- [ ] Create the upload key at `~/Documents/Island-key.jks` and back it up. The build config already points to it.
- [ ] Test the minified release build on a phone.
- [ ] Publish the website so https://www.sameerasw.com/island/privacy opens, and check the link in **Settings > About**. Keep that page and `PRIVACY.md` the same.
- [ ] Take 2 to 8 phone screenshots, at least 1080 px wide. Four or more is better. Put them in `fastlane/metadata/android/en-US/images/phoneScreenshots`.
- [ ] Record the accessibility video below and upload it as an unlisted YouTube video.
- [ ] Replace the placeholder icon before a public release.

## Tracks

1. **Internal testing** first. It has no requirements, and it's exempt from the data safety form.
2. **Closed testing** next. App setup and the declarations below have to be complete. This is where Google's view on the accessibility use matters.
3. A personal account created after 13 November 2023 needs 12 testers opted in for 14 days in a row before applying for production.

Read the pre-launch report after each upload. Backdrop blur uses a hidden Android API (`ViewRootImpl.createBackgroundBlurDrawable`), so expect a warning or error for it.

## App content

| Declaration | Answer |
| --- | --- |
| Privacy policy | https://www.sameerasw.com/island/privacy |
| Ads | No |
| Sign-in details | No sign-in. All features are available without an account |
| Target audience | 18 and over, or 13 and over. Not directed at children |
| Content rating | Utility. No violence, sexual content, gambling, user-to-user communication or purchases |
| Category | Personalization or Tools |

## Data safety

- Does the app collect or share any of the required user data types? **No.**
- Google counts data as collected only when it leaves the device. Island processes notifications, calendar events, app names and Bluetooth devices on the phone.
- The only network request goes to a Starlink dish on the local network and carries no user data.
- Review this again when Island hands data to Essentials or a provider app, because passing data to another app on the phone counts as sharing.

## Accessibility declaration

**Is it an accessibility tool?** No. `isAccessibilityTool` is `false`.

**Why does the app use the AccessibilityService API?**

> Island shows media, calls, timers, notifications and device status in a small surface around the front camera. This surface has to be drawn over the status bar. Android only allows that with an accessibility overlay, because ordinary app overlays are placed below the status bar.
>
> The service also receives window changes, so Island can tell which app is open and when the screen is fullscreen or the notification shade, volume panel or a chat bubble is open. It uses this to hide or move. If the user turns on fitting around status bar icons, it reads the status bar to find where its icons and clock are.
>
> Island opens the notification shade when the user uses an island control for it. It takes no other action through the API. It does not read typed text, filter keys, take screenshots or perform gestures.

**Does the app collect or share data through the API?** No. Everything is processed on the device and is not stored as a history.

### Video

Record on a clean install, with captions. Scroll slowly so every line of the disclosure can be read.

1. Open Island from the launcher and tap **Get Started**.
2. Show the whole accessibility disclosure.
3. Tap **Not now** to decline. Finish onboarding, and show that Island stays off.
4. Turn on **Enable Island**. The disclosure appears again.
5. Tap **Allow**, then turn on Island in Android's accessibility settings.
6. Go back and show the island over the status bar.
7. Play music, expand and collapse the island, then pull down the notification shade to show it hide.

## Permissions

| Permission | Why |
| --- | --- |
| Notification access | Media, calls, messages, timers, progress and navigation |
| `READ_CALENDAR` | Upcoming events, optional |
| `BLUETOOTH_CONNECT` | Connected devices and battery, optional |
| `ACCESS_LOCAL_NETWORK`, `INTERNET` | Starlink dish status, optional |
| `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | Network changes |
| `WRITE_SETTINGS` | Brightness when sliding on the island, optional |
| `ACCESS_NOTIFICATION_POLICY` | Sound mode when sliding on the island, optional |
| `VIBRATE` | Haptics |

Island doesn't use `QUERY_ALL_PACKAGES`. It finds apps through a launcher query. It has no SMS, call log, contacts or location permission.

## Google's pages

- [AccessibilityService API](https://support.google.com/googleplay/android-developer/answer/10964491)
- [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469)
- [App content](https://support.google.com/googleplay/android-developer/answer/9859455)
- [Preview assets](https://support.google.com/googleplay/android-developer/answer/9866151)
- [Testing requirements](https://support.google.com/googleplay/android-developer/answer/14151465)

# Feather: store submission notes

Everything needed to fill in a Google Play Console listing and to submit to F-Droid. Texts for the listing are in `fastlane/metadata/android/<locale>/` (English `en-US` and Arabic `ar`); F-Droid reads that folder as it is, and the same texts can be pasted into Play. The privacy policy is `store/PRIVACY.md` and must be published at a public address before submitting.

## Before anything else (open items the code cannot settle)
- [ ] **Tips (Google Play Billing).** The app offers three optional tips through Play Billing ("Leave a tip" in the menu). In Play Console: set up a payments profile (check that payouts work in your country), then create three one-time, consumable in-app products with the ids `tip_small`, `tip_medium` and `tip_large` (suggested prices: $0.50, $1 and $2; Play converts them to local currencies, and each country's price can be edited by hand in the product's pricing, for example lower amounts in a country with lower incomes; the app shows whatever price Play returns, so nothing in the app changes; check the minimum price Play allows for each currency, and that $0.50 is accepted), and name them "A seed", "A feather" and "A whole nest". The products can only be created once an app bundle is on a testing track; add licence testers to try a purchase. Call them tips, not donations (the donation exception in Google's Payments policy is for tax-exempt organisations). The menu item is hidden whenever Play cannot offer the products, so sideloaded and F-Droid builds never show it. No external donation link is shipped inside the app (Google's Payments policy does not allow one to a personal donation page); put the GitHub Sponsors link on the repository and the store listing's website.
- [ ] **Exact alarms.** The app declares `SCHEDULE_EXACT_ALARM`. Check the current Play Console declaration for it. If a "core functionality" declaration is required, the honest answer is that reminders at the time chosen by the user are the main feature of a to-do app. Do not switch to `USE_EXACT_ALARM`: it is for alarm clocks and calendars.
- [ ] **Privacy policy address and contact address** in `store/PRIVACY.md`.
- [ ] **App icon and feature graphic.** The launcher icon is now the bird (a code-drawn first identity). `store/graphics/` has the 512x512 icon and the 1024x500 feature graphic as SVG; export them to PNG (see its README). Replace the artwork with a designer's if there is one.
- [ ] **Screenshots** (phone, at least 2 per language): the task list, the quick add sheet with chips, the editor, the repeat dialog, a widget, the settings. Take them in English and in Arabic (right-to-left), light and dark.
- [ ] **Release signing** and a first release build (see `RELEASE.md`).

## Play Console answers
- **Category:** Productivity. **Free**, **no ads**. Contains optional in-app purchases (tips that unlock nothing).
- **Target audience:** 13 and up is fine; the app has no content aimed at children.
- **Content rating questionnaire:** no violence, no user-generated content shared with others, no location, no purchases. Expect "Everyone".
- **Data safety form:** *Does your app collect or share any of the required user data types?* **No.** Data is not collected, not shared, and the app has no network permission. *Is all data encrypted in transit?* Not applicable (no data leaves the device). *Can users request data deletion?* Data is local; uninstalling removes it. Mention in the free-text field that optional exports and backups are saved by the user to files of their choice, and that Android's own backup may copy the app data under the user's system settings.
- **Permissions justification:** notifications (reminders and daily summary), exact alarms (reminders at the chosen minute), boot completed (set reminders again after a restart). No other permission is requested; there is no storage, contacts, location, microphone or network permission.
- **App access:** no login needed.
- **News, health, finance, government features:** none.
- **Languages:** English and Arabic (right-to-left).

## F-Droid
- All dependencies are AndroidX, Dagger/Hilt, kotlinx and Material components under the Apache 2.0 licence; there is no Google Play Services, Firebase or other proprietary library.
- Voice input hands the request to the phone's speech recognizer through a system intent; that is the phone's service, not a library in the app. If the F-Droid maintainers flag it, describe it as an optional feature.
- The metadata folder `fastlane/metadata/android/` has the title, short and full descriptions and the changelog for version code 1. Add a changelog file named after each new `versionCode`.
- Add screenshots under `fastlane/metadata/android/<locale>/images/phoneScreenshots/`.
- A reproducible build needs a fixed JDK and Gradle wrapper (already in the repository) and no signing keys in the repository.

## After release
- Upload the R8 `mapping.txt` of every release to the Play Console (Android vitals) so crash traces are readable.
- Keep the reminder reliability guide's vendor list current; it links to dontkillmyapp.com.
- Watch the first reviews for reminder complaints from OPPO, Xiaomi, Huawei and Samsung phones: they are the likely ones.

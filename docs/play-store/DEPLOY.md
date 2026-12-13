# Publish to Google Play – step by step

This guide takes **My Vehicle Service Book** from this project to the Google Play Store.
Google changes its rules from time to time, so always follow what Play Console shows you if it differs from this guide.

What you need:

- A Google account
- US $25 (one-time Play Console fee)
- A government ID for identity verification
- At least **12 testers** with Gmail addresses (needed for new personal accounts)

---

## Step 1 – Create your upload key (one time only)

The upload key proves that app updates really come from you.

> ⚠️ **Keep the `.jks` file and its password safe** (for example, in Google Drive and a password manager).
> If you lose them, updating the app becomes very hard. **Never put them on GitHub.**

Open **PowerShell** and run:

```powershell
New-Item -ItemType Directory -Force C:\Users\sethu\AndroidDev\keys
```

```powershell
& "C:\Users\sethu\AndroidDev\jdk-17.0.21.1+2\bin\keytool.exe" -genkeypair -v -keystore C:\Users\sethu\AndroidDev\keys\upload-keystore.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

It will ask you for:

1. A **password** (type it twice; nothing shows while you type, which is normal)
2. Your name, organisation, city, state and country code (for example `IN`)
3. Type `yes` to confirm

## Step 2 – Tell the project where the key is

1. In the project folder, copy `keystore.properties.example` and rename the copy to `keystore.properties`.
2. Open `keystore.properties` in Notepad and fill in your password:

```properties
storeFile=C:/Users/sethu/AndroidDev/keys/upload-keystore.jks
storePassword=the password you chose
keyAlias=upload
keyPassword=the same password again
```

`keystore.properties` is already in `.gitignore`, so git will not upload it.

## Step 3 – Build the release bundle (.aab)

```powershell
$env:JAVA_HOME = "C:\Users\sethu\AndroidDev\jdk-17.0.21.1+2"
```

```powershell
cd C:\Users\sethu\Videos\Bike; .\gradlew.bat clean bundleRelease
```

Your upload file is:

```
C:\Users\sethu\Videos\Bike\app\build\outputs\bundle\release\app-release.aab
```

**For every future update:** open `app/build.gradle.kts`, increase `versionCode` by 1 (2, 3, 4 …) and change `versionName` (for example `"1.1"`), then build again. Play rejects a bundle with a `versionCode` it has already seen.

## Step 4 – Create your Play Console account

1. Go to **https://play.google.com/console** and sign in.
2. Choose **Yourself** (personal account).
3. Pay the **US $25** fee.
4. Complete **identity verification** with your ID. This can take a few days.
5. Verify your contact email and phone number.

## Step 5 – Create the app

1. In Play Console, click **Create app**.
2. App name: `My Vehicle Service Book`
3. Default language: English (India) or English (United States)
4. App or game: **App**
5. Free or paid: **Free**. You can't change a free app to paid later.
6. Accept the declarations and click **Create app**.

## Step 6 – Fill in the store listing and app content

Everything you need to copy and paste is in **`docs/play-store/listing.md`**:

- **Main store listing:** name, short description, full description, icon, feature graphic, screenshots
- **App content:** privacy policy, ads, app access, content rating, target audience, data safety

Images are in **`docs/play-store/graphics/`**:

- `app-icon-512.png` → App icon
- `feature-graphic-1024x500.png` → Feature graphic
- Phone screenshots: take 2–8 on your phone (Home, Vehicle details, Add service, History, Settings)

Privacy policy URL (this works once the repo is pushed to GitHub):

```
https://github.com/SETHU0010/my-vehicle-service-book/blob/main/PRIVACY.md
```

## Step 7 – Internal test (try it yourself first)

1. Go to **Test and release → Testing → Internal testing → Create new release**.
2. When asked about app signing, choose **Use Google-generated key** (Play App Signing).
3. Upload `app-release.aab`.
4. Add the release notes from `listing.md` and click **Save → Review release → Start rollout**.
5. Under **Testers**, add your own Gmail address, copy the opt-in link, open it on your phone and install from Play.

> Uninstall the debug APK from your phone first. The Play version is signed with a different key, so Android won't install one over the other.

## Step 8 – Closed test with 12 testers for 14 days

New personal accounts must do this before they can publish to everyone.

1. Go to **Testing → Closed testing → Create track** (or use the default **Alpha** track).
2. Create a release with the same `.aab` (or a newer one).
3. Under **Testers**, create an email list with **at least 12 Gmail addresses**.
4. Send them the opt-in link. Each tester must **accept the invite and install the app**.
5. Keep at least 12 testers opted in for **14 days in a row**.
6. Ask testers to actually use the app and send feedback. Google asks about this later.

Tip: your LinkedIn post ("Comment or DM if you're interested") is a good way to find testers. Ask for their Gmail address.

## Step 9 – Apply for production

1. After 14 days, go to **Dashboard → Apply for production**.
2. Answer the questions about your testing (how many testers, what feedback you got, what you changed).
3. Google reviews the application, usually within about 7 days.

## Step 10 – Publish

1. Go to **Production → Create new release**.
2. Upload the `.aab` (with a higher `versionCode` if you changed anything) and add release notes.
3. Choose countries (for example **India**, or all countries).
4. Click **Review release → Start rollout to Production**.
5. The first review can take a few days. You'll get an email when the app is live.

Your Play Store link will be:

```
https://play.google.com/store/apps/details?id=com.sethu.vehicleservice
```

---

## Checklist

- [ ] Upload key created and backed up safely
- [ ] `keystore.properties` filled in
- [ ] `app-release.aab` built
- [ ] Play Console account created, fee paid, identity verified
- [ ] Store listing done (text, icon, feature graphic, screenshots)
- [ ] App content done (privacy policy, ads, rating, audience, data safety)
- [ ] Internal test installed on your phone
- [ ] Closed test: 12+ testers for 14 days
- [ ] Production access approved
- [ ] Production release rolled out

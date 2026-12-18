# SHADOW AI CALLERS — Privacy Policy

**Last updated: 18 December 2026**

This draft describes the current development build of SHADOW AI CALLERS. Before public release, the publisher must add a verified support/privacy contact and confirm that this document matches the exact production build and its service providers.

## 1. Information the app uses

Depending on the features you choose and permissions you grant, SHADOW may use:

- **Phone and call-screening information:** incoming phone numbers and screening outcomes supplied by Android's Call Screening API. The app stores screened-call history and your block/spam lists locally on your device.
- **Contacts:** if you grant Contacts permission, SHADOW reads contact names and phone numbers on-device to match a name you speak. The app does not upload your address book as a feature.
- **Microphone / speech input:** when you tap the voice-input control, Android's speech-recognition service is launched. Audio processing and any transmission by that recognition service are governed by the recognition provider's own privacy terms and device settings.
- **AI chat content:** when you use SHADOW Voice Brain, the text messages in the conversation are sent over the internet to the SHADOW Cloudflare Worker and processed using Cloudflare Workers AI to generate a reply. Do not include passwords, payment details, or other sensitive information in prompts.
- **Notes, reminders and receptionist prototype data:** items created in these modules are stored locally by the app in the current build.

## 2. What the app does not currently do

In this development build, SHADOW does not intentionally record cellular call audio, upload your full contacts list, or upload screened caller numbers as part of its caller-screening feature. The AI receptionist screen is a prototype and is not connected to a live cellular-call audio service. If you choose to type a phone number or other personal information into AI chat, that text will be sent as part of your chat request.

## 3. Service providers and transfers

AI chat requests are sent to infrastructure operated by Cloudflare, including Cloudflare Workers and Workers AI. Voice recognition is provided by the speech-recognition service available on your Android device, which may be operated by Google or another provider. Their own privacy policies and processing terms apply. The app does not currently provide a user account or a cross-device cloud sync feature.

## 4. Storage and retention

Local block lists, spam reports, screened-call history, notes, reminders and local chat history remain on the device unless you remove them, clear app data, or uninstall the app. The app's Cloudflare Worker processes chat requests to return a response; this policy does not make a promise about provider-side operational logs or retention. Review Cloudflare's current privacy and data-processing terms before using the public service.

## 5. Permissions and your choices

You can deny or revoke Contacts, Microphone, Phone-related roles and Notifications permissions in Android Settings. Some features will not work without their related permission or role. You can remove block-list entries, remove local spam reports, clear screened-call history, and delete locally stored data by clearing app storage or uninstalling the app. Clearing call history does not automatically clear other app data.

## 6. Security

The app communicates with the AI endpoint over HTTPS. The Worker applies request validation and per-IP fair-use protection. No internet service can guarantee absolute security or uninterrupted availability. Do not send confidential information through AI chat.

## 7. Children

SHADOW is not designed specifically for children. A parent or guardian should supervise a minor's use and permissions.

## 8. Changes

This policy may change when features, data flows or service providers change. The latest version should be published at a stable public URL and linked from the app and store listing.

## 9. Contact

**Publisher contact: TO BE ADDED BEFORE PUBLIC RELEASE.** The publisher must add a monitored email or other reliable contact channel here and in the app-store listing before production release.

---

This is a product disclosure draft, not legal advice. The publisher must review it against the final app build, applicable Indian law, Google Play requirements and Cloudflare/provider terms before public distribution.

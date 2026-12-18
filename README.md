# SHADOW AI CALLERS

Android-first calling assistant built with Kotlin and Jetpack Compose.

## Current development modules
- Dark SHADOW AI CALLERS interface
- Android call-screening role request
- Incoming caller number capture through Android's Call Screening API (when the role is enabled and the device supplies the number)
- On-device blocked-number list
- User-submitted local spam reports with automatic rejection
- Hindi speech recognition and spoken assistant replies (basic voice prototype)
- Automatic rejection of numbers in the user's block list
- Last screened number and allow/block result shown in the app
- No call audio recording and no phone-number cloud upload
- Cloud AI chat through a server-side Cloudflare Workers AI binding

## Cloud AI and abuse protection
- Provider: Cloudflare Workers AI; model: `@cf/zai-org/glm-4.7-flash`.
- End users do not enter API keys or Cloudflare secrets.
- The Worker uses a SQLite-backed Durable Object rate limiter, keyed per client IP, with a current threshold of 60 POST requests per minute per IP.
- The limiter is a fair-use/abuse safeguard, not a promise of unlimited availability. Cloudflare/AI quotas, service availability, and usage costs still apply.
- Health and live chat smoke tests are part of the GitHub Actions workflow.

## Planned modules
1. Verified caller-name and spam reputation lookup
2. Expanded spam/fraud protection and user controls
3. Call history and caller notes
4. Expand voice assistant into a full conversational AI
5. Privacy policy, terms, consent flow, device testing, and signed release

## Build a debug APK
The GitHub Actions workflow is configured to build the APK on pushes to `main`.

1. Open **Actions** in this repository.
2. Select **Build Android APK**.
3. Open a successful run and download the `shadow-ai-callers-debug-apk` artifact.

## Important limitations
- Caller ID currently captures the incoming number; it does not yet know the name of every unknown caller. A trustworthy caller/reputation data source is still required.
- Call screening depends on Android support and the user assigning SHADOW the Call Screening role.
- Android call screening does not provide unrestricted access to call audio. Voice assistant and any call-audio features must respect Android permissions, user consent, applicable law, and device/OEM limitations.
- The AI chat endpoint has passed a live health/chat smoke test; this does not replace full device, security, load, billing, or Play Store testing.
- This is an in-progress build, not a production-signed release.

## Privacy and terms
- [Privacy Policy draft](docs/PRIVACY_POLICY.md)
- [Terms of Use draft](docs/TERMS_OF_USE.md)
- A publisher/support contact must be added and the drafts reviewed against the final release before public distribution.

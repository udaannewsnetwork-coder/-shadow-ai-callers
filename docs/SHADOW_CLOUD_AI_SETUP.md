# SHADOW public Cloud AI

The Android app is configured to use the public SHADOW chat endpoint:

- Worker: `shadow-ai-api`
- Endpoint: `https://shadow-ai-api.udaannewsnetwork.workers.dev/api/chat`
- Provider: Cloudflare Workers AI
- Model: `@cf/zai-org/glm-4.7-flash`

## End-user setup

No end user should enter a Cloudflare secret, API key, or access token. The Android client sends chat requests to the SHADOW Worker. The Cloudflare AI binding and provider credentials remain server-side.

## Server-side controls and launch warning

The Worker validates request size and message structure. Every POST request is checked by a SQLite-backed Cloudflare Durable Object. Each client IP is assigned its own Durable Object and currently receives a fair-use threshold of 60 POST requests per rolling fixed window of 60 seconds. The counter is persisted in Durable Object storage rather than an in-memory Worker-isolate map.

This is per-IP abuse protection, not user identity or a guarantee of unlimited service. Users behind the same public IP may share the threshold, and IP rotation can bypass IP-based limits. Cloudflare Workers AI quotas, availability, and possible usage costs still apply. Monitor actual usage and configure account-level billing/usage alerts or limits where available before a broad launch. Do not advertise unlimited free AI.

The `SHADOW_API_TOKEN` secret remains server-side and is not embedded in the APK. The public Android client does not require end users to provide a token. Never put a provider secret in the APK or GitHub source.

## Chat API

POST JSON:
```json
{
  "messages": [
    { "role": "user", "content": "नमस्ते SHADOW" }
  ]
}
```

Success response:
```json
{ "reply": "..." }
```

The client sends up to the latest 20 chat turns. AI replies require internet access. Speech input uses Android's speech recognition service and spoken replies use Android Text-to-Speech; availability and language packs depend on the device. Cellular call audio and AI receptionist/telephony remain separate integrations.

## Verification

GitHub Actions run #73 has passed:
- Worker health endpoint check
- Live chat request returning HTTP 200 and a non-empty reply
- Android debug APK build and artifact upload

The chat smoke test was rerun after the Durable Object rate limiter was deployed and passed. These checks do not replace real-device, security, load, billing, privacy, or production release testing.

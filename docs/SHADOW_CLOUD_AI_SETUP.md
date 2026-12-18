# SHADOW public Cloud AI

The Android app is configured to use the public SHADOW chat endpoint:

- Worker: `shadow-ai-api`
- Endpoint: `https://shadow-ai-api.udaannewsnetwork.workers.dev/api/chat`
- Provider: Cloudflare Workers AI
- Model: `@cf/meta/llama-3.1-8b-instruct`

## End-user setup

No end user should enter a Cloudflare secret, API key, or access token. The Android client sends chat requests directly to the SHADOW Worker. The Cloudflare AI binding remains server-side.

## Server-side controls and launch warning

The Worker rejects oversized/invalid chat requests and currently applies a best-effort in-memory limit of 12 requests per client IP per minute. This in-memory counter is per Worker isolate and is not a durable/global abuse-control system. Before a nationwide public launch, configure Cloudflare Rate Limiting (or a durable shared limiter), monitor Workers AI usage, and set billing/usage alerts or limits where available. A public endpoint can be abused and AI usage may incur charges; do not advertise unlimited free AI.

The `SHADOW_API_TOKEN` secret was previously used by the private prototype. It is not required by the public Android client. Never put a provider secret in the APK or GitHub source.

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

The client sends up to the latest 20 chat turns. AI replies require internet access. Speech input and spoken replies use Android speech recognition and Text-to-Speech; availability and language packs depend on the device. Cellular call audio and AI receptionist/telephony remain separate integrations.

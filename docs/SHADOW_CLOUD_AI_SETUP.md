# SHADOW Cloud AI connection

SHADOW's Android Voice Brain calls the existing Cloudflare Worker:

- Endpoint: `https://shadow-ai-api.udaannewsnetwork.workers.dev/api/chat`
- Worker: `shadow-ai-api`
- AI provider: Cloudflare Workers AI
- Chat route: `POST /api/chat`
- Health route: `GET /health`

## One-time Cloudflare secret setup

The Worker checks the `SHADOW_API_TOKEN` secret before accepting chat requests. The secret is not currently present on the Worker, so chat requests will be rejected until it is added.

1. Open Cloudflare Dashboard and select **Workers & Pages**.
2. Open the existing Worker **shadow-ai-api**.
3. Open **Settings → Variables and Secrets**.
4. Add a **Secret** named exactly `SHADOW_API_TOKEN`.
5. Use a strong, unique random value of at least 32 bytes. Do not reuse your Cloudflare account password or another service's key.
6. Save the secret and deploy the updated Worker version if the dashboard asks.
7. In SHADOW AI CALLERS, open **AI → SHADOW Voice Brain → Connect AI** and enter that same value. It is stored in the app's private local preferences and is not committed to this repository.

Never put the secret in GitHub source code, screenshots, or public messages. If it is exposed, rotate the secret in Cloudflare and update the value in the app.

## Chat API format

Request:

```json
{
  "messages": [
    { "role": "user", "content": "नमस्ते SHADOW" }
  ]
}
```

The Worker returns `{ "reply": "..." }`. The Android client sends the most recent 20 chat messages. The Worker currently limits requests to 12 per client IP per minute and validates message count and size.

## Current limitations

- This connects text chat to the Cloudflare AI model. Speech input and spoken replies remain Android speech recognition and Text-to-Speech.
- AI responses require an internet connection.
- Cloudflare Workers AI usage is subject to the account's current free allocation, model availability, and pricing. Do not assume unlimited free usage.
- Cellular call audio and the AI receptionist are separate integrations; this chat connection does not automatically answer or listen to SIM calls.

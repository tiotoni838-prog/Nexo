# NEXO RED Content API

Cloudflare Worker API for the in-app news feed and optional app update manifests.
Discord bot writes to the authenticated admin endpoints; the mobile/desktop
clients only read public news and platform release manifests.

## Endpoints

- `GET /v1/news`: visible news, sorted newest first. Future posts stay hidden;
  expired posts disappear. Omitting `expiresAt` keeps a post until it is deleted.
- `GET /v1/admin/news`: authenticated list including scheduled and expired posts.
- `POST /v1/admin/news`: create a post.
- `PUT /v1/admin/news/{id}`: edit an existing post without changing its ID.
- `DELETE /v1/admin/news/{id}`: remove a post immediately.
- `GET /v1/app/manifest?platform=android|ios|windows|linux|macos|web`: latest release.
- `POST /v1/admin/releases/{platform}`: publish/replace a release manifest.

Admin requests require `Authorization: Bearer ADMIN_TOKEN` for the Discord publisher or `Authorization: Bearer CHATGPT_ADMIN_TOKEN` for a private GPT Action. Configure two different random secrets. Never put either token in the Flutter app, a public GitHub repository, or a Discord message.

## News JSON

```json
{
  "title": "Nueva versión disponible",
  "body": "Descripción del anuncio.",
  "category": "Actualización",
  "imageUrl": "https://cdn.example.com/banner.jpg",
  "actionUrl": "https://example.com/details",
  "publishedAt": "2026-12-12T18:00:00Z",
  "expiresAt": null
}
```

All timestamps are ISO-8601. Set `publishedAt` in the future to schedule a
post. Set `expiresAt` to a future timestamp to remove it from the public feed
after that moment. Use null/omit it to keep the post indefinitely. Deleting via
the bot removes it from the feed.

## Release manifest

```json
{
  "version": "0.2.0",
  "buildNumber": 2,
  "downloadUrl": "https://downloads.example.com/nexo-red-android.apk",
  "releaseNotes": "Mejoras y correcciones."
}
```

Publish a separate manifest per platform, including Web. For Web, point the download URL to the published site. The app compares the installed
version and shows an optional dialog. Choosing to stay dismisses that version's
prompt but does not disable the app. The user can check manually in the
Actualizaciones screen.

## Deploy

The repository includes a GitHub Actions workflow named **Deploy NEXO RED Content API**. Configure the account ID, KV namespace ID and R2 bucket name as GitHub Actions Variables; configure `CLOUDFLARE_API_TOKEN` and `NEXO_ADMIN_TOKEN` as Actions Secrets. Then run the workflow manually from the Actions tab. It renders the local Wrangler configuration on the runner, stores `NEXO_ADMIN_TOKEN` in the Worker as `ADMIN_TOKEN`, and deploys the API.

After deployment, copy the HTTPS Worker origin into the Actions Variable `NEXO_API_BASE_URL`. The build workflows pass it into the Flutter app. The Discord bot host must receive `NEXO_CONTENT_API` and the same `NEXO_ADMIN_TOKEN` through its own private environment settings.

See `docs/SECRETS-SETUP.md` for the exact steps and variable names.

Discord image attachments are copied into the R2 bucket, so the app does not depend on temporary Discord attachment URLs. Only JPEG, PNG and WebP images up to 5 MB are accepted. The public media route serves the stored image.

The KV index is suitable for a small announcement feed. For high traffic or
multiple simultaneous publishers, move the index to a transactional database
and add audit logs/rate limits.

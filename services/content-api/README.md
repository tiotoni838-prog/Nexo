# NEXO RED Content API

Cloudflare Worker API for the in-app news feed and optional app update manifests.
Discord bot writes to the authenticated admin endpoints; the mobile/desktop
clients only read public news and platform release manifests.

## Endpoints

- `GET /v1/news`: visible news, sorted newest first. Future posts stay hidden;
  expired posts disappear. Omitting `expiresAt` keeps a post until it is deleted.
- `GET /v1/admin/news`: authenticated list including scheduled and expired posts.
- `POST /v1/admin/news`: create a post.
- `DELETE /v1/admin/news/{id}`: remove a post immediately.
- `GET /v1/app/manifest?platform=android|ios|windows|linux|macos|web`: latest release.
- `POST /v1/admin/releases/{platform}`: publish/replace a release manifest.

Admin requests require `Authorization: Bearer ADMIN_TOKEN`. Never put this
token in the Flutter app, a public GitHub repository, or a Discord message.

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

1. Create a Cloudflare KV namespace and R2 bucket.
2. Replace the KV namespace ID and R2 bucket name in `wrangler.toml`.
3. Run `npx wrangler secret put ADMIN_TOKEN` and provide a long random secret.
4. Run `npx wrangler deploy`.
5. Set `NEXO_API_BASE_URL` in Flutter builds to the deployed Worker origin,
   for example `https://nexo-red-content.example.workers.dev`.
6. Configure the Discord bot with the same API URL and admin token.
7. Add the GitHub repository variable NEXO_API_BASE_URL with the Worker origin so release and CI builds include the news/update service.

Discord image attachments are copied into the R2 bucket, so the app does not depend on temporary Discord attachment URLs. Only JPEG, PNG and WebP images up to 5 MB are accepted. The public media route serves the stored image.

The KV index is suitable for a small announcement feed. For high traffic or
multiple simultaneous publishers, move the index to a transactional database
and add audit logs/rate limits.

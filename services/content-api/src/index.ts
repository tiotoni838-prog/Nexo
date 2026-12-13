export interface Env {
  NEWS: KVNamespace;
  ASSETS: R2Bucket;
  ADMIN_TOKEN: string;
  CHATGPT_ADMIN_TOKEN?: string;
}

const json = (value: unknown, status = 200) =>
  new Response(JSON.stringify(value), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "public, max-age=30",
      "access-control-allow-origin": "*",
    },
  });

const text = (value: unknown, max: number): value is string =>
  typeof value === "string" && value.trim().length > 0 && value.length <= max;

const validHttpsUrl = (value: unknown) => {
  if (value === null || value === undefined || value === "") return true;
  if (typeof value !== "string") return false;
  try {
    return new URL(value).protocol === "https:";
  } catch {
    return false;
  }
};

async function authorized(request: Request, env: Env): Promise<boolean> {
  const supplied = request.headers.get("authorization") ?? "";
  const candidates = [env.ADMIN_TOKEN, env.CHATGPT_ADMIN_TOKEN].filter(
    (value): value is string => typeof value === "string" && value.length >= 32,
  );
  const encoder = new TextEncoder();
  let accepted = false;
  for (const token of candidates) {
    const expected = encoder.encode("Bearer " + token);
    const actual = encoder.encode(supplied);
    // Compare a fixed number of bytes for each candidate; never return early
    // when a candidate has a matching prefix or length.
    let mismatch = actual.length ^ expected.length;
    const limit = Math.max(actual.length, expected.length);
    for (let i = 0; i < limit; i++) {
      mismatch |= (actual[i] ?? 0) ^ (expected[i] ?? 0);
    }
    accepted = accepted || mismatch === 0;
  }
  return accepted;
}

async function listNews(env: Env) {
  const ids = (await env.NEWS.get<string[]>("news:index", "json")) ?? [];
  const items = (await Promise.all(
    ids.map((id) => env.NEWS.get("news:item:" + id, "json")),
  )).filter((item): item is Record<string, unknown> => item !== null);
  const now = Date.now();
  return items
    .filter((item) => {
      const published = Date.parse(String(item.publishedAt));
      const expires = item.expiresAt ? Date.parse(String(item.expiresAt)) : null;
      return Number.isFinite(published) && published <= now &&
        (expires === null || (Number.isFinite(expires) && expires > now));
    })
    .sort((a, b) =>
      Date.parse(String(b.publishedAt)) - Date.parse(String(a.publishedAt)),
    );
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") {
      return new Response(null, {
        headers: {
          "access-control-allow-origin": "*",
          "access-control-allow-methods": "GET,POST,PUT,DELETE,OPTIONS",
          "access-control-allow-headers": "content-type,authorization",
        },
      });
    }

    const mediaMatch = url.pathname.match(/^\/media\/([a-f0-9-]+\.(?:jpg|png|webp))$/i);
    if (request.method === "GET" && mediaMatch) {
      const object = await env.ASSETS.get(mediaMatch[1]);
      if (!object) return json({ error: "Image not found." }, 404);
      const headers = new Headers();
      object.writeHttpMetadata(headers);
      headers.set("cache-control", "public, max-age=31536000, immutable");
      headers.set("x-content-type-options", "nosniff");
      headers.set("access-control-allow-origin", "*");
      return new Response(object.body, { headers });
    }

    if (request.method === "GET" && url.pathname === "/v1/news") {
      return json({ items: await listNews(env) });
    }

    if (request.method === "GET" && url.pathname === "/v1/app/manifest") {
      const platform = url.searchParams.get("platform") ?? "";
      if (!/^(android|ios|windows|linux|macos|web)$/.test(platform)) {
        return json({ error: "Unsupported platform." }, 400);
      }
      const release = await env.NEWS.get("release:" + platform, "json");
      return release ? json(release) : json({ error: "No release." }, 404);
    }

    if (!(await authorized(request, env))) {
      return json({ error: "Unauthorized." }, 401);
    }

    if (request.method === "GET" && url.pathname === "/v1/admin/news") {
      const ids = (await env.NEWS.get<string[]>("news:index", "json")) ?? [];
      const items = (await Promise.all(
        ids.map((id) => env.NEWS.get("news:item:" + id, "json")),
      )).filter((item): item is Record<string, unknown> => item !== null);
      items.sort((a, b) =>
        Date.parse(String(b.publishedAt)) - Date.parse(String(a.publishedAt)),
      );
      return json({ items });
    }

    if (request.method === "POST" && url.pathname === "/v1/admin/assets") {
      const contentType = request.headers.get("content-type")?.split(";")[0] ?? "";
      const extensionByType: Record<string, string> = {
        "image/jpeg": "jpg",
        "image/png": "png",
        "image/webp": "webp",
      };
      const extension = extensionByType[contentType];
      const declaredLength = Number(request.headers.get("content-length") ?? 0);
      if (!extension || declaredLength > 5 * 1024 * 1024) {
        return json({ error: "Only JPEG, PNG and WebP images up to 5 MB are allowed." }, 400);
      }
      const bytes = await request.arrayBuffer();
      if (bytes.byteLength === 0 || bytes.byteLength > 5 * 1024 * 1024) {
        return json({ error: "Image size is invalid." }, 400);
      }
      const signature = new Uint8Array(bytes.slice(0, 12));
      const validSignature =
        (extension === "jpg" && signature[0] === 0xff && signature[1] === 0xd8 && signature[2] === 0xff) ||
        (extension === "png" && signature[0] === 0x89 && signature[1] === 0x50 && signature[2] === 0x4e && signature[3] === 0x47) ||
        (extension === "webp" && String.fromCharCode(...signature.slice(0, 4)) === "RIFF" &&
          String.fromCharCode(...signature.slice(8, 12)) === "WEBP");
      if (!validSignature) return json({ error: "Image file signature does not match its content type." }, 400);
      const id = crypto.randomUUID() + "." + extension;
      await env.ASSETS.put(id, bytes, {
        httpMetadata: { contentType },
      });
      return json({ imageUrl: new URL("/media/" + id, url.origin).toString() }, 201);
    }

    if (request.method === "POST" && url.pathname === "/v1/admin/news") {
      const bodyLength = Number(request.headers.get("content-length") ?? 0);
      if (bodyLength > 20000) return json({ error: "Request body is too large." }, 413);
      let body: Record<string, unknown>;
      try {
        body = await request.json() as Record<string, unknown>;
      } catch {
        return json({ error: "Invalid JSON." }, 400);
      }
      if (!text(body.title, 180) || !text(body.body, 12000) ||
          !text(body.category ?? "Novedad", 40) ||
          !validHttpsUrl(body.imageUrl) || !validHttpsUrl(body.actionUrl)) {
        return json({ error: "Invalid news fields; image/action URLs must use HTTPS." }, 400);
      }
      const publishedAt = body.publishedAt ?? new Date().toISOString();
      const expiresAt = body.expiresAt ?? null;
      if (typeof publishedAt !== "string" || !Number.isFinite(Date.parse(publishedAt)) ||
          (expiresAt !== null &&
            (typeof expiresAt !== "string" || !Number.isFinite(Date.parse(expiresAt)) ||
              Date.parse(expiresAt) <= Date.parse(publishedAt)))) {
        return json({ error: "Invalid publication or expiration date." }, 400);
      }
      const id = crypto.randomUUID();
      const item = {
        id,
        title: body.title.trim(),
        body: body.body.trim(),
        category: String(body.category ?? "Novedad").trim(),
        imageUrl: body.imageUrl ?? null,
        actionUrl: body.actionUrl ?? null,
        publishedAt: new Date(publishedAt).toISOString(),
        expiresAt: expiresAt === null ? null : new Date(String(expiresAt)).toISOString(),
      };
      const ids = (await env.NEWS.get<string[]>("news:index", "json")) ?? [];
      ids.unshift(id);
      await env.NEWS.put("news:item:" + id, JSON.stringify(item));
      await env.NEWS.put("news:index", JSON.stringify(ids.slice(0, 500)));
      return json({ item }, 201);
    }

    const newsIdMatch = url.pathname.match(/^\/v1\/admin\/news\/([a-f0-9-]+)$/i);
    if (request.method === "PUT" && newsIdMatch) {
      const id = newsIdMatch[1];
      const existing = await env.NEWS.get<Record<string, unknown>>("news:item:" + id, "json");
      if (!existing) return json({ error: "News item not found." }, 404);
      const bodyLength = Number(request.headers.get("content-length") ?? 0);
      if (bodyLength > 20000) return json({ error: "Request body is too large." }, 413);
      let body: Record<string, unknown>;
      try {
        body = await request.json() as Record<string, unknown>;
      } catch {
        return json({ error: "Invalid JSON." }, 400);
      }
      const title = body.title ?? existing.title;
      const content = body.body ?? existing.body;
      const category = body.category ?? existing.category;
      const imageUrl = body.imageUrl === undefined ? existing.imageUrl : body.imageUrl;
      const actionUrl = body.actionUrl === undefined ? existing.actionUrl : body.actionUrl;
      const publishedAt = body.publishedAt ?? existing.publishedAt;
      const expiresAt = body.expiresAt === undefined ? existing.expiresAt ?? null : body.expiresAt;
      if (!text(title, 180) || !text(content, 12000) || !text(category, 40) ||
          !validHttpsUrl(imageUrl) || !validHttpsUrl(actionUrl)) {
        return json({ error: "Invalid news fields; image/action URLs must use HTTPS." }, 400);
      }
      if (typeof publishedAt !== "string" || !Number.isFinite(Date.parse(publishedAt)) ||
          (expiresAt !== null &&
            (typeof expiresAt !== "string" || !Number.isFinite(Date.parse(expiresAt)) ||
              Date.parse(expiresAt) <= Date.parse(publishedAt)))) {
        return json({ error: "Invalid publication or expiration date." }, 400);
      }
      const item = {
        ...existing,
        id,
        title: title.trim(),
        body: content.trim(),
        category: category.trim(),
        imageUrl,
        actionUrl,
        publishedAt: new Date(publishedAt).toISOString(),
        expiresAt: expiresAt === null ? null : new Date(String(expiresAt)).toISOString(),
        updatedAt: new Date().toISOString(),
      };
      await env.NEWS.put("news:item:" + id, JSON.stringify(item));
      return json({ item });
    }

    const deleteMatch = url.pathname.match(/^\/v1\/admin\/news\/([a-f0-9-]+)$/i);
    if (request.method === "DELETE" && deleteMatch) {
      const id = deleteMatch[1];
      const ids = (await env.NEWS.get<string[]>("news:index", "json")) ?? [];
      const existing = await env.NEWS.get<Record<string, unknown>>("news:item:" + id, "json");
      const imageUrl = existing?.imageUrl;
      if (typeof imageUrl === "string") {
        const mediaPath = new URL(imageUrl).pathname.match(/^\/media\/([a-f0-9-]+\.(?:jpg|png|webp))$/i);
        if (mediaPath) await env.ASSETS.delete(mediaPath[1]);
      }
      await env.NEWS.delete("news:item:" + id);
      await env.NEWS.put("news:index", JSON.stringify(ids.filter((value) => value !== id)));
      return json({ deleted: true, id });
    }

    const releaseMatch = url.pathname.match(/^\/v1\/admin\/releases\/(android|ios|windows|linux|macos|web)$/);
    if (request.method === "POST" && releaseMatch) {
      let body: Record<string, unknown>;
      try {
        body = await request.json() as Record<string, unknown>;
      } catch {
        return json({ error: "Invalid JSON." }, 400);
      }
      if (!text(body.version, 40) ||
          !/^\d+\.\d+\.\d+(?:[-+][0-9A-Za-z.-]+)?$/.test(String(body.version)) ||
          typeof body.buildNumber !== "number" || !Number.isInteger(body.buildNumber) || body.buildNumber < 1 ||
          !validHttpsUrl(body.downloadUrl) || typeof body.downloadUrl !== "string" ||
          typeof (body.releaseNotes ?? "") !== "string" || String(body.releaseNotes ?? "").length > 12000) {
        return json({ error: "Invalid release manifest." }, 400);
      }
      const manifest = {
        version: body.version,
        buildNumber: body.buildNumber,
        downloadUrl: body.downloadUrl,
        releaseNotes: body.releaseNotes ?? "",
        publishedAt: new Date().toISOString(),
      };
      await env.NEWS.put("release:" + releaseMatch[1], JSON.stringify(manifest));
      return json({ platform: releaseMatch[1], manifest });
    }

    return json({ error: "Not found." }, 404);
  },
};

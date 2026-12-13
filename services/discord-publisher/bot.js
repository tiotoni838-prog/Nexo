import 'dotenv/config';

import {
  Client,
  GatewayIntentBits,
  SlashCommandBuilder,
  PermissionFlagsBits,
} from 'discord.js';

const required = ['DISCORD_TOKEN', 'NEXO_CONTENT_API', 'NEXO_ADMIN_TOKEN'];
for (const key of required) {
  if (!process.env[key]?.trim()) throw new Error('Missing environment variable: ' + key);
}

const apiUrl = new URL(process.env.NEXO_CONTENT_API);
if (apiUrl.protocol !== 'https:' && !['localhost', '127.0.0.1'].includes(apiUrl.hostname)) {
  throw new Error('NEXO_CONTENT_API must use HTTPS.');
}
const apiBase = apiUrl.toString().replace(/\/+$/, '');
const adminToken = process.env.NEXO_ADMIN_TOKEN;
const requestTimeoutMs = Math.min(
  Math.max(Number(process.env.NEXO_API_TIMEOUT_MS) || 12000, 3000),
  30000,
);

function httpsUrl(value, label) {
  if (!value) return null;
  let parsed;
  try { parsed = new URL(value); } catch { throw new Error(label + ' no es una URL válida.'); }
  if (parsed.protocol !== 'https:' || parsed.username || parsed.password) {
    throw new Error(label + ' debe ser una URL HTTPS segura.');
  }
  return parsed.toString();
}

function isoDate(value, label) {
  if (!value) return undefined;
  const timestamp = Date.parse(value);
  if (!Number.isFinite(timestamp)) throw new Error(label + ' debe ser una fecha ISO-8601 válida.');
  return new Date(timestamp).toISOString();
}

const headers = {
  authorization: 'Bearer ' + adminToken,
  'content-type': 'application/json',
};

async function api(path, options = {}) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), requestTimeoutMs);
  try {
    const response = await fetch(apiBase + path, {
      ...options,
      signal: controller.signal,
      headers: { ...headers, ...(options.headers ?? {}) },
    });
    const body = await response.json().catch(() => ({}));
    if (!response.ok) {
      const message = typeof body.error === 'string' ? body.error : 'Content API HTTP ' + response.status;
      throw new Error(message.slice(0, 300));
    }
    return body;
  } catch (error) {
    if (error.name === 'AbortError') throw new Error('La API de NEXO tardó demasiado en responder.');
    throw error;
  } finally {
    clearTimeout(timer);
  }
}

async function uploadNewsImage(attachment) {
  if (!attachment) return null;
  const source = new URL(attachment.url);
  if (source.protocol !== 'https:' ||
      !['cdn.discordapp.com', 'media.discordapp.net'].includes(source.hostname)) {
    throw new Error('El archivo adjunto no procede de la CDN oficial de Discord.');
  }
  const downloaded = await fetch(source, { redirect: 'error', signal: AbortSignal.timeout(requestTimeoutMs) });
  if (!downloaded.ok) throw new Error('No se pudo descargar la imagen adjunta de Discord.');
  const contentType = downloaded.headers.get('content-type')?.split(';')[0].toLowerCase() || '';
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(contentType)) {
    throw new Error('La imagen debe ser JPEG, PNG o WebP.');
  }
  const declaredSize = Number(downloaded.headers.get('content-length') || attachment.size || 0);
  if (declaredSize > 5 * 1024 * 1024) throw new Error('La imagen debe pesar 5 MB o menos.');
  const bytes = await downloaded.arrayBuffer();
  if (bytes.byteLength === 0 || bytes.byteLength > 5 * 1024 * 1024) {
    throw new Error('La imagen debe pesar entre 1 byte y 5 MB.');
  }
  const response = await fetch(apiBase + '/v1/admin/assets', {
    method: 'POST',
    headers: { authorization: headers.authorization, 'content-type': contentType },
    body: bytes,
    signal: AbortSignal.timeout(requestTimeoutMs),
  });
  const result = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(result.error || 'No se pudo guardar la imagen.');
  return result.imageUrl;
}

const platforms = [
  { name: 'Android', value: 'android' },
  { name: 'iPhone/iPad', value: 'ios' },
  { name: 'Windows', value: 'windows' },
  { name: 'Linux', value: 'linux' },
  { name: 'macOS', value: 'macos' },
  { name: 'Web', value: 'web' },
];

const command = new SlashCommandBuilder()
  .setName('nexo')
  .setDescription('Administra noticias y versiones oficiales de NEXO RED.')
  .setDefaultMemberPermissions(PermissionFlagsBits.Administrator)
  .addSubcommandGroup((group) =>
    group.setName('noticia').setDescription('Administra las noticias de la aplicación.')
      .addSubcommand((sub) => sub.setName('publicar').setDescription('Publica o programa una noticia.')
        .addStringOption((o) => o.setName('titulo').setDescription('Título de la noticia').setMaxLength(180).setRequired(true))
        .addStringOption((o) => o.setName('texto').setDescription('Contenido del anuncio').setMaxLength(6000).setRequired(true))
        .addStringOption((o) => o.setName('categoria').setDescription('Categoría').setMaxLength(40))
        .addAttachmentOption((o) => o.setName('imagen').setDescription('Imagen JPEG, PNG o WebP (máx. 5 MB)'))
        .addStringOption((o) => o.setName('enlace').setDescription('Enlace HTTPS opcional'))
        .addStringOption((o) => o.setName('publicar_en').setDescription('Fecha ISO-8601 opcional'))
        .addStringOption((o) => o.setName('expira_en').setDescription('Fecha ISO-8601 opcional')))
      .addSubcommand((sub) => sub.setName('editar').setDescription('Edita solo los campos indicados de una noticia.')
        .addStringOption((o) => o.setName('id').setDescription('ID de la noticia').setRequired(true))
        .addStringOption((o) => o.setName('titulo').setDescription('Nuevo título').setMaxLength(180))
        .addStringOption((o) => o.setName('texto').setDescription('Nuevo contenido').setMaxLength(6000))
        .addStringOption((o) => o.setName('categoria').setDescription('Nueva categoría').setMaxLength(40))
        .addAttachmentOption((o) => o.setName('imagen').setDescription('Reemplaza la imagen (opcional)'))
        .addStringOption((o) => o.setName('enlace').setDescription('Nuevo enlace HTTPS (opcional)'))
        .addBooleanOption((o) => o.setName('quitar_enlace').setDescription('Elimina el enlace actual'))
        .addStringOption((o) => o.setName('publicar_en').setDescription('Nueva fecha ISO-8601 (opcional)'))
        .addStringOption((o) => o.setName('expira_en').setDescription('Nueva expiración ISO-8601 (opcional)')))
      .addSubcommand((sub) => sub.setName('listar').setDescription('Lista las últimas noticias y sus IDs.'))
      .addSubcommand((sub) => sub.setName('eliminar').setDescription('Elimina una noticia.')
        .addStringOption((o) => o.setName('id').setDescription('ID devuelto al publicar').setRequired(true))))
  .addSubcommandGroup((group) =>
    group.setName('version').setDescription('Administra versiones oficiales.')
      .addSubcommand((sub) => sub.setName('publicar').setDescription('Publica la versión de una plataforma.')
        .addStringOption((o) => o.setName('plataforma').setDescription('Sistema operativo').setRequired(true)
          .addChoices(...platforms))
        .addStringOption((o) => o.setName('version').setDescription('Ej. 1.2.0').setRequired(true))
        .addIntegerOption((o) => o.setName('build').setDescription('Número de compilación').setMinValue(1).setRequired(true))
        .addStringOption((o) => o.setName('descarga').setDescription('URL HTTPS del instalador').setRequired(true))
        .addStringOption((o) => o.setName('notas').setDescription('Notas de la versión').setMaxLength(12000))));

const client = new Client({ intents: [GatewayIntentBits.Guilds] });

client.once('ready', async () => {
  try {
    await client.application.commands.set([command.toJSON()]);
    console.log('NEXO RED Publisher listo como ' + client.user.tag);
  } catch (error) {
    console.error('No se pudieron registrar los comandos de Discord:', error);
  }
});

client.on('interactionCreate', async (interaction) => {
  if (!interaction.isChatInputCommand() || interaction.commandName !== 'nexo') return;
  if (!interaction.memberPermissions?.has(PermissionFlagsBits.Administrator)) {
    await interaction.reply({ content: 'Solo los administradores pueden publicar contenido oficial.', ephemeral: true });
    return;
  }
  await interaction.deferReply({ ephemeral: true });
  try {
    const group = interaction.options.getSubcommandGroup(true);
    const sub = interaction.options.getSubcommand(true);

    if (group === 'noticia' && sub === 'publicar') {
      const scheduled = isoDate(interaction.options.getString('publicar_en'), 'Publicar en');
      const expiry = isoDate(interaction.options.getString('expira_en'), 'Expira en');
      if (scheduled && expiry && Date.parse(expiry) <= Date.parse(scheduled)) {
        throw new Error('La expiración debe ser posterior a la fecha de publicación.');
      }
      const imageUrl = await uploadNewsImage(interaction.options.getAttachment('imagen'));
      const result = await api('/v1/admin/news', {
        method: 'POST',
        body: JSON.stringify({
          title: interaction.options.getString('titulo', true).trim(),
          body: interaction.options.getString('texto', true).trim(),
          category: interaction.options.getString('categoria')?.trim() || 'Novedad',
          imageUrl,
          actionUrl: httpsUrl(interaction.options.getString('enlace'), 'El enlace'),
          publishedAt: scheduled || new Date().toISOString(),
          expiresAt: expiry || null,
        }),
      });
      await interaction.editReply(
        '✅ Noticia guardada. ID: `' + result.item.id + '`. ' +
        (scheduled && Date.parse(scheduled) > Date.now() ? 'Publicación programada.' : 'Publicada o lista para aparecer.') +
        (expiry ? ' Expira: ' + expiry : ' Sin fecha de expiración.'),
      );
      return;
    }

    if (group === 'noticia' && sub === 'editar') {
      const id = interaction.options.getString('id', true).trim();
      const payload = {};
      const title = interaction.options.getString('titulo');
      const body = interaction.options.getString('texto');
      const category = interaction.options.getString('categoria');
      const link = interaction.options.getString('enlace');
      const clearLink = interaction.options.getBoolean('quitar_enlace') === true;
      if (title !== null) payload.title = title.trim();
      if (body !== null) payload.body = body.trim();
      if (category !== null) payload.category = category.trim();
      if (link !== null && clearLink) throw new Error('Usa enlace o quitar_enlace, no ambos.');
      if (link !== null) payload.actionUrl = httpsUrl(link, 'El enlace');
      if (clearLink) payload.actionUrl = null;
      const scheduled = isoDate(interaction.options.getString('publicar_en'), 'Publicar en');
      const expiry = isoDate(interaction.options.getString('expira_en'), 'Expira en');
      if (scheduled) payload.publishedAt = scheduled;
      if (expiry !== undefined) payload.expiresAt = expiry;
      const attachment = interaction.options.getAttachment('imagen');
      if (attachment) payload.imageUrl = await uploadNewsImage(attachment);
      if (Object.keys(payload).length === 0) throw new Error('Indica al menos un campo que quieras cambiar.');
      await api('/v1/admin/news/' + encodeURIComponent(id), {
        method: 'PUT',
        body: JSON.stringify(payload),
      });
      await interaction.editReply('✅ Noticia `' + id + '` actualizada. Los campos no indicados se conservaron.');
      return;
    }

    if (group === 'noticia' && sub === 'listar') {
      const result = await api('/v1/admin/news');
      const items = (result.items || []).slice(0, 8);
      if (!items.length) return void await interaction.editReply('No hay noticias guardadas.');
      const lines = items.map((item) =>
        '**' + String(item.title).slice(0, 180) + '**\n' +
        'ID: `' + item.id + '` · ' + String(item.category || 'Novedad') + '\n' +
        'Publicación: ' + item.publishedAt +
        (item.expiresAt ? ' · Expira: ' + item.expiresAt : ' · Sin expiración'),
      );
      await interaction.editReply(lines.join('\n\n').slice(0, 1900));
      return;
    }

    if (group === 'noticia' && sub === 'eliminar') {
      const id = interaction.options.getString('id', true).trim();
      await api('/v1/admin/news/' + encodeURIComponent(id), { method: 'DELETE' });
      await interaction.editReply('🗑️ Noticia eliminada del feed de NEXO RED.');
      return;
    }

    if (group === 'version' && sub === 'publicar') {
      const platform = interaction.options.getString('plataforma', true);
      const version = interaction.options.getString('version', true).trim();
      const downloadUrl = httpsUrl(interaction.options.getString('descarga', true), 'La descarga');
      const buildNumber = interaction.options.getInteger('build', true);
      const releaseNotes = interaction.options.getString('notas') || '';
      if (!/^\d+\.\d+\.\d+(?:[-+][0-9A-Za-z.-]+)?$/.test(version)) {
        throw new Error('La versión debe seguir el formato semántico, por ejemplo 1.2.0.');
      }
      const result = await api('/v1/admin/releases/' + platform, {
        method: 'POST',
        body: JSON.stringify({ version, buildNumber, downloadUrl, releaseNotes }),
      });
      await interaction.editReply(
        '✅ Versión ' + result.manifest.version + ' (build ' + result.manifest.buildNumber +
        ') publicada para ' + platform + '.',
      );
    }
  } catch (error) {
    console.error('NEXO command failed:', error);
    const message = error.name === 'AbortError'
      ? 'La operación agotó el tiempo de espera.'
      : String(error.message || 'Error inesperado').slice(0, 700);
    await interaction.editReply('❌ No se pudo completar: ' + message).catch(() => {});
  }
});

client.on('error', (error) => console.error('Discord client error:', error));
process.on('unhandledRejection', (error) => console.error('Unhandled rejection:', error));

await client.login(process.env.DISCORD_TOKEN);

import 'dotenv/config';

import {
  Client,
  GatewayIntentBits,
  SlashCommandBuilder,
  PermissionFlagsBits,
} from 'discord.js';

const required = ['DISCORD_TOKEN', 'NEXO_CONTENT_API', 'NEXO_ADMIN_TOKEN'];
for (const key of required) {
  if (!process.env[key]) throw new Error('Missing environment variable: ' + key);
}

const apiBase = process.env.NEXO_CONTENT_API.replace(/\/+$/, '');
const headers = {
  authorization: 'Bearer ' + process.env.NEXO_ADMIN_TOKEN,
  'content-type': 'application/json',
};

async function api(path, options = {}) {
  const response = await fetch(apiBase + path, {
    ...options,
    headers: { ...headers, ...(options.headers ?? {}) },
  });
  const body = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(body.error || ('Content API HTTP ' + response.status));
  }
  return body;
}

async function uploadNewsImage(attachment) {
  if (!attachment) return null;
  const downloaded = await fetch(attachment.url);
  if (!downloaded.ok) throw new Error('Could not download the Discord image attachment.');
  const contentType = downloaded.headers.get('content-type')?.split(';')[0] || '';
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(contentType)) {
    throw new Error('The image must be JPEG, PNG or WebP.');
  }
  const bytes = await downloaded.arrayBuffer();
  if (bytes.byteLength === 0 || bytes.byteLength > 5 * 1024 * 1024) {
    throw new Error('The image must be 5 MB or smaller.');
  }
  const response = await fetch(apiBase + '/v1/admin/assets', {
    method: 'POST',
    headers: {
      authorization: headers.authorization,
      'content-type': contentType,
    },
    body: bytes,
  });
  const result = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(result.error || 'Could not store news image.');
  }
  return result.imageUrl;
}

const command = new SlashCommandBuilder()
  .setName('nexo')
  .setDescription('Publica noticias y versiones oficiales de NEXO RED.')
  .addSubcommandGroup((group) =>
    group.setName('noticia').setDescription('Administra noticias.')
      .addSubcommand((sub) => sub.setName('publicar').setDescription('Publica o programa una noticia.')
        .addStringOption((o) => o.setName('titulo').setDescription('Título').setMaxLength(180).setRequired(true))
        .addStringOption((o) => o.setName('texto').setDescription('Contenido del anuncio').setMaxLength(6000).setRequired(true))
        .addStringOption((o) => o.setName('categoria').setDescription('Categoría').setMaxLength(40))
        .addAttachmentOption((o) => o.setName('imagen').setDescription('Imagen adjunta para la noticia'))
        .addStringOption((o) => o.setName('enlace').setDescription('Enlace HTTPS opcional'))
        .addStringOption((o) => o.setName('publicar_en').setDescription('Fecha ISO-8601 opcional'))
        .addStringOption((o) => o.setName('expira_en').setDescription('Fecha ISO-8601 opcional')))
      .addSubcommand((sub) => sub.setName('editar').setDescription('Edita una noticia existente.')
        .addStringOption((o) => o.setName('id').setDescription('ID de la noticia').setRequired(true))
        .addStringOption((o) => o.setName('titulo').setDescription('Nuevo título').setMaxLength(180).setRequired(true))
        .addStringOption((o) => o.setName('texto').setDescription('Nuevo contenido').setMaxLength(6000).setRequired(true))
        .addStringOption((o) => o.setName('categoria').setDescription('Nueva categoría').setMaxLength(40))
        .addAttachmentOption((o) => o.setName('imagen').setDescription('Reemplazar imagen (opcional)'))
        .addStringOption((o) => o.setName('enlace').setDescription('Nuevo enlace HTTPS (opcional)')))
      .addSubcommand((sub) => sub.setName('listar').setDescription('Lista noticias y sus IDs.'))
      .addSubcommand((sub) => sub.setName('eliminar').setDescription('Elimina una noticia.')
        .addStringOption((o) => o.setName('id').setDescription('ID devuelto al publicar').setRequired(true))))
  .addSubcommandGroup((group) =>
    group.setName('version').setDescription('Publica la última versión.')
      .addSubcommand((sub) => sub.setName('publicar').setDescription('Publica una versión para una plataforma.')
        .addStringOption((o) => o.setName('plataforma').setDescription('Sistema operativo').setRequired(true)
          .addChoices(
            { name: 'Android', value: 'android' },
            { name: 'iPhone/iPad', value: 'ios' },
            { name: 'Windows', value: 'windows' },
            { name: 'Linux', value: 'linux' },
            { name: 'macOS', value: 'macos' },
            { name: 'Web', value: 'web' }))
        .addStringOption((o) => o.setName('version').setDescription('Ej. 0.2.0').setRequired(true))
        .addIntegerOption((o) => o.setName('build').setDescription('Número de compilación').setMinValue(1).setRequired(true))
        .addStringOption((o) => o.setName('descarga').setDescription('URL HTTPS del instalador').setRequired(true))
        .addStringOption((o) => o.setName('notas').setDescription('Notas de la versión').setMaxLength(12000))));

const client = new Client({ intents: [GatewayIntentBits.Guilds] });

client.once('ready', async () => {
  await client.application.commands.set([command.toJSON()]);
  console.log('NEXO RED publisher ready as ' + client.user.tag);
});

client.on('interactionCreate', async (interaction) => {
  if (!interaction.isChatInputCommand() || interaction.commandName !== 'nexo') return;
  if (!interaction.memberPermissions?.has(PermissionFlagsBits.Administrator)) {
    await interaction.reply({ content: 'Solo los administradores del servidor pueden publicar contenido oficial.', ephemeral: true });
    return;
  }
  await interaction.deferReply({ ephemeral: true });
  try {
    const group = interaction.options.getSubcommandGroup(true);
    const sub = interaction.options.getSubcommand(true);

    if (group === 'noticia' && sub === 'publicar') {
      const attachment = interaction.options.getAttachment('imagen');
      const imageUrl = await uploadNewsImage(attachment);
      const scheduled = interaction.options.getString('publicar_en');
      const expiry = interaction.options.getString('expira_en');
      const result = await api('/v1/admin/news', {
        method: 'POST',
        body: JSON.stringify({
          title: interaction.options.getString('titulo', true),
          body: interaction.options.getString('texto', true),
          category: interaction.options.getString('categoria') || 'Novedad',
          imageUrl,
          actionUrl: interaction.options.getString('enlace') || null,
          publishedAt: scheduled || new Date().toISOString(),
          expiresAt: expiry || null,
        }),
      });
      await interaction.editReply(
        'Noticia guardada. ID: ' + result.item.id + '. ' +
        (scheduled ? 'Publicación programada.' : 'Ya puede aparecer en la app.') +
        (expiry ? ' Expira: ' + expiry + '.' : ' Permanecerá hasta que la elimines.'),
      );
      return;
    }

    if (group === 'noticia' && sub === 'editar') {
      const id = interaction.options.getString('id', true);
      const attachment = interaction.options.getAttachment('imagen');
      const imageUrl = attachment ? await uploadNewsImage(attachment) : undefined;
      const payload = {
        title: interaction.options.getString('titulo', true),
        body: interaction.options.getString('texto', true),
        category: interaction.options.getString('categoria') || 'Novedad',
        ...(imageUrl ? { imageUrl } : {}),
      };
      await api('/v1/admin/news/' + encodeURIComponent(id), {
        method: 'PUT',
        body: JSON.stringify(payload),
      });
      await interaction.editReply('Noticia ' + id + ' actualizada.');
      return;
    }

    if (group === 'noticia' && sub === 'listar') {
      const result = await api('/v1/admin/news');
      const items = (result.items || []).slice(0, 8);
      if (items.length === 0) {
        await interaction.editReply('No hay noticias guardadas.');
      } else {
        const lines = items.map((item) =>
          'ID: ' + item.id + '\n' +
          item.title + ' [' + item.category + ']\n' +
          'Publicación: ' + item.publishedAt +
          (item.expiresAt ? ' · Expira: ' + item.expiresAt : ' · Sin expiración')
        );
        await interaction.editReply(lines.join('\n\n').slice(0, 1900));
      }
      return;
    }

    if (group === 'noticia' && sub === 'eliminar') {
      const id = interaction.options.getString('id', true);
      await api('/v1/admin/news/' + encodeURIComponent(id), { method: 'DELETE' });
      await interaction.editReply('Noticia eliminada del feed de NEXO RED.');
      return;
    }

    if (group === 'version' && sub === 'publicar') {
      const platform = interaction.options.getString('plataforma', true);
      const result = await api('/v1/admin/releases/' + platform, {
        method: 'POST',
        body: JSON.stringify({
          version: interaction.options.getString('version', true),
          buildNumber: interaction.options.getInteger('build', true),
          downloadUrl: interaction.options.getString('descarga', true),
          releaseNotes: interaction.options.getString('notas') || '',
        }),
      });
      await interaction.editReply(
        'Versión ' + result.manifest.version + ' publicada para ' + platform +
        '. Los usuarios compatibles recibirán el aviso opcional.',
      );
    }
  } catch (error) {
    console.error(error);
    await interaction.editReply('No se pudo publicar: ' + error.message);
  }
});

await client.login(process.env.DISCORD_TOKEN);

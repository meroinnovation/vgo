import {
  Body,
  Controller,
  Delete,
  Get,
  NotFoundException,
  Param,
  Post,
  Put,
  Query,
  Req,
  Res,
  UseGuards,
} from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { Response } from 'express';
import { assertValidStreamUrl, JwtAuthGuard, Roles, RolesGuard } from '../auth/jwt-rbac.guard';
import { DatabaseService } from '../database/database.service';

export interface ParsedM3uChannel {
  name: string;
  m3u8Url: string;
  logoUrl: string;
  categoryName: string;
  epgId: string;
  channelNumber: number;
  catchUpEnabled: boolean;
  catchUpHours: number;
  quality: string;
  duplicate: boolean;
}

export function parseM3uPlaylistText(rawText: string, existingUrls: Set<string>, startNum = 100): ParsedM3uChannel[] {
  const lines = rawText.split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
  const seen = new Set(Array.from(existingUrls).map((u) => u.toLowerCase()));
  const out: ParsedM3uChannel[] = [];
  let meta: Record<string, string> = {};
  let pendingName = '';
  let nextNum = startNum;

  for (const line of lines) {
    if (line.toUpperCase().startsWith('#EXTINF')) {
      meta = {};
      const regex = /([a-zA-Z0-9-]+)="([^"]*)"/g;
      let match: RegExpExecArray | null;
      while ((match = regex.exec(line)) !== null) {
        meta[match[1].toLowerCase()] = match[2];
      }
      const commaIdx = line.lastIndexOf(',');
      pendingName = commaIdx >= 0 ? line.slice(commaIdx + 1).trim() : meta['tvg-name'] || `Channel ${nextNum}`;
    } else if (!line.startsWith('#') && /^https?:\/\//i.test(line)) {
      const chNo = Number.parseInt(meta['tvg-chno'] || '', 10) || nextNum++;
      const name = pendingName || `Channel ${chNo}`;
      const catchDays = Number.parseInt(meta['catchup-days'] || '0', 10) || 0;
      const quality = /4k|uhd/i.test(name) ? '4K' : /fhd|1080/i.test(name) ? 'FHD' : /hd/i.test(name) ? 'HD' : 'SD';
      const dup = seen.has(line.toLowerCase());
      seen.add(line.toLowerCase());
      out.push({
        name,
        m3u8Url: line,
        logoUrl: meta['tvg-logo'] || '',
        categoryName: meta['group-title'] || 'Imported',
        epgId: meta['tvg-id'] || `epg_${chNo}`,
        channelNumber: chNo,
        catchUpEnabled: catchDays > 0,
        catchUpHours: catchDays * 24,
        quality,
        duplicate: dup,
      });
      meta = {};
      pendingName = '';
    }
  }
  return out;
}

@ApiTags('Channels & M3U')
@Controller('api')
export class ChannelsController {
  constructor(private readonly db: DatabaseService) {}

  @Get('channels')
  async listChannels(@Query('category') category?: string, @Query('search') search?: string, @Query('activeOnly') activeOnly?: string) {
    const cacheKey = `channels:${category || 'all'}:${search || ''}:${activeOnly || 'false'}`;
    const cached = await this.db.cacheGet(cacheKey);
    if (cached) return cached;

    const conditions: string[] = [];
    const params: unknown[] = [];
    if (activeOnly === 'true') {
      conditions.push('enabled = TRUE AND visible = TRUE');
    }
    if (category && category !== 'All') {
      params.push(category);
      conditions.push(`LOWER(category_name) = LOWER($${params.length})`);
    }
    if (search) {
      params.push(`%${search}%`);
      conditions.push(`(name ILIKE $${params.length} OR channel_number::text ILIKE $${params.length} OR category_name ILIKE $${params.length})`);
    }
    const where = conditions.length > 0 ? `WHERE ${conditions.join(' AND ')}` : '';
    const res = await this.db.query(
      `SELECT * FROM channels ${where} ORDER BY pinned DESC, sort_order ASC, channel_number ASC`,
      params,
    );
    await this.db.cacheSet(cacheKey, res.rows, 30);
    return res.rows;
  }

  @Post('channels')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'CHANNEL_MANAGER', 'CONTENT_MANAGER')
  @ApiBearerAuth()
  async createChannel(@Body() body: Record<string, any>, @Req() req: { user: { email: string; role: string } }) {
    const m3u8Url = (body.m3u8Url || body.m3u8_url || body.m3uUrl || '').trim();
    assertValidStreamUrl(m3u8Url, 'm3u8Url');
    if (body.m3uUrl) assertValidStreamUrl(body.m3uUrl, 'm3uUrl');

    const code = body.channelCode || `ch_${Date.now()}_${Math.floor(Math.random() * 1000)}`;
    const res = await this.db.query(
      `INSERT INTO channels (
        channel_code, channel_number, name, logo_url, banner_url, description,
        category_name, m3u_url, m3u8_url, backup_urls, epg_id, quality,
        country, language, sort_order, enabled, catch_up_enabled, catch_up_hours, locked
      ) VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10::jsonb,$11,$12,$13,$14,$15,$16,$17,$18,$19)
      RETURNING *`,
      [
        code,
        Number(body.channelNumber ?? body.channel_number ?? 100),
        body.name,
        body.logoUrl || '',
        body.bannerUrl || '',
        body.description || '',
        body.categoryName || 'General',
        body.m3uUrl || m3u8Url,
        m3u8Url,
        JSON.stringify(Array.isArray(body.backupUrls) ? body.backupUrls : []),
        body.epgId || `epg_${code}`,
        body.quality || 'HD',
        body.country || 'Nepal',
        body.language || 'Nepali',
        Number(body.sortOrder ?? 0),
        body.enabled ?? true,
        body.catchUpEnabled ?? false,
        Number(body.catchUpHours ?? 24),
        body.locked ?? false,
      ],
    );
    await this.db.query(
      'INSERT INTO audit_logs (actor_email, actor_role, action, target) VALUES ($1,$2,$3,$4)',
      [req.user.email, req.user.role, 'CREATE_CHANNEL', body.name],
    );
    await this.db.cacheInvalidate('channels:*');
    return res.rows[0];
  }

  @Put('channels/:id')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'CHANNEL_MANAGER', 'CONTENT_MANAGER')
  @ApiBearerAuth()
  async updateSingleChannel(
    @Param('id') id: string,
    @Body() body: Record<string, any>,
    @Req() req: { user: { email: string; role: string } },
  ) {
    // Strictly updates ONLY the target channel row WHERE id = $1 so sibling channels are untouched.
    const existingRes = await this.db.query('SELECT * FROM channels WHERE id = $1', [id]);
    if (existingRes.rowCount === 0) throw new NotFoundException('Channel not found');
    const current = existingRes.rows[0];

    const nextM3u8 = (body.m3u8Url ?? current.m3u8_url).trim();
    assertValidStreamUrl(nextM3u8, 'm3u8Url');
    const prevUrls: string[] = Array.isArray(current.previous_urls) ? current.previous_urls : [];
    const updatedHistory =
      nextM3u8 !== current.m3u8_url ? [current.m3u8_url, ...prevUrls.filter((u) => u !== current.m3u8_url)].slice(0, 5) : prevUrls;

    const updated = await this.db.query(
      `UPDATE channels SET
        name = $2,
        channel_number = $3,
        logo_url = $4,
        description = $5,
        category_name = $6,
        m3u_url = $7,
        m3u8_url = $8,
        backup_urls = $9::jsonb,
        previous_urls = $10::jsonb,
        epg_id = $11,
        quality = $12,
        country = $13,
        language = $14,
        sort_order = $15,
        enabled = $16,
        updated_at = NOW()
      WHERE id = $1
      RETURNING *`,
      [
        id,
        body.name ?? current.name,
        Number(body.channelNumber ?? current.channel_number),
        body.logoUrl ?? current.logo_url,
        body.description ?? current.description,
        body.categoryName ?? current.category_name,
        body.m3uUrl ?? current.m3u_url,
        nextM3u8,
        JSON.stringify(body.backupUrls ?? current.backup_urls),
        JSON.stringify(updatedHistory),
        body.epgId ?? current.epg_id,
        body.quality ?? current.quality,
        body.country ?? current.country,
        body.language ?? current.language,
        Number(body.sortOrder ?? current.sort_order),
        body.enabled ?? current.enabled,
      ],
    );
    await this.db.query(
      'INSERT INTO audit_logs (actor_email, actor_role, action, target) VALUES ($1,$2,$3,$4)',
      [req.user.email, req.user.role, 'UPDATE_CHANNEL', `${id}:${updated.rows[0].name}`],
    );
    await this.db.cacheInvalidate('channels:*');
    return updated.rows[0];
  }

  @Delete('channels/:id')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'CHANNEL_MANAGER')
  @ApiBearerAuth()
  async deleteChannel(@Param('id') id: string, @Req() req: { user: { email: string; role: string } }) {
    const res = await this.db.query('DELETE FROM channels WHERE id = $1 RETURNING id, name', [id]);
    if (res.rowCount === 0) throw new NotFoundException('Channel not found');
    await this.db.query(
      'INSERT INTO audit_logs (actor_email, actor_role, action, target) VALUES ($1,$2,$3,$4)',
      [req.user.email, req.user.role, 'DELETE_CHANNEL', res.rows[0].name],
    );
    await this.db.cacheInvalidate('channels:*');
    return { deleted: true, id };
  }

  @Post('channels/:id/test-stream')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'CHANNEL_MANAGER')
  @ApiBearerAuth()
  async testStream(@Param('id') id: string) {
    const res = await this.db.query('SELECT * FROM channels WHERE id = $1', [id]);
    if (res.rowCount === 0) throw new NotFoundException('Channel not found');
    const ch = res.rows[0];
    const start = Date.now();
    let status = 'OFFLINE';
    try {
      const response = await fetch(ch.m3u8_url, { method: 'GET', signal: AbortSignal.timeout(5000) });
      status = response.ok ? 'ONLINE' : 'DEGRADED';
    } catch {
      status = 'OFFLINE';
    }
    const latency = Date.now() - start;
    await this.db.query('UPDATE channels SET health_status = $2, last_latency_ms = $3 WHERE id = $1', [id, status, latency]);
    await this.db.cacheInvalidate('channels:*');
    return { id, status, latencyMs: latency };
  }

  @Post('playlists/import')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'CHANNEL_MANAGER')
  @ApiBearerAuth()
  async importM3u(
    @Body() body: { name: string; sourceType?: string; sourceUrl?: string; rawContent?: string },
    @Req() req: { user: { email: string; role: string } },
  ) {
    let raw = body.rawContent || '';
    if (!raw && body.sourceUrl) {
      assertValidStreamUrl(body.sourceUrl, 'sourceUrl');
      const resp = await fetch(body.sourceUrl, { signal: AbortSignal.timeout(10000) });
      raw = await resp.text();
    }
    const existing = await this.db.query<{ m3u8_url: string }>('SELECT m3u8_url FROM channels');
    const existingUrls = new Set(existing.rows.map((r) => r.m3u8_url));
    const parsed = parseM3uPlaylistText(raw, existingUrls);
    let inserted = 0;
    let duplicates = 0;

    for (const item of parsed) {
      if (item.duplicate) {
        duplicates += 1;
        continue;
      }
      await this.db.query(
        `INSERT INTO channels (channel_code, channel_number, name, logo_url, category_name, m3u_url, m3u8_url, epg_id, quality, catch_up_enabled, catch_up_hours)
         VALUES ($1,$2,$3,$4,$5,$6,$6,$7,$8,$9,$10)`,
        [
          `m3u_${Date.now()}_${inserted}`,
          item.channelNumber,
          item.name,
          item.logoUrl,
          item.categoryName,
          item.m3u8Url,
          item.epgId,
          item.quality,
          item.catchUpEnabled,
          item.catchUpHours,
        ],
      );
      inserted += 1;
    }

    const playlist = await this.db.query(
      `INSERT INTO playlists (name, source_type, source_url, channel_count, duplicate_count, last_synced_at)
       VALUES ($1,$2,$3,$4,$5,NOW()) RETURNING *`,
      [body.name || 'Imported Playlist', body.sourceType || 'FILE', body.sourceUrl || '', inserted, duplicates],
    );
    await this.db.query(
      'INSERT INTO audit_logs (actor_email, actor_role, action, target) VALUES ($1,$2,$3,$4)',
      [req.user.email, req.user.role, 'IMPORT_M3U', `${inserted} channels (${duplicates} dups)`],
    );
    await this.db.cacheInvalidate('channels:*');
    return { playlist: playlist.rows[0], inserted, duplicates };
  }

  @Get('playlists/export')
  async exportM3u(@Res() res: Response) {
    const channels = await this.db.query('SELECT * FROM channels WHERE enabled = TRUE ORDER BY sort_order ASC, channel_number ASC');
    const lines = ['#EXTM3U'];
    for (const ch of channels.rows) {
      lines.push(`#EXTINF:-1 tvg-id="${ch.epg_id}" tvg-chno="${ch.channel_number}" tvg-logo="${ch.logo_url}" group-title="${ch.category_name}",${ch.name}`);
      lines.push(ch.m3u8_url);
    }
    res.setHeader('Content-Type', 'application/x-mpegurl');
    res.send(lines.join('\n'));
  }
}

import { Body, Controller, Delete, Get, Param, Post, Put, Query, Req, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { assertValidStreamUrl, JwtAuthGuard, Roles, RolesGuard } from '../auth/jwt-rbac.guard';
import { DatabaseService } from '../database/database.service';

@ApiTags('VOD Movies & TV Series')
@Controller('api')
export class VodController {
  constructor(private readonly db: DatabaseService) {}

  @Get('vod/movies')
  async listMovies(@Query('genre') genre?: string, @Query('search') search?: string) {
    const params: unknown[] = [];
    const conditions: string[] = ['published = TRUE'];
    if (genre && genre !== 'All') {
      params.push(genre);
      conditions.push(`LOWER(genre) = LOWER($${params.length})`);
    }
    if (search) {
      params.push(`%${search}%`);
      conditions.push(`(title ILIKE $${params.length} OR description ILIKE $${params.length})`);
    }
    const res = await this.db.query(
      `SELECT * FROM movies WHERE ${conditions.join(' AND ')} ORDER BY featured DESC, created_at DESC`,
      params,
    );
    return res.rows;
  }

  @Post('vod/movies')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'VOD_MANAGER', 'CONTENT_MANAGER')
  @ApiBearerAuth()
  async createMovie(@Body() body: Record<string, any>) {
    assertValidStreamUrl(body.streamUrl, 'streamUrl');
    if (body.trailerUrl) assertValidStreamUrl(body.trailerUrl, 'trailerUrl');
    const res = await this.db.query(
      `INSERT INTO movies (
        title, poster_url, thumbnail_url, description, genre, release_year,
        duration_minutes, rating, age_rating, stream_url, backup_stream_url,
        trailer_url, subtitle_url, audio_language, collection_name, featured, trending
      ) VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14,$15,$16,$17) RETURNING *`,
      [
        body.title,
        body.posterUrl || '',
        body.thumbnailUrl || '',
        body.description || '',
        body.genre || 'Drama',
        Number(body.releaseYear ?? 2025),
        Number(body.durationMinutes ?? 120),
        Number(body.rating ?? 8.0),
        body.ageRating || 'PG',
        body.streamUrl,
        body.backupStreamUrl || '',
        body.trailerUrl || '',
        body.subtitleUrl || '',
        body.audioLanguage || 'Nepali',
        body.collectionName || 'VGO Cinema',
        body.featured ?? false,
        body.trending ?? false,
      ],
    );
    return res.rows[0];
  }

  @Put('vod/movies/:id')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'VOD_MANAGER', 'CONTENT_MANAGER')
  @ApiBearerAuth()
  async updateMovie(@Param('id') id: string, @Body() body: Record<string, any>) {
    if (body.streamUrl) assertValidStreamUrl(body.streamUrl, 'streamUrl');
    const res = await this.db.query(
      `UPDATE movies SET
        title = COALESCE($2, title),
        description = COALESCE($3, description),
        genre = COALESCE($4, genre),
        stream_url = COALESCE($5, stream_url),
        featured = COALESCE($6, featured),
        updated_at = NOW()
      WHERE id = $1 RETURNING *`,
      [id, body.title, body.description, body.genre, body.streamUrl, body.featured],
    );
    return res.rows[0];
  }

  @Delete('vod/movies/:id')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'VOD_MANAGER')
  @ApiBearerAuth()
  async deleteMovie(@Param('id') id: string) {
    await this.db.query('DELETE FROM movies WHERE id = $1', [id]);
    return { deleted: true, id };
  }

  @Get('vod/series')
  async listSeries() {
    const seriesRes = await this.db.query('SELECT * FROM series WHERE published = TRUE ORDER BY created_at DESC');
    const episodesRes = await this.db.query('SELECT * FROM episodes ORDER BY season_number ASC, episode_number ASC');
    return { series: seriesRes.rows, episodes: episodesRes.rows };
  }

  @Post('vod/series')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'VOD_MANAGER')
  @ApiBearerAuth()
  async createSeries(@Body() body: Record<string, any>) {
    const res = await this.db.query(
      `INSERT INTO series (title, poster_url, backdrop_url, description, genre, release_year, collection_name, featured)
       VALUES ($1,$2,$3,$4,$5,$6,$7,$8) RETURNING *`,
      [
        body.title,
        body.posterUrl || '',
        body.backdropUrl || '',
        body.description || '',
        body.genre || 'Drama',
        Number(body.releaseYear ?? 2025),
        body.collectionName || 'VGO Originals',
        body.featured ?? false,
      ],
    );
    return res.rows[0];
  }

  @Post('vod/series/:seriesId/episodes')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'VOD_MANAGER')
  @ApiBearerAuth()
  async addEpisode(@Param('seriesId') seriesId: string, @Body() body: Record<string, any>) {
    assertValidStreamUrl(body.streamUrl, 'streamUrl');
    const res = await this.db.query(
      `INSERT INTO episodes (series_id, season_number, episode_number, title, description, thumbnail_url, stream_url, duration_minutes)
       VALUES ($1,$2,$3,$4,$5,$6,$7,$8) RETURNING *`,
      [
        seriesId,
        Number(body.seasonNumber ?? 1),
        Number(body.episodeNumber ?? 1),
        body.title,
        body.description || '',
        body.thumbnailUrl || '',
        body.streamUrl,
        Number(body.durationMinutes ?? 45),
      ],
    );
    return res.rows[0];
  }

  @Post('watch-history')
  @UseGuards(JwtAuthGuard)
  @ApiBearerAuth()
  async upsertHistory(@Req() req: { user: { sub: string } }, @Body() body: Record<string, any>) {
    const res = await this.db.query(
      `INSERT INTO watch_history (user_id, content_id, content_type, title, poster_url, stream_url, position_ms, duration_ms, updated_at)
       VALUES ($1,$2,$3,$4,$5,$6,$7,$8,NOW())
       ON CONFLICT (user_id, content_id) DO UPDATE SET
         position_ms = EXCLUDED.position_ms,
         duration_ms = EXCLUDED.duration_ms,
         updated_at = NOW()
       RETURNING *`,
      [
        req.user.sub,
        body.contentId,
        body.contentType || 'MOVIE',
        body.title || '',
        body.posterUrl || '',
        body.streamUrl || '',
        Number(body.positionMs ?? 0),
        Number(body.durationMs ?? 0),
      ],
    );
    return res.rows[0];
  }

  @Get('favorites')
  @UseGuards(JwtAuthGuard)
  @ApiBearerAuth()
  async listFavorites(@Req() req: { user: { sub: string } }) {
    const res = await this.db.query('SELECT * FROM favorites WHERE user_id = $1 ORDER BY created_at DESC', [req.user.sub]);
    return res.rows;
  }

  @Post('favorites')
  @UseGuards(JwtAuthGuard)
  @ApiBearerAuth()
  async addFavorite(@Req() req: { user: { sub: string } }, @Body() body: Record<string, any>) {
    const res = await this.db.query(
      `INSERT INTO favorites (user_id, item_id, item_type, title, image_url)
       VALUES ($1,$2,$3,$4,$5) ON CONFLICT (user_id, item_id) DO NOTHING RETURNING *`,
      [req.user.sub, body.itemId, body.itemType || 'LIVE', body.title || '', body.imageUrl || ''],
    );
    return res.rows[0] || { ok: true };
  }
}

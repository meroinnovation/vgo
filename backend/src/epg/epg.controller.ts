import { Body, Controller, Get, Post, Query, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { JwtAuthGuard, Roles, RolesGuard } from '../auth/jwt-rbac.guard';
import { DatabaseService } from '../database/database.service';

@ApiTags('EPG Program Guide')
@Controller('api/epg')
export class EpgController {
  constructor(private readonly db: DatabaseService) {}

  @Get()
  async listEpg(@Query('channelEpgId') channelEpgId?: string) {
    if (channelEpgId) {
      const res = await this.db.query(
        'SELECT * FROM epg_programs WHERE channel_epg_id = $1 ORDER BY start_time ASC',
        [channelEpgId],
      );
      return res.rows;
    }
    const res = await this.db.query('SELECT * FROM epg_programs ORDER BY start_time ASC LIMIT 250');
    return res.rows;
  }

  @Post()
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'CHANNEL_MANAGER', 'CONTENT_MANAGER')
  @ApiBearerAuth()
  async createSlot(@Body() body: Record<string, any>) {
    const start = body.startTime ? new Date(body.startTime) : new Date();
    const end = body.endTime ? new Date(body.endTime) : new Date(start.getTime() + 3600_000);
    const res = await this.db.query(
      `INSERT INTO epg_programs (channel_epg_id, channel_name, title, description, category, start_time, end_time, catch_up_available)
       VALUES ($1,$2,$3,$4,$5,$6,$7,$8) RETURNING *`,
      [
        body.channelEpgId,
        body.channelName || body.channelEpgId,
        body.title,
        body.description || '',
        body.category || 'General',
        start,
        end,
        body.catchUpAvailable ?? true,
      ],
    );
    return res.rows[0];
  }
}

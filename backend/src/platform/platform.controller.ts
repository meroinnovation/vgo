import { Body, Controller, Delete, Get, Param, Patch, Post, Put, Req, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { JwtAuthGuard, Roles, RolesGuard } from '../auth/jwt-rbac.guard';
import { DatabaseService } from '../database/database.service';

@ApiTags('Platform Admin, Users & Billing')
@Controller('api')
export class PlatformController {
  constructor(private readonly db: DatabaseService) {}

  @Get('health')
  async health() {
    await this.db.query('SELECT 1');
    return {
      status: 'ok',
      service: 'vgo-iptv-backend',
      postgres: 'connected',
      redis: this.db.redis?.status || 'disabled',
      timestamp: new Date().toISOString(),
    };
  }

  @Get('admin/stats')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'FINANCE_MANAGER', 'SUPPORT', 'CHANNEL_MANAGER')
  @ApiBearerAuth()
  async stats() {
    const [ch, activeCh, mov, ser, usr, subs, srv] = await Promise.all([
      this.db.query('SELECT COUNT(*)::int AS c FROM channels'),
      this.db.query('SELECT COUNT(*)::int AS c FROM channels WHERE enabled = TRUE'),
      this.db.query('SELECT COUNT(*)::int AS c FROM movies'),
      this.db.query('SELECT COUNT(*)::int AS c FROM series'),
      this.db.query('SELECT COUNT(*)::int AS c FROM users'),
      this.db.query("SELECT COUNT(*)::int AS c FROM subscriptions WHERE payment_status = 'PAID' AND expires_at > NOW()"),
      this.db.query("SELECT COUNT(*)::int AS c FROM media_servers WHERE status = 'ONLINE'"),
    ]);
    return {
      totalChannels: ch.rows[0].c,
      activeChannels: activeCh.rows[0].c,
      totalMovies: mov.rows[0].c,
      totalSeries: ser.rows[0].c,
      totalUsers: usr.rows[0].c,
      activeSubscriptions: subs.rows[0].c,
      onlineServers: srv.rows[0].c,
      serverStatus: 'HEALTHY',
    };
  }

  @Get('categories')
  async categories() {
    const res = await this.db.query('SELECT * FROM channel_categories ORDER BY sort_order ASC');
    return res.rows;
  }

  @Post('categories')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'CHANNEL_MANAGER')
  @ApiBearerAuth()
  async createCategory(@Body() body: { name: string; type?: string; sortOrder?: number }) {
    const res = await this.db.query(
      'INSERT INTO channel_categories (name, type, sort_order) VALUES ($1,$2,$3) RETURNING *',
      [body.name, body.type || 'LIVE', Number(body.sortOrder ?? 0)],
    );
    return res.rows[0];
  }

  @Get('users')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'SUPPORT', 'RESELLER')
  @ApiBearerAuth()
  async listUsers() {
    const res = await this.db.query('SELECT * FROM users ORDER BY created_at DESC');
    return res.rows;
  }

  @Post('users')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'RESELLER')
  @ApiBearerAuth()
  async createUser(@Body() body: Record<string, any>) {
    const res = await this.db.query(
      `INSERT INTO users (email, display_name, max_devices, concurrent_limit, preferred_language)
       VALUES ($1,$2,$3,$4,$5) RETURNING *`,
      [
        body.email.toLowerCase(),
        body.displayName || '',
        Number(body.maxDevices ?? 4),
        Number(body.concurrentLimit ?? 2),
        body.preferredLanguage || 'en',
      ],
    );
    return res.rows[0];
  }

  @Put('users/:id')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'SUPPORT')
  @ApiBearerAuth()
  async updateUser(@Param('id') id: string, @Body() body: Record<string, any>) {
    const res = await this.db.query(
      `UPDATE users SET
        display_name = COALESCE($2, display_name),
        max_devices = COALESCE($3, max_devices),
        is_blocked = COALESCE($4, is_blocked),
        updated_at = NOW()
      WHERE id = $1 RETURNING *`,
      [id, body.displayName, body.maxDevices, body.isBlocked],
    );
    return res.rows[0];
  }

  @Patch('users/:id/block')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'SUPPORT')
  @ApiBearerAuth()
  async toggleBlockUser(@Param('id') id: string, @Body() body: { blocked: boolean }) {
    const res = await this.db.query(
      'UPDATE users SET is_blocked = $2, updated_at = NOW() WHERE id = $1 RETURNING *',
      [id, Boolean(body.blocked)],
    );
    return res.rows[0];
  }

  @Delete('users/:id')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN')
  @ApiBearerAuth()
  async deleteUser(@Param('id') id: string) {
    await this.db.query('DELETE FROM users WHERE id = $1', [id]);
    return { deleted: true, id };
  }

  @Get('packages')
  async listPackages() {
    const res = await this.db.query('SELECT * FROM packages ORDER BY duration_days ASC');
    return res.rows;
  }

  @Post('packages')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'FINANCE_MANAGER')
  @ApiBearerAuth()
  async createPackage(@Body() body: Record<string, any>) {
    const res = await this.db.query(
      `INSERT INTO packages (plan_code, name, duration_days, price_usd, max_devices, concurrent_streams, description)
       VALUES ($1,$2,$3,$4,$5,$6,$7) RETURNING *`,
      [
        body.planCode,
        body.name,
        Number(body.durationDays ?? 30),
        Number(body.priceUsd ?? 9.99),
        Number(body.maxDevices ?? 4),
        Number(body.concurrentStreams ?? 2),
        body.description || '',
      ],
    );
    return res.rows[0];
  }

  @Post('subscriptions')
  @UseGuards(JwtAuthGuard)
  @ApiBearerAuth()
  async createSubscription(@Req() req: { user: { sub: string } }, @Body() body: { userId?: string; packageId: string; paymentMethod?: string }) {
    const pkgRes = await this.db.query('SELECT * FROM packages WHERE id = $1', [body.packageId]);
    const pkg = pkgRes.rows[0];
    const targetUserId = body.userId || req.user.sub;
    const expiresAt = new Date(Date.now() + (pkg?.duration_days || 30) * 86_400_000);
    const invoice = `INV-${Date.now()}`;
    const res = await this.db.query(
      `INSERT INTO subscriptions (user_id, package_id, package_name, amount_usd, payment_method, payment_status, invoice_number, expires_at)
       VALUES ($1,$2,$3,$4,$5,'PAID',$6,$7) RETURNING *`,
      [targetUserId, pkg?.id || null, pkg?.name || 'Custom Plan', pkg?.price_usd || 0, body.paymentMethod || 'STRIPE_CARD', invoice, expiresAt],
    );
    return res.rows[0];
  }

  @Get('notifications')
  async notifications() {
    const res = await this.db.query('SELECT * FROM notifications ORDER BY created_at DESC LIMIT 50');
    return res.rows;
  }

  @Post('notifications')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN', 'SUPPORT')
  @ApiBearerAuth()
  async sendNotification(@Body() body: { title: string; body: string; type?: string; targetGroup?: string }) {
    const res = await this.db.query(
      'INSERT INTO notifications (title, body, type, target_group) VALUES ($1,$2,$3,$4) RETURNING *',
      [body.title, body.body, body.type || 'BROADCAST', body.targetGroup || 'ALL'],
    );
    return res.rows[0];
  }

  @Get('audit-logs')
  @UseGuards(JwtAuthGuard, RolesGuard)
  @Roles('ADMIN')
  @ApiBearerAuth()
  async auditLogs() {
    const res = await this.db.query('SELECT * FROM audit_logs ORDER BY created_at DESC LIMIT 100');
    return res.rows;
  }
}

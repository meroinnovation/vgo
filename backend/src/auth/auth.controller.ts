import { Body, Controller, Get, Post, Req, UnauthorizedException, UseGuards } from '@nestjs/common';
import { JwtService } from '@nestjs/jwt';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import * as bcrypt from 'bcryptjs';
import { DatabaseService } from '../database/database.service';
import { JwtAuthGuard } from './jwt-rbac.guard';

@ApiTags('Auth')
@Controller('api/auth')
export class AuthController {
  constructor(
    private readonly db: DatabaseService,
    private readonly jwt: JwtService,
  ) {}

  @Post('admin/login')
  async adminLogin(@Body() body: { email: string; password: string }) {
    const email = (body.email || '').trim().toLowerCase();
    const res = await this.db.query(
      'SELECT id, email, password_hash, full_name, role, permissions, is_active FROM admin_users WHERE LOWER(email) = $1',
      [email],
    );
    const admin = res.rows[0];
    if (!admin || !admin.is_active) {
      throw new UnauthorizedException('Invalid credentials');
    }
    const ok = await bcrypt.compare(body.password || '', admin.password_hash);
    if (!ok) {
      throw new UnauthorizedException('Invalid credentials');
    }
    await this.db.query('UPDATE admin_users SET last_login_at = NOW() WHERE id = $1', [admin.id]);
    const token = await this.jwt.signAsync({
      sub: admin.id,
      email: admin.email,
      role: admin.role,
      permissions: admin.permissions,
    });
    return {
      accessToken: token,
      admin: {
        id: admin.id,
        email: admin.email,
        fullName: admin.full_name,
        role: admin.role,
        permissions: admin.permissions,
      },
    };
  }

  @Post('subscriber/token')
  async subscriberSession(@Body() body: { googleUid: string; email: string; displayName?: string }) {
    const email = (body.email || '').trim().toLowerCase();
    if (!email) throw new UnauthorizedException('Email required');
    const existing = await this.db.query('SELECT * FROM users WHERE LOWER(email) = $1', [email]);
    let user = existing.rows[0];
    if (!user) {
      const inserted = await this.db.query(
        `INSERT INTO users (google_uid, email, display_name, last_login_at)
         VALUES ($1, $2, $3, NOW()) RETURNING *`,
        [body.googleUid || null, email, body.displayName || email.split('@')[0]],
      );
      user = inserted.rows[0];
    } else {
      await this.db.query('UPDATE users SET last_login_at = NOW() WHERE id = $1', [user.id]);
    }
    if (user.is_blocked) {
      throw new UnauthorizedException('Account suspended by administrator');
    }
    const token = await this.jwt.signAsync({
      sub: user.id,
      email: user.email,
      role: 'SUBSCRIBER',
    });
    return { accessToken: token, user };
  }

  @Get('me')
  @UseGuards(JwtAuthGuard)
  @ApiBearerAuth()
  me(@Req() req: { user: unknown }) {
    return { user: req.user };
  }
}

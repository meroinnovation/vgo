import { Injectable, Logger, OnModuleDestroy, OnModuleInit } from '@nestjs/common';
import * as fs from 'fs';
import * as path from 'path';
import { Pool, QueryResult, QueryResultRow } from 'pg';
import Redis from 'ioredis';
import * as bcrypt from 'bcryptjs';

@Injectable()
export class DatabaseService implements OnModuleInit, OnModuleDestroy {
  private readonly logger = new Logger(DatabaseService.name);
  public readonly pool: Pool;
  public readonly redis: Redis | null;

  constructor() {
    this.pool = new Pool({
      connectionString: process.env.DATABASE_URL || 'postgres://vgo:vgo_secret_pass@localhost:5432/vgo_iptv',
      max: 20,
    });
    const redisUrl = process.env.REDIS_URL;
    this.redis = redisUrl
      ? new Redis(redisUrl, { lazyConnect: true, maxRetriesPerRequest: 1 })
      : null;
  }

  async onModuleInit() {
    if (this.redis) {
      await this.redis.connect().catch((err) => {
        this.logger.warn(`Redis optional cache unavailable: ${err.message}`);
      });
    }
    await this.runMigrations();
    await this.ensureDefaultSeed();
  }

  async onModuleDestroy() {
    await this.pool.end();
    if (this.redis) {
      await this.redis.quit().catch(() => undefined);
    }
  }

  async query<T extends QueryResultRow = any>(sql: string, params: unknown[] = []): Promise<QueryResult<T>> {
    return this.pool.query<T>(sql, params);
  }

  async cacheGet<T>(key: string): Promise<T | null> {
    if (!this.redis || this.redis.status !== 'ready') return null;
    try {
      const raw = await this.redis.get(key);
      return raw ? (JSON.parse(raw) as T) : null;
    } catch {
      return null;
    }
  }

  async cacheSet(key: string, value: unknown, ttlSeconds = 60): Promise<void> {
    if (!this.redis || this.redis.status !== 'ready') return;
    await this.redis.set(key, JSON.stringify(value), 'EX', ttlSeconds).catch(() => undefined);
  }

  async cacheInvalidate(pattern: string): Promise<void> {
    if (!this.redis || this.redis.status !== 'ready') return;
    const keys = await this.redis.keys(pattern).catch(() => []);
    if (keys.length > 0) {
      await this.redis.del(...keys).catch(() => undefined);
    }
  }

  private async runMigrations() {
    const migrationPath = path.resolve(process.cwd(), 'migrations', '001_initial_schema.sql');
    if (fs.existsSync(migrationPath)) {
      const sql = fs.readFileSync(migrationPath, 'utf8');
      await this.pool.query(sql);
      this.logger.log('Applied PostgreSQL schema migration 001_initial_schema.sql');
    }
  }

  private async ensureDefaultSeed() {
    const adminEmail = process.env.DEFAULT_ADMIN_EMAIL || 'admin@vgo.iptv';
    const adminPassword = process.env.DEFAULT_ADMIN_PASSWORD || 'ChangeMeNow123!';
    const existingAdmin = await this.query('SELECT id FROM admin_users WHERE email = $1', [adminEmail]);
    if (existingAdmin.rowCount === 0) {
      const hash = await bcrypt.hash(adminPassword, 10);
      await this.query(
        `INSERT INTO admin_users (email, password_hash, full_name, role, permissions)
         VALUES ($1, $2, 'VGO Super Admin', 'SUPER_ADMIN', '["ALL"]'::jsonb)`,
        [adminEmail, hash],
      );
    }

    const pkgCount = await this.query<{ count: string }>('SELECT COUNT(*)::text AS count FROM packages');
    if (Number(pkgCount.rows[0]?.count || 0) === 0) {
      await this.query(`
        INSERT INTO packages (plan_code, name, duration_days, price_usd, max_devices, concurrent_streams, description)
        VALUES
          ('TRIAL', '7-Day Free Trial', 7, 0.00, 2, 1, 'Full Live TV + HD VOD preview for 7 days'),
          ('MONTHLY', 'Monthly Premium 4K', 30, 9.99, 4, 2, 'All Live TV, 4K Sports, Catch-Up & VOD Cinema'),
          ('QUARTERLY', '3-Month Value Pack', 90, 24.99, 4, 3, 'Save 17% on quarterly Live TV + VOD'),
          ('HALF_YEARLY', '6-Month Family Pack', 180, 44.99, 5, 4, 'Multi-room family streaming with Kids profiles'),
          ('YEARLY', 'Yearly Ultra VIP', 365, 79.99, 6, 4, 'Best annual value with priority 4K CDN routing')
      `);
    }
  }
}

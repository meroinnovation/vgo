import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { fileURLToPath } from 'node:url';

const migrationPath = fileURLToPath(new URL('../migrations/001_initial_schema.sql', import.meta.url));
const channelsCtrlPath = fileURLToPath(new URL('../src/channels/channels.controller.ts', import.meta.url));

test('PostgreSQL initial migration defines all required IPTV platform tables', () => {
  const sql = fs.readFileSync(migrationPath, 'utf8');
  const requiredTables = [
    'admin_users',
    'users',
    'channel_categories',
    'channels',
    'playlists',
    'epg_programs',
    'movies',
    'series',
    'episodes',
    'packages',
    'subscriptions',
    'devices',
    'watch_history',
    'favorites',
  ];
  for (const tbl of requiredTables) {
    assert.match(sql, new RegExp(`CREATE TABLE IF NOT EXISTS ${tbl}\\b`), `Missing table ${tbl}`);
  }
});

test('Channels table enforces individual m3u8_url and backup_urls isolation', () => {
  const sql = fs.readFileSync(migrationPath, 'utf8');
  assert.match(sql, /m3u_url TEXT/);
  assert.match(sql, /m3u8_url TEXT NOT NULL/);
  assert.match(sql, /backup_urls JSONB/);
  const ctrl = fs.readFileSync(channelsCtrlPath, 'utf8');
  assert.match(ctrl, /WHERE id = \$1/);
});

import React, { useEffect, useState } from 'react';
import {
  Activity, Bell, CreditCard, Film, FolderTree, LayoutDashboard,
  ListVideo, PlayCircle, PlusCircle, Settings, Shield, Tv, User, Users, CalendarClock
} from 'lucide-react';
import WebPlayer from './WebPlayer.jsx';

const API_BASE = import.meta.env.VITE_API_URL || 'http://localhost:3001';

const NAV_ITEMS = [
  { id: 'dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { id: 'web-player', label: 'Web Player', icon: PlayCircle },
  { id: 'channels', label: 'Live TV Channels', icon: Tv },
  { id: 'add-channel', label: 'Add Channel', icon: PlusCircle },
  { id: 'm3u', label: 'M3U Manager', icon: ListVideo },
  { id: 'categories', label: 'Channel Categories', icon: FolderTree },
  { id: 'epg', label: 'EPG Manager', icon: CalendarClock },
  { id: 'movies', label: 'VOD Movies', icon: Film },
  { id: 'series', label: 'TV Series', icon: Film },
  { id: 'users', label: 'Users', icon: Users },
  { id: 'subscriptions', label: 'Subscriptions', icon: CreditCard },
  { id: 'packages', label: 'Packages', icon: CreditCard },
  { id: 'notifications', label: 'Notifications', icon: Bell },
  { id: 'settings', label: 'App Settings', icon: Settings },
  { id: 'profile', label: 'Admin Profile', icon: User },
];

export default function App() {
  const [nav, setNav] = useState('dashboard');
  const [token, setToken] = useState(localStorage.getItem('vgo_admin_jwt') || '');
  const [email, setEmail] = useState('admin@vgo.iptv');
  const [password, setPassword] = useState('ChangeMeNow123!');
  const [toast, setToast] = useState('');
  const [stats, setStats] = useState({ totalChannels: 0, activeChannels: 0, totalMovies: 0, totalSeries: 0, totalUsers: 0, activeSubscriptions: 0, serverStatus: 'CONNECTING' });
  const [channels, setChannels] = useState([]);
  const [movies, setMovies] = useState([]);
  const [series, setSeries] = useState([]);
  const [categories, setCategories] = useState([]);
  const [users, setUsers] = useState([]);
  const [packages, setPackages] = useState([]);
  const [epg, setEpg] = useState([]);
  const [notifications, setNotifications] = useState([]);

  const [newChannel, setNewChannel] = useState({
    name: '', channelNumber: 201, categoryName: 'Sports Channel', m3u8Url: 'https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8',
    m3uUrl: '', backupUrls: '', epgId: '', quality: 'HD', country: 'Nepal', language: 'Nepali', sortOrder: 1, enabled: true
  });
  const [editingChannelId, setEditingChannelId] = useState(null);
  const [m3uRaw, setM3uRaw] = useState('#EXTM3U\n#EXTINF:-1 tvg-chno="705" group-title="Sports",VGO Arena 4K\nhttps://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8');

  const notify = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 4000);
  };

  const apiFetch = async (path, options = {}) => {
    const res = await fetch(`${API_BASE}${path}`, {
      ...options,
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...(options.headers || {}),
      },
    });
    if (!res.ok) {
      const err = await res.json().catch(() => ({ message: res.statusText }));
      throw new Error(err.message || 'API error');
    }
    return res.json();
  };

  const loadAll = async () => {
    try {
      const [ch, mv, sr, cat, pkg, epgRes, notifs] = await Promise.all([
        apiFetch('/api/channels'),
        apiFetch('/api/vod/movies'),
        apiFetch('/api/vod/series'),
        apiFetch('/api/categories'),
        apiFetch('/api/packages'),
        apiFetch('/api/epg'),
        apiFetch('/api/notifications'),
      ]);
      setChannels(ch);
      setMovies(mv);
      setSeries(sr.series || []);
      setCategories(cat);
      setPackages(pkg);
      setEpg(epgRes);
      setNotifications(notifs);
      if (token) {
        const [st, usr] = await Promise.all([apiFetch('/api/admin/stats'), apiFetch('/api/users')]);
        setStats(st);
        setUsers(usr);
      }
    } catch (e) {
      notify(e.message);
    }
  };

  useEffect(() => { loadAll(); }, [token]);

  const handleLogin = async (e) => {
    e.preventDefault();
    try {
      const data = await apiFetch('/api/auth/admin/login', {
        method: 'POST',
        body: JSON.stringify({ email, password }),
      });
      localStorage.setItem('vgo_admin_jwt', data.accessToken);
      setToken(data.accessToken);
      notify(`Signed in as ${data.admin.fullName}`);
    } catch (err) {
      notify(err.message);
    }
  };

  const saveChannel = async (e) => {
    e.preventDefault();
    try {
      const payload = {
        ...newChannel,
        backupUrls: typeof newChannel.backupUrls === 'string'
          ? newChannel.backupUrls.split(',').map((s) => s.trim()).filter(Boolean)
          : newChannel.backupUrls,
      };
      if (editingChannelId) {
        await apiFetch(`/api/channels/${editingChannelId}`, { method: 'PUT', body: JSON.stringify(payload) });
        notify('Updated individual channel stream URL without affecting other channels');
      } else {
        await apiFetch('/api/channels', { method: 'POST', body: JSON.stringify(payload) });
        notify('Added individual channel');
      }
      setEditingChannelId(null);
      setNav('channels');
      await loadAll();
    } catch (err) {
      notify(err.message);
    }
  };

  const importM3u = async () => {
    try {
      const res = await apiFetch('/api/playlists/import', {
        method: 'POST',
        body: JSON.stringify({ name: 'Web Admin Bulk Import', sourceType: 'FILE', rawContent: m3uRaw }),
      });
      notify(`Imported ${res.inserted} channels (${res.duplicates} duplicates skipped)`);
      await loadAll();
    } catch (err) {
      notify(err.message);
    }
  };

  return (
    <div className="min-h-screen flex bg-[#0B1120] text-slate-100">
      <aside className="w-64 bg-[#070C17] border-r border-slate-800 p-4 flex flex-col gap-1 shrink-0">
        <div className="px-3 py-4 mb-2 border-b border-slate-800">
          <div className="text-2xl font-black tracking-tight text-[#F25430]">VGO ADMIN</div>
          <div className="text-xs text-slate-400">IPTV / OTT Enterprise CMS</div>
        </div>
        {NAV_ITEMS.map((item) => {
          const Icon = item.icon;
          const active = nav === item.id;
          return (
            <button
              key={item.id}
              onClick={() => setNav(item.id)}
              className={`flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition ${
                active ? 'bg-[#F25430] text-white' : 'text-slate-300 hover:bg-slate-800/70'
              }`}
            >
              <Icon className="w-4 h-4" />
              {item.label}
            </button>
          );
        })}
      </aside>

      <main className="flex-1 p-6 md:p-8 overflow-y-auto space-y-6">
        {!token && nav !== 'web-player' && (
          <form onSubmit={handleLogin} className="bg-[#121D33] border border-slate-700 rounded-2xl p-5 flex flex-wrap items-end gap-3">
            <div className="flex items-center gap-2 text-amber-400 font-semibold w-full">
              <Shield className="w-4 h-4" /> Admin JWT Authentication Required for Write Operations
            </div>
            <input value={email} onChange={(e) => setEmail(e.target.value)} placeholder="Admin Email" className="bg-[#0A1120] border border-slate-700 rounded-xl px-3 py-2 text-sm" />
            <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Password" className="bg-[#0A1120] border border-slate-700 rounded-xl px-3 py-2 text-sm" />
            <button type="submit" className="bg-[#0071BC] hover:bg-sky-600 px-4 py-2 rounded-xl text-sm font-semibold">Login Admin</button>
          </form>
        )}

        {toast && (
          <div className="bg-emerald-950 border border-emerald-500/50 text-emerald-200 px-4 py-3 rounded-xl text-sm">{toast}</div>
        )}

        {nav === 'dashboard' && (
          <div className="space-y-6">
            <h1 className="text-3xl font-bold">Platform Operations Overview</h1>
            <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
              {[
                ['Total Channels', stats.totalChannels || channels.length],
                ['Active Channels', stats.activeChannels || channels.filter((c) => c.enabled).length],
                ['Total Movies', stats.totalMovies || movies.length],
                ['Total Series', stats.totalSeries || series.length],
                ['Total Users', stats.totalUsers || users.length],
                ['Active Subscriptions', stats.activeSubscriptions],
                ['Server Status', stats.serverStatus],
                ['Packages', packages.length],
              ].map(([label, val]) => (
                <div key={label} className="bg-[#121D33] border border-slate-800 rounded-2xl p-4">
                  <div className="text-xs text-slate-400 uppercase">{label}</div>
                  <div className="text-2xl font-bold mt-1">{val}</div>
                </div>
              ))}
            </div>
          </div>
        )}

        {nav === 'web-player' && <WebPlayer channels={channels} movies={movies} apiBase={API_BASE} />}

        {nav === 'channels' && (
          <div className="space-y-4">
            <div className="flex justify-between items-center">
              <h2 className="text-2xl font-bold">Live TV Channels ({channels.length})</h2>
              <button onClick={() => { setEditingChannelId(null); setNav('add-channel'); }} className="bg-[#F25430] px-4 py-2 rounded-xl text-sm font-semibold">+ Add Channel</button>
            </div>
            <div className="space-y-3">
              {channels.map((ch) => (
                <div key={ch.id} className="bg-[#121D33] border border-slate-800 rounded-2xl p-4 flex flex-wrap justify-between items-center gap-3">
                  <div>
                    <div className="font-bold text-white">{ch.channel_number} • {ch.name} [{ch.quality}]</div>
                    <div className="text-xs text-slate-400 break-all">{ch.category_name} • {ch.m3u8_url}</div>
                  </div>
                  <div className="flex gap-2">
                    <button
                      onClick={async () => { const r = await apiFetch(`/api/channels/${ch.id}/test-stream`, { method: 'POST' }); notify(`${ch.name}: ${r.status} (${r.latencyMs}ms)`); }}
                      className="px-3 py-1.5 bg-slate-800 rounded-lg text-xs"
                    >Test Stream</button>
                    <button
                      onClick={() => {
                        setEditingChannelId(ch.id);
                        setNewChannel({
                          name: ch.name, channelNumber: ch.channel_number, categoryName: ch.category_name,
                          m3u8Url: ch.m3u8_url, m3uUrl: ch.m3u_url, backupUrls: (ch.backup_urls || []).join(', '),
                          epgId: ch.epg_id, quality: ch.quality, country: ch.country, language: ch.language,
                          sortOrder: ch.sort_order, enabled: ch.enabled,
                        });
                        setNav('add-channel');
                      }}
                      className="px-3 py-1.5 bg-[#0071BC] rounded-lg text-xs"
                    >Edit URL</button>
                    <button
                      onClick={async () => { await apiFetch(`/api/channels/${ch.id}`, { method: 'DELETE' }); notify(`Deleted ${ch.name}`); loadAll(); }}
                      className="px-3 py-1.5 bg-rose-700 rounded-lg text-xs"
                    >Delete</button>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {nav === 'add-channel' && (
          <form onSubmit={saveChannel} className="bg-[#121D33] border border-slate-800 rounded-2xl p-6 max-w-2xl space-y-4">
            <h2 className="text-2xl font-bold">{editingChannelId ? 'Edit Individual Channel' : 'Add Individual Channel'}</h2>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              <input required value={newChannel.name} onChange={(e) => setNewChannel({ ...newChannel, name: e.target.value })} placeholder="Channel Name" className="bg-[#0A1120] border border-slate-700 rounded-xl px-3 py-2 text-sm" />
              <input type="number" value={newChannel.channelNumber} onChange={(e) => setNewChannel({ ...newChannel, channelNumber: Number(e.target.value) })} placeholder="Channel #" className="bg-[#0A1120] border border-slate-700 rounded-xl px-3 py-2 text-sm" />
              <input required value={newChannel.m3u8Url} onChange={(e) => setNewChannel({ ...newChannel, m3u8Url: e.target.value })} placeholder="Individual M3U8 URL *" className="md:col-span-2 bg-[#0A1120] border border-slate-700 rounded-xl px-3 py-2 text-sm" />
              <input value={newChannel.m3uUrl} onChange={(e) => setNewChannel({ ...newChannel, m3uUrl: e.target.value })} placeholder="Individual M3U URL" className="md:col-span-2 bg-[#0A1120] border border-slate-700 rounded-xl px-3 py-2 text-sm" />
              <input value={newChannel.backupUrls} onChange={(e) => setNewChannel({ ...newChannel, backupUrls: e.target.value })} placeholder="Backup Stream URLs (comma separated)" className="md:col-span-2 bg-[#0A1120] border border-slate-700 rounded-xl px-3 py-2 text-sm" />
              <input value={newChannel.categoryName} onChange={(e) => setNewChannel({ ...newChannel, categoryName: e.target.value })} placeholder="Category" className="bg-[#0A1120] border border-slate-700 rounded-xl px-3 py-2 text-sm" />
              <input value={newChannel.quality} onChange={(e) => setNewChannel({ ...newChannel, quality: e.target.value })} placeholder="Quality (SD/HD/FHD/4K)" className="bg-[#0A1120] border border-slate-700 rounded-xl px-3 py-2 text-sm" />
            </div>
            <button type="submit" className="bg-[#F25430] px-5 py-2.5 rounded-xl font-semibold text-sm">Save Channel</button>
          </form>
        )}

        {nav === 'm3u' && (
          <div className="bg-[#121D33] border border-slate-800 rounded-2xl p-6 space-y-4">
            <h2 className="text-2xl font-bold">Bulk M3U Playlist Manager</h2>
            <textarea rows={6} value={m3uRaw} onChange={(e) => setM3uRaw(e.target.value)} className="w-full bg-[#0A1120] border border-slate-700 rounded-xl p-3 text-sm font-mono" />
            <div className="flex gap-3">
              <button onClick={importM3u} className="bg-[#F25430] px-4 py-2 rounded-xl text-sm font-semibold">Parse &amp; Import M3U</button>
              <a href={`${API_BASE}/api/playlists/export`} target="_blank" rel="noreferrer" className="bg-slate-800 px-4 py-2 rounded-xl text-sm font-semibold">Export M3U</a>
            </div>
          </div>
        )}

        {['categories', 'epg', 'movies', 'series', 'users', 'subscriptions', 'packages', 'notifications', 'settings', 'profile'].includes(nav) && (
          <div className="bg-[#121D33] border border-slate-800 rounded-2xl p-6 space-y-3">
            <h2 className="text-2xl font-bold capitalize">{nav.replace('-', ' ')}</h2>
            <p className="text-sm text-slate-400">Live PostgreSQL + Redis records synced from {API_BASE}.</p>
            <pre className="bg-[#0A1120] p-4 rounded-xl text-xs overflow-x-auto max-h-96">
              {JSON.stringify(
                nav === 'categories' ? categories :
                nav === 'epg' ? epg :
                nav === 'movies' ? movies :
                nav === 'series' ? series :
                nav === 'users' ? users :
                nav === 'notifications' ? notifications :
                nav === 'packages' || nav === 'subscriptions' ? packages :
                { adminEmail: email, apiBase: API_BASE, role: 'SUPER_ADMIN', status: stats.serverStatus },
                null,
                2
              )}
            </pre>
          </div>
        )}
      </main>
    </div>
  );
}

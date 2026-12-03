import React, { useEffect, useRef, useState } from 'react';
import Hls from 'hls.js';
import { Maximize2, Play, Search, Tv, Film } from 'lucide-react';

export default function WebPlayer({ channels, movies, apiBase }) {
  const videoRef = useRef(null);
  const containerRef = useRef(null);
  const [mode, setMode] = useState('LIVE');
  const [search, setSearch] = useState('');
  const [category, setCategory] = useState('All');
  const [activeItem, setActiveItem] = useState(channels[0] || movies[0] || null);
  const [statusMsg, setStatusMsg] = useState('Ready');

  const items = mode === 'LIVE' ? channels.filter((c) => c.enabled !== false) : movies;
  const categories = ['All', ...new Set(items.map((x) => x.category_name || x.genre || 'General'))];
  const filtered = items.filter((it) => {
    const title = (it.name || it.title || '').toLowerCase();
    const cat = it.category_name || it.genre || 'General';
    return (category === 'All' || cat === category) && (!search || title.includes(search.toLowerCase()));
  });

  useEffect(() => {
    if (!activeItem && filtered.length > 0) {
      setActiveItem(filtered[0]);
    }
  }, [filtered, activeItem]);

  useEffect(() => {
    const video = videoRef.current;
    if (!video || !activeItem) return;
    const url = activeItem.m3u8_url || activeItem.stream_url || activeItem.m3u_url;
    if (!url) return;

    let hls;
    setStatusMsg(`Loading ${activeItem.name || activeItem.title}...`);

    if (url.includes('.m3u8') && Hls.isSupported()) {
      hls = new Hls({ enableWorker: true, lowLatencyMode: true });
      hls.loadSource(url);
      hls.attachMedia(video);
      hls.on(Hls.Events.MANIFEST_PARSED, () => {
        setStatusMsg('Playing HLS Stream');
        video.play().catch(() => setStatusMsg('Click Play to start audio/video'));
      });
      hls.on(Hls.Events.ERROR, (_, data) => {
        if (data.fatal) {
          setStatusMsg(`Stream warning (${data.type})`);
        }
      });
    } else {
      video.src = url;
      video.play().then(() => setStatusMsg('Playing Stream')).catch(() => setStatusMsg('Click Play'));
    }

    return () => {
      if (hls) hls.destroy();
    };
  }, [activeItem]);

  const toggleFullscreen = () => {
    if (document.fullscreenElement) {
      document.exitFullscreen();
    } else {
      containerRef.current?.requestFullscreen?.();
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-2xl font-bold text-white">VGO Web Player</h2>
          <p className="text-sm text-slate-400">Live TV &amp; VOD HLS.js Playback • Connected to {apiBase}</p>
        </div>
        <div className="flex gap-2">
          <button
            onClick={() => { setMode('LIVE'); setCategory('All'); }}
            className={`px-4 py-2 rounded-lg text-sm font-semibold flex items-center gap-2 ${mode === 'LIVE' ? 'bg-[#F25430] text-white' : 'bg-[#121D33] text-slate-300'}`}
          >
            <Tv className="w-4 h-4" /> Live TV ({channels.length})
          </button>
          <button
            onClick={() => { setMode('VOD'); setCategory('All'); }}
            className={`px-4 py-2 rounded-lg text-sm font-semibold flex items-center gap-2 ${mode === 'VOD' ? 'bg-[#0071BC] text-white' : 'bg-[#121D33] text-slate-300'}`}
          >
            <Film className="w-4 h-4" /> VOD ({movies.length})
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div ref={containerRef} className="lg:col-span-2 bg-black rounded-2xl overflow-hidden border border-slate-800 relative">
          <video ref={videoRef} controls playsInline className="w-full aspect-video bg-black" />
          <div className="p-4 bg-[#0E182B] flex items-center justify-between">
            <div>
              <div className="font-bold text-white">{activeItem ? (activeItem.name || activeItem.title) : 'Select a channel or movie'}</div>
              <div className="text-xs text-emerald-400">{statusMsg}</div>
            </div>
            <button onClick={toggleFullscreen} className="px-3 py-2 bg-slate-800 hover:bg-slate-700 rounded-lg text-xs flex items-center gap-1.5">
              <Maximize2 className="w-4 h-4" /> Fullscreen
            </button>
          </div>
        </div>

        <div className="bg-[#121D33] rounded-2xl p-4 border border-slate-800 flex flex-col gap-3 max-h-[540px]">
          <div className="relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-3" />
            <input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search channels or VOD..."
              className="w-full bg-[#0A1120] border border-slate-700 rounded-xl pl-9 pr-3 py-2 text-sm text-white"
            />
          </div>
          <div className="flex gap-1.5 overflow-x-auto pb-1">
            {categories.map((c) => (
              <button
                key={c}
                onClick={() => setCategory(c)}
                className={`px-3 py-1 rounded-full text-xs whitespace-nowrap ${category === c ? 'bg-[#F25430] text-white' : 'bg-[#0A1120] text-slate-300'}`}
              >
                {c}
              </button>
            ))}
          </div>
          <div className="overflow-y-auto space-y-2 pr-1">
            {filtered.map((item) => {
              const selected = activeItem?.id === item.id;
              return (
                <button
                  key={item.id}
                  onClick={() => setActiveItem(item)}
                  className={`w-full text-left p-3 rounded-xl border flex items-center justify-between transition ${
                    selected ? 'bg-[#0071BC]/25 border-[#0071BC]' : 'bg-[#0A1120] border-slate-800 hover:border-slate-600'
                  }`}
                >
                  <div>
                    <div className="text-sm font-semibold text-white">
                      {item.channel_number ? `${item.channel_number} • ` : ''}{item.name || item.title}
                    </div>
                    <div className="text-xs text-slate-400">{item.category_name || item.genre} • {item.quality || 'HD'}</div>
                  </div>
                  <Play className="w-4 h-4 text-[#F25430]" />
                </button>
              );
            })}
          </div>
        </div>
      </div>
    </div>
  );
}

/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import React, { useEffect, useState, useMemo, useRef } from 'react';
import { 
  Home, 
  Map, 
  Database, 
  Settings, 
  CheckCircle2, 
  Circle, 
  ExternalLink, 
  ChevronRight,
  TrendingUp,
  MessageCircle,
  Mic2,
  Copy,
  Plus,
  Trash2,
  Download,
  Moon,
  Sun,
  Sparkles,
  Loader2,
  FileText,
  AlertCircle
} from 'lucide-react';
import { motion, AnimatePresence } from 'motion/react';
import { clsx, type ClassValue } from 'clsx';
import { twMerge } from 'tailwind-merge';
import { useLocalStorage } from './hooks/useLocalStorage';
import { useOutlineApiKeys } from './hooks/useOutlineApiKeys';
import logoImage from './assets/images/off-task-podcast-logo.png';
import { INITIAL_PLAN, INITIAL_EPISODES, RESOURCE_VAULT, type Phase, type Episode } from './data/planData';
import {
  OUTLINE_PROVIDERS,
  type OutlineProvider,
  buildScriptOutlinePrompt,
  buildStarterOutline,
  validateEpisodeForOutline,
  formatEpisodeExportNotes,
} from './utils/episodeUtils';
import { OutlineRequestError, requestScriptOutline } from './utils/outlineApi';

// --- Utilities ---
function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

const EPISODE_STATUSES = {
  draft: 'Draft',
  ready: 'Ready to record',
  recorded: 'Recorded',
} as const;

// --- Components ---

const ProgressBar = ({ progress }: { progress: number }) => (
  <div className="w-full bg-ink-100 dark:bg-ink-800 rounded-full h-1.5 overflow-hidden">
    <motion.div 
      initial={{ width: 0 }}
      animate={{ width: `${progress}%` }}
      className="bg-brand-500 h-full"
    />
  </div>
);

const ViewContainer = ({ children, active }: { children: React.ReactNode, active: boolean }) => (
  <AnimatePresence mode="wait">
    {active && (
      <motion.div
        initial={{ opacity: 0, y: 10 }}
        animate={{ opacity: 1, y: 0 }}
        exit={{ opacity: 0, y: -10 }}
        transition={{ duration: 0.2 }}
        className="mx-auto max-w-2xl px-4 pb-28 pt-20 sm:px-6"
      >
        {children}
      </motion.div>
    )}
  </AnimatePresence>
);

// --- App Content ---

export default function App() {
  const [activeView, setActiveView] = useState<'home' | 'roadmap' | 'episodes' | 'growth' | 'settings'>('home');
  const [plan, setPlan] = useLocalStorage<Phase[]>('off-task-plan', INITIAL_PLAN);
  const [episodes, setEpisodes] = useLocalStorage<Episode[]>('off-task-episodes', INITIAL_EPISODES);
  const [selectedEpisodeId, setSelectedEpisodeId] = useState<string | null>(null);
  const [episodeSearch, setEpisodeSearch] = useState('');
  const [episodeStatus, setEpisodeStatus] = useState<'all' | Episode['status']>('all');
  const [isDarkMode, setIsDarkMode] = useLocalStorage('dark-mode', false);
  const [savedOutlineMethod, setOutlineMethod] = useLocalStorage('off-task-outline-method', 'template');
  const [outlineApiKeys, saveOutlineApiKey] = useOutlineApiKeys();
  const [providerAvailability, setProviderAvailability] = useState<Record<OutlineProvider, boolean> | null>(null);
  const [generatingEpisodeId, setGeneratingEpisodeId] = useState<string | null>(null);
  const [outlineErrors, setOutlineErrors] = useState<Record<string, { message: string; usageLimited?: boolean }>>({});
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const episodeHeading = useRef<HTMLHeadingElement>(null);
  const episode = episodes.find(episode => episode.id === selectedEpisodeId);
  const nextEpisode = episodes.find(episode => episode.status === 'ready')
    ?? episodes.find(episode => episode.status === 'draft');
  const search = episodeSearch.trim().toLowerCase();
  const outlineMethod = savedOutlineMethod === 'gemini' || savedOutlineMethod === 'openai'
    ? savedOutlineMethod
    : 'template';
  const browserApiKey = outlineMethod === 'template' ? '' : outlineApiKeys[outlineMethod];
  const visibleEpisodes = episodes.filter(episode => (
    (episodeStatus === 'all' || episode.status === episodeStatus)
    && `${episode.title} ${episode.description}`.toLowerCase().includes(search)
  ));

  useEffect(() => {
    window.scrollTo(0, 0);
    if (activeView === 'episodes') episodeHeading.current?.focus({ preventScroll: true });
  }, [activeView, selectedEpisodeId]);

  useEffect(() => {
    document.querySelector('meta[name="theme-color"]')
      ?.setAttribute('content', isDarkMode ? '#1b0f2e' : '#fff6e7');
  }, [isDarkMode]);

  useEffect(() => {
    if (activeView !== 'episodes' || !selectedEpisodeId || outlineMethod === 'template' || browserApiKey) return;

    const controller = new AbortController();
    setProviderAvailability(null);
    fetch('/api/episodes/outline-providers', { signal: controller.signal })
      .then(async response => {
        if (!response.ok) return;
        const availability = await response.json();
        if (!controller.signal.aborted) {
          setProviderAvailability(availability);
        }
      })
      .catch(() => {
        // Generation requests report their own errors if availability is unavailable.
      });
    return () => controller.abort();
  }, [activeView, outlineMethod, selectedEpisodeId, browserApiKey]);

  const selectedProviderMissingKey = outlineMethod !== 'template'
    && !browserApiKey && providerAvailability?.[outlineMethod] !== true;
  const isGenerating = generatingEpisodeId === episode?.id;
  const outlineError = episode && outlineErrors[episode.id];
  const outline = episode?.scriptOutline ?? '';
  const hasOutline = Boolean(outline.trim());
  const outlineAction = outlineMethod === 'template' ? 'Build outline' : 'Generate outline';

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => {
      setToastMessage(prev => (prev === msg ? null : prev));
    }, 3000);
  };

  const updateBrowserKey = (provider: OutlineProvider, value: string) => {
    try {
      saveOutlineApiKey(provider, value);
      return true;
    } catch {
      showToast('Could not update the key. Check whether your browser allows site storage.');
      return false;
    }
  };

  // Stats
  const stats = useMemo(() => {
    const totalTasks = plan.reduce((acc, phase) => acc + phase.tasks.length, 0);
    const completedTasks = plan.reduce((acc, phase) => acc + phase.tasks.filter(t => t.completed).length, 0);
    const progress = Math.round((completedTasks / totalTasks) * 100);
    return { totalTasks, completedTasks, progress };
  }, [plan]);

  const toggleTask = (phaseId: string, taskId: string) => {
    setPlan(prev => prev.map(phase => {
      if (phase.id === phaseId) {
        return {
          ...phase,
          tasks: phase.tasks.map(task => 
            task.id === taskId ? { ...task, completed: !task.completed } : task
          )
        };
      }
      return phase;
    }));
  };

  const copyToClipboard = async (text: string, label = 'Copied to clipboard!') => {
    try {
      await navigator.clipboard.writeText(text);
      showToast(label);
    } catch {
      showToast('Could not copy to clipboard.');
    }
  };

  const openEpisode = (id: string) => {
    setSelectedEpisodeId(id);
    setActiveView('episodes');
  };

  const addEpisode = () => {
    const newEpisode: Episode = {
      id: `e${Date.now()}`,
      title: '',
      description: '',
      talkingPoints: [''],
      sociologyHooks: '',
      status: 'draft',
      scriptOutline: ''
    };
    setEpisodes(prev => [newEpisode, ...prev]);
    setEpisodeSearch('');
    setEpisodeStatus('all');
    openEpisode(newEpisode.id);
    showToast('New episode outline created');
  };

  const deleteEpisode = (id: string) => {
    setEpisodes(prev => prev.filter(e => e.id !== id));
    setSelectedEpisodeId(null);
    showToast('Episode outline deleted');
  };

  const clearOutlineError = (id: string) => {
    setOutlineErrors(prev => {
      if (!prev[id]) return prev;
      const next = { ...prev };
      delete next[id];
      return next;
    });
  };

  const updateEpisode = (id: string, updates: Partial<Episode>) => {
    setEpisodes(prev => prev.map(e => e.id === id ? { ...e, ...updates } : e));
    clearOutlineError(id);
  };

  const downloadEpisodeNotes = (episode: Episode) => {
    const text = formatEpisodeExportNotes(episode);
    const filename = episode.title.replace(/[^\p{L}\p{N} -]+/gu, ' ').slice(0, 100).trim();
    const url = URL.createObjectURL(new Blob([text], { type: 'text/plain;charset=utf-8' }));
    const link = document.createElement('a');
    link.href = url;
    link.download = `${filename || 'Untitled episode'} - notes.txt`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.setTimeout(() => URL.revokeObjectURL(url), 1000);
  };

  const generateScriptOutline = async (episode: Episode, method: 'template' | OutlineProvider = outlineMethod) => {
    const validation = validateEpisodeForOutline(episode);

    if (!validation.valid) {
      setOutlineErrors(prev => ({
        ...prev,
        [episode.id]: { message: validation.error || 'Invalid episode details.' },
      }));
      return;
    }

    if (method === 'template') {
      updateEpisode(episode.id, { scriptOutline: buildStarterOutline(episode) });
      showToast('Starter outline added.');
      return;
    }

    setGeneratingEpisodeId(episode.id);
    clearOutlineError(episode.id);

    try {
      let scriptOutline: string;
      const apiKey = outlineApiKeys[method];
      if (apiKey) {
        scriptOutline = await requestScriptOutline(method, apiKey, buildScriptOutlinePrompt(episode));
      } else {
        const response = await fetch('/api/episodes/generate-outline', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            provider: method,
            title: episode.title,
            description: episode.description,
            sociologyHooks: episode.sociologyHooks,
            talkingPoints: episode.talkingPoints,
          }),
        });
        const data = await response.json();
        if (!response.ok || typeof data.scriptOutline !== 'string') {
          throw new OutlineRequestError(data.error || 'Failed to generate script outline.', response.status);
        }
        scriptOutline = data.scriptOutline;
      }

      updateEpisode(episode.id, { scriptOutline });
      showToast(`Script outline generated with ${OUTLINE_PROVIDERS[method].label}.`);
    } catch (error: unknown) {
      const message =
        error instanceof Error
          ? error.message
          : 'Unable to reach the script outline service.';
      setOutlineErrors(prev => ({
        ...prev,
        [episode.id]: { message, usageLimited: error instanceof OutlineRequestError && error.status === 429 },
      }));
    } finally {
      setGeneratingEpisodeId(null);
    }
  };

  return (
    <div className={cn(
      "min-h-screen transition-colors duration-300 font-sans",
      isDarkMode ? "dark bg-ink-950 text-ink-100" : "bg-paper text-ink-900"
    )}>
      {/* Top Bar */}
      <header className="fixed inset-x-0 top-0 z-50 border-b border-ink-800 bg-ink-950 text-paper">
        <div className="mx-auto flex h-16 max-w-2xl items-center justify-between px-4 sm:px-6">
          <h1>
            <button
              type="button"
              onClick={() => {
                setSelectedEpisodeId(null);
                setActiveView('home');
              }}
              className="flex items-center gap-2.5 rounded-xl text-left tracking-wide"
            >
              <span aria-hidden="true" className="brand-checker brand-avatar grid size-10 shrink-0 place-items-center rounded-full border-2 border-paper">
                <span className="brand-smile relative size-[1.5rem] rounded-full border-[1.5px] border-ink-950 bg-[#ffe13f]" />
              </span>
              <span>
                <span className="block font-display text-base leading-none">Off Task</span>
                <span className="mt-0.5 block font-ui text-[0.625rem] font-bold uppercase tracking-[0.24em] text-electric-teal">Podcast</span>
              </span>
            </button>
          </h1>
          <button
            onClick={() => setIsDarkMode(!isDarkMode)}
            aria-label={isDarkMode ? "Switch to light mode" : "Switch to dark mode"}
            className="rounded-xl border border-ink-700 p-2.5 text-paper transition-colors hover:border-brand-400 hover:bg-ink-800 focus-visible:outline-brand-300"
          >
            {isDarkMode ? <Sun size={18} /> : <Moon size={18} />}
          </button>
        </div>
      </header>

      {/* Toast Notification */}
      <AnimatePresence>
        {toastMessage && (
          <motion.div
            initial={{ opacity: 0, y: -12 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -12 }}
            role="status"
            className="fixed left-1/2 top-20 z-50 -translate-x-1/2 rounded-xl bg-ink-900 px-4 py-2 text-xs font-bold text-white shadow-lg dark:bg-card dark:text-ink-900"
          >
            {toastMessage}
          </motion.div>
        )}
      </AnimatePresence>

      {/* Main Viewport */}
      <main>
        {/* HOME VIEW */}
        <ViewContainer active={activeView === 'home'}>
          <section className="space-y-6">
            <div className="brand-stage relative isolate overflow-hidden rounded-3xl border-2 border-ink-950 bg-ink-950 text-paper shadow-[4px_4px_0_var(--color-brand-500)] dark:border-brand-500">
              <div aria-hidden="true" className="brand-waves pointer-events-none absolute inset-y-0 right-0 -z-10 w-[57%] opacity-45 sm:w-2/3" />
              <div className="grid items-center gap-3 px-5 pt-5 pb-6 sm:grid-cols-[1fr_1.05fr] sm:gap-4 sm:px-7 sm:py-7">
                <img
                  src={logoImage}
                  alt=""
                  fetchPriority="high"
                  className="h-auto max-h-48 w-full max-w-64 justify-self-center object-contain sm:col-start-2 sm:row-start-1 sm:max-h-64 sm:max-w-none"
                />
                <div className="min-w-0 sm:col-start-1 sm:row-start-1">
                  <h2 className="font-display text-[clamp(1.25rem,5.8vw,1.8rem)] leading-tight text-retro-lime">
                    Off-Task <span className="whitespace-nowrap">on Subject.</span>
                  </h2>
                  <p className="mt-2 text-sm font-semibold leading-relaxed text-paper">
                    Culture, relationships, current events, and strange stories.
                  </p>
                </div>
              </div>
              <div aria-hidden="true" className="brand-checker relative h-2.5 border-t-2 border-vibe-pink" />
            </div>

            <section aria-labelledby="up-next" className="space-y-3">
              <h3 id="up-next" className="text-lg font-bold">Up next</h3>
              {nextEpisode ? (
                <button
                  type="button"
                  onClick={() => openEpisode(nextEpisode.id)}
                  className="flex w-full items-center justify-between gap-4 rounded-2xl border border-ink-200 bg-card p-4 text-left hover:border-brand-500 dark:border-ink-800 dark:bg-ink-900"
                >
                  <span className="min-w-0">
                    <span className="block text-sm text-ink-500 dark:text-ink-400">{EPISODE_STATUSES[nextEpisode.status]}</span>
                    <span className="block break-words font-bold">{nextEpisode.title.trim() || 'Untitled episode'}</span>
                  </span>
                  <ChevronRight aria-hidden="true" className="shrink-0 text-brand-600 dark:text-brand-400" size={20} />
                </button>
              ) : (
                <button type="button" onClick={addEpisode} className="rounded-xl bg-brand-600 px-4 py-2 text-sm font-bold text-white">
                  New episode
                </button>
              )}
            </section>

            <div className="grid grid-cols-2 gap-3">
              <div className="p-4 bg-card dark:bg-ink-900 rounded-2xl border border-ink-200 dark:border-ink-800 shadow-sm">
                <p className="text-xs text-ink-500 dark:text-ink-400 mb-1">Completion</p>
                <p className="text-2xl font-bold tabular-nums">{stats.progress}%</p>
                <div className="mt-2">
                  <ProgressBar progress={stats.progress} />
                </div>
              </div>
              <div className="p-4 bg-card dark:bg-ink-900 rounded-2xl border border-ink-200 dark:border-ink-800 shadow-sm">
                <p className="text-xs text-ink-500 dark:text-ink-400 mb-1">Tasks Done</p>
                <p className="text-2xl font-bold tabular-nums">{stats.completedTasks}/{stats.totalTasks}</p>
              </div>
            </div>

            <section aria-labelledby="host-roster" className="space-y-3">
              <h3 id="host-roster" className="text-lg font-bold">The hosts</h3>
              <ul className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                {[
                  { name: 'Kody Loper', color: 'bg-electric-teal' },
                  { name: 'Kiersten Sullivan', color: 'bg-vibe-pink' },
                  { name: 'Breonna Norsworthy', color: 'bg-retro-lime' },
                ].map(host => (
                  <li key={host.name} className={cn("rounded-xl border-2 border-ink-950 px-3 py-2.5 font-ui text-sm font-bold text-ink-950", host.color)}>
                    {host.name}
                  </li>
                ))}
              </ul>
            </section>
          </section>
        </ViewContainer>

        {/* ROADMAP VIEW */}
        <ViewContainer active={activeView === 'roadmap'}>
          <div className="space-y-8">
            <div>
              <h2 className="text-2xl font-bold mb-2">Weekly Roadmap</h2>
              <p className="text-sm text-ink-500 dark:text-ink-400">Step-by-step startup guide.</p>
            </div>

            {plan.map((phase) => (
              <div key={phase.id} className="space-y-4">
                <div className="flex items-center justify-between">
                  <h3 className="font-bold text-lg">{phase.title}</h3>
                  <span className="text-xs font-medium text-ink-600 tabular-nums dark:text-ink-400">
                    {phase.tasks.filter(t => t.completed).length}/{phase.tasks.length}
                  </span>
                </div>
                <div className="space-y-3">
                  {phase.tasks.map((task) => (
                    <div
                      key={task.id}
                      className={cn(
                        "w-full text-left p-4 rounded-2xl border transition-all duration-200 flex items-start gap-3",
                        task.completed 
                          ? "bg-ink-50 dark:bg-ink-900/50 border-ink-200 dark:border-ink-800 opacity-60"
                          : "bg-card dark:bg-ink-900 border-ink-200 dark:border-ink-800 shadow-sm"
                      )}
                    >
                      <button
                        type="button"
                        onClick={() => toggleTask(phase.id, task.id)}
                        aria-label={`Toggle ${task.text}`}
                        className="mt-0.5 shrink-0"
                      >
                        {task.completed ? (
                          <CheckCircle2 className="w-5 h-5 text-brand-500" />
                        ) : (
                          <Circle className="w-5 h-5 text-ink-300" />
                        )}
                      </button>
                      <div className="flex-1 min-w-0">
                        <button
                          type="button"
                          onClick={() => toggleTask(phase.id, task.id)}
                          className="text-left w-full"
                        >
                          <p className={cn("text-sm font-bold", task.completed && "line-through")}>{task.text}</p>
                          <p className="text-xs text-ink-500 dark:text-ink-400 mt-1 line-clamp-2">{task.description}</p>
                        </button>
                        {task.resourceUrl && (
                          <a 
                            href={task.resourceUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="mt-3 inline-flex items-center gap-1.5 text-[10px] font-bold text-brand-700 dark:text-brand-300 uppercase tracking-wider hover:underline"
                          >
                            <ExternalLink size={12} />
                            {task.resourceName}
                          </a>
                        )}
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            ))}
          </div>
        </ViewContainer>

        {/* EPISODE PLANNER VIEW */}
        <ViewContainer active={activeView === 'episodes'}>
          <div className="space-y-6">
            {episode ? (
              <>
                <div>
                  <button
                    type="button"
                    onClick={() => setSelectedEpisodeId(null)}
                    className="mb-3 inline-flex items-center gap-1 text-sm font-bold text-brand-700 dark:text-brand-400"
                  >
                    <ChevronRight size={16} className="rotate-180" />
                    All episodes
                  </button>
                  <h2 ref={episodeHeading} tabIndex={-1} className="text-2xl font-bold">Episode Planner</h2>
                </div>
                <div key={episode.id} className="bg-card dark:bg-ink-900 border border-ink-200 dark:border-ink-800 rounded-2xl p-5 space-y-4 shadow-sm">
                  <div className="flex items-start justify-between gap-4">
                    <input
                      type="text"
                      aria-label="Episode Title"
                      value={episode.title}
                      onChange={(e) => updateEpisode(episode.id, { title: e.target.value })}
                      className="w-full min-w-0 border-none bg-transparent p-0 text-lg font-bold placeholder-ink-500 focus:ring-0 dark:placeholder-ink-400"
                      placeholder="Episode Title"
                    />
                    <div className="flex items-center gap-2 shrink-0">
                      <button
                        onClick={() => downloadEpisodeNotes(episode)}
                        aria-label={`Download notes for ${episode.title.trim() || 'Untitled episode'}`}
                        title="Download episode notes"
                        className="p-2 text-ink-600 dark:text-ink-400 hover:text-brand-500 transition-colors"
                      >
                        <Download size={18} />
                      </button>
                      <button
                        type="button"
                        onClick={() => copyToClipboard(formatEpisodeExportNotes(episode), 'Episode notes copied.')}
                        aria-label="Copy episode notes"
                        title="Copy episode notes"
                        className="p-2 text-ink-500 hover:text-brand-600 dark:text-ink-400"
                      >
                        <Copy size={18} />
                      </button>
                      <button
                        onClick={() => deleteEpisode(episode.id)}
                        aria-label={`Delete ${episode.title.trim() || 'Untitled episode'}`}
                        title="Delete Episode"
                        className="p-2 text-ink-600 dark:text-ink-400 hover:text-red-500 transition-colors"
                      >
                        <Trash2 size={18} />
                      </button>
                    </div>
                  </div>
                  <div role="group" aria-label="Episode status" className="flex flex-wrap items-center gap-2">
                    {(Object.keys(EPISODE_STATUSES) as Episode['status'][]).map(status => (
                      <button
                        key={status}
                        aria-pressed={episode.status === status}
                        onClick={() => updateEpisode(episode.id, { status })}
                        className={cn(
                          "px-3 py-1 rounded-full text-[10px] font-bold uppercase tracking-tighter transition-all",
                          episode.status === status
                            ? "bg-ink-900 text-white dark:bg-card dark:text-ink-900"
                            : "bg-ink-100 text-ink-600 dark:bg-ink-800 dark:text-ink-300"
                        )}
                      >
                        {EPISODE_STATUSES[status]}
                      </button>
                    ))}
                  </div>

                  <textarea
                    aria-label="Episode Description"
                    value={episode.description}
                    onChange={(e) => updateEpisode(episode.id, { description: e.target.value })}
                    className="w-full bg-ink-50 dark:bg-ink-950/50 rounded-xl p-3 text-sm border-none focus:ring-1 focus:ring-brand-500/20 placeholder-ink-500 dark:placeholder-ink-400 min-h-[80px]"
                    placeholder="Short description or thesis statement..."
                  />
                  <div className="space-y-2">
                    <div className="flex items-center gap-2 text-brand-700 dark:text-brand-300">
                      <MessageCircle size={14} />
                      <p className="text-[10px] font-bold uppercase tracking-widest">Discussion hook</p>
                    </div>
                    <input
                      type="text"
                      aria-label="Discussion hook"
                      value={episode.sociologyHooks}
                      onChange={(e) => updateEpisode(episode.id, { sociologyHooks: e.target.value })}
                      className="w-full bg-transparent border-b border-ink-100 dark:border-ink-800 pb-1 text-sm focus:border-brand-500 transition-colors"
                      placeholder="A question or story to open with"
                    />
                  </div>
                  <div className="space-y-3">
                    <p className="text-[10px] text-ink-600 font-bold uppercase dark:text-ink-400 tracking-widest">Talking Points</p>
                    <div className="space-y-2">
                      {episode.talkingPoints.map((point, i) => (
                        <div key={i} className="flex items-center gap-2">
                          <div className="w-1.5 h-1.5 rounded-full bg-brand-500 shrink-0" />
                          <input
                            type="text"
                            aria-label={`Talking point ${i + 1}`}
                            value={point}
                            placeholder="Enter talking point..."
                            onChange={(e) => {
                              const newPoints = [...episode.talkingPoints];
                              newPoints[i] = e.target.value;
                              updateEpisode(episode.id, { talkingPoints: newPoints });
                            }}
                            className="bg-transparent border-none p-0 text-sm w-full focus:ring-0"
                          />
                          <button
                            onClick={() => {
                              const newPoints = episode.talkingPoints.filter((_, idx) => idx !== i);
                              updateEpisode(episode.id, { talkingPoints: newPoints });
                            }}
                            aria-label={`Remove talking point ${i + 1}`}
                            className="text-ink-300 hover:text-red-500 p-1"
                          >
                            <Trash2 size={12} />
                          </button>
                        </div>
                      ))}
                      <button
                        onClick={() => updateEpisode(episode.id, { talkingPoints: [...episode.talkingPoints, ''] })}
                        className="text-xs text-brand-700 dark:text-brand-300 font-bold flex items-center gap-1 mt-1"
                      >
                        <Plus size={14} /> ADD POINT
                      </button>
                    </div>
                  </div>
                  {/* Script Outline Generator */}
                  <div className="pt-2 border-t border-ink-100 dark:border-ink-800 space-y-3">
                    <div className="space-y-2">
                      <label htmlFor="outline-method" className="block text-sm font-bold">Outline provider</label>
                      <select
                        id="outline-method"
                        value={outlineMethod}
                        onChange={event => setOutlineMethod(event.target.value)}
                        disabled={generatingEpisodeId !== null}
                        className="rounded-xl border border-ink-200 bg-card px-3 py-2 text-sm dark:border-ink-700 dark:bg-ink-900"
                      >
                        <option value="template">Off Task template</option>
                        {Object.entries(OUTLINE_PROVIDERS).map(([id, provider]) => (
                          <option key={id} value={id}>{provider.label}</option>
                        ))}
                      </select>
                      {outlineMethod !== 'template' && browserApiKey && (
                        <div className="flex flex-wrap items-center gap-2 text-sm">
                          <span role="status">{OUTLINE_PROVIDERS[outlineMethod].label} API key saved in this browser.</span>
                          <button
                            type="button"
                            onClick={() => updateBrowserKey(outlineMethod, '')}
                            className="font-bold text-brand-700 dark:text-brand-400"
                          >
                            Remove key
                          </button>
                        </div>
                      )}
                      {outlineMethod !== 'template' && !browserApiKey && (
                        <form
                          key={outlineMethod}
                          method="post"
                          className="space-y-2"
                          onSubmit={event => {
                            event.preventDefault();
                            const form = event.currentTarget;
                            const value = String(new FormData(form).get('apiKey') ?? '').trim();
                            if (!/^[!-~]+$/.test(value)) {
                              showToast('Paste an API key without spaces.');
                              return;
                            }
                            if (updateBrowserKey(outlineMethod, value)) form.reset();
                          }}
                        >
                          <label htmlFor="outline-api-key" className="block text-sm font-bold">
                            {outlineMethod === 'gemini' ? 'Gemini' : 'OpenAI'} API key
                          </label>
                          <div className="flex flex-wrap gap-2">
                            <input
                              id="outline-api-key"
                              name="apiKey"
                              type="password"
                              autoComplete="off"
                              spellCheck={false}
                              aria-describedby="outline-api-key-help"
                              required
                              className="min-w-0 flex-1 rounded-xl border border-ink-200 bg-card px-3 py-2 text-sm dark:border-ink-700 dark:bg-ink-900"
                            />
                            <button type="submit" className="rounded-xl bg-brand-600 px-3 py-2 text-sm font-bold text-white">
                              Use key
                            </button>
                          </div>
                          <p id="outline-api-key-help" className="text-xs text-ink-600 dark:text-ink-300">
                            Saved in this browser until you remove it. Use a device you trust.
                          </p>
                        </form>
                      )}
                    </div>
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-1.5 text-ink-700 dark:text-ink-200">
                        <FileText size={14} className="text-brand-500" />
                        <span className="text-xs font-bold">Script Outline</span>
                      </div>
                      <button
                        type="button"
                        onClick={() => generateScriptOutline(episode)}
                        disabled={generatingEpisodeId !== null || selectedProviderMissingKey}
                        className={cn(
                          "px-3.5 py-2 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all whitespace-nowrap shrink-0 disabled:opacity-60",
                          isGenerating
                            ? "bg-brand-600 text-white cursor-wait"
                            : "bg-brand-600 hover:bg-brand-700 text-white shadow-sm active:scale-[0.98]"
                        )}
                      >
                        {isGenerating ? (
                          <>
                            <Loader2 size={14} className="animate-spin" />
                            Generating Outline...
                          </>
                        ) : (
                          <>
                            {outlineMethod !== 'template' && <Sparkles size={14} />}
                            {hasOutline ? 'Replace outline' : outlineAction}
                          </>
                        )}
                      </button>
                    </div>
                    {outlineError && (
                      <div className={cn(
                        "space-y-2 rounded-xl border p-3 text-sm",
                        outlineError.usageLimited
                          ? "border-brand-400/50 bg-brand-50 text-brand-800 dark:border-brand-400/25 dark:bg-ink-800 dark:text-brand-300"
                          : "border-red-200 bg-red-50 text-red-700 dark:border-red-900/60 dark:bg-red-950/40 dark:text-red-300"
                      )}>
                        <div role="alert" className="flex items-start gap-2">
                          <AlertCircle size={15} className="mt-0.5 shrink-0" />
                          <span>{outlineError.message}</span>
                        </div>
                        {outlineError.usageLimited && (
                          <button
                            type="button"
                            className="rounded-lg bg-brand-600 px-3 py-1.5 font-bold text-white hover:bg-brand-700"
                            onClick={() => {
                              setOutlineMethod('template');
                              if (hasOutline) clearOutlineError(episode.id);
                              else void generateScriptOutline(episode, 'template');
                            }}
                          >
                            {hasOutline ? 'Switch to free template' : 'Build free outline'}
                          </button>
                        )}
                      </div>
                    )}
                    <div className="space-y-2">
                      <textarea
                        aria-label={`Script Outline for ${episode.title}`}
                        value={outline}
                        placeholder="Write your own outline or build one from your talking points."
                        onChange={(e) => updateEpisode(episode.id, { scriptOutline: e.target.value })}
                        rows={8}
                        className="w-full bg-ink-50 dark:bg-ink-950/70 border border-ink-200 dark:border-ink-800 rounded-xl p-3.5 text-xs leading-relaxed font-mono text-ink-800 dark:text-ink-200 focus:outline-none focus:border-brand-500"
                      />
                      {hasOutline && (
                        <div className="flex justify-end">
                          <button
                            type="button"
                            onClick={() => copyToClipboard(outline, 'Script outline copied!')}
                            className="text-xs font-bold text-brand-700 hover:text-brand-800 dark:text-brand-300 flex items-center gap-1.5"
                          >
                            <Copy size={12} />
                            Copy Script Outline
                          </button>
                        </div>
                      )}
                    </div>
                  </div>
                </div>
              </>
            ) : (
              <>
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <h2 ref={episodeHeading} tabIndex={-1} className="text-2xl font-bold">Episode Planner</h2>
                  <button
                    type="button"
                    onClick={addEpisode}
                    className="inline-flex items-center gap-1.5 rounded-xl bg-brand-600 px-3 py-2 text-sm font-bold text-white"
                  >
                    <Plus size={16} />
                    New episode
                  </button>
                </div>
                {episodes.length > 0 ? (
                  <>
                    <div className="grid gap-3 sm:grid-cols-[1fr_auto]">
                      <label className="space-y-1.5 text-sm font-bold">
                        <span className="block">Search episodes</span>
                        <input
                          type="search"
                          value={episodeSearch}
                          onChange={event => setEpisodeSearch(event.target.value)}
                          placeholder="Title or description"
                          className="w-full rounded-xl border border-ink-200 bg-card px-3 py-2 font-normal dark:border-ink-700 dark:bg-ink-900"
                        />
                      </label>
                      <label className="space-y-1.5 text-sm font-bold">
                        <span className="block">Filter by status</span>
                        <select
                          value={episodeStatus}
                          onChange={event => setEpisodeStatus(event.target.value as typeof episodeStatus)}
                          className="w-full rounded-xl border border-ink-200 bg-card px-3 py-2 font-normal dark:border-ink-700 dark:bg-ink-900"
                        >
                          <option value="all">All statuses</option>
                          {Object.entries(EPISODE_STATUSES).map(([value, label]) => (
                            <option key={value} value={value}>{label}</option>
                          ))}
                        </select>
                      </label>
                    </div>
                    {visibleEpisodes.length > 0 ? (
                      <ul className="space-y-2">
                        {visibleEpisodes.map(item => (
                          <li key={item.id}>
                            <button
                              type="button"
                              onClick={() => openEpisode(item.id)}
                              className="flex w-full items-center justify-between gap-4 rounded-2xl border border-ink-200 bg-card p-4 text-left hover:border-brand-500 dark:border-ink-800 dark:bg-ink-900"
                            >
                              <span className="min-w-0">
                                <span className="block break-words font-bold">{item.title.trim() || 'Untitled episode'}</span>
                                <span className="block text-sm text-ink-600 dark:text-ink-400">{EPISODE_STATUSES[item.status]}</span>
                              </span>
                              <ChevronRight size={20} aria-hidden="true" className="shrink-0 text-brand-600 dark:text-brand-400" />
                            </button>
                          </li>
                        ))}
                      </ul>
                    ) : (
                      <div className="space-y-2">
                        <p role="status" className="text-sm text-ink-600 dark:text-ink-400">No episodes found.</p>
                        <button
                          type="button"
                          onClick={() => {
                            setEpisodeSearch('');
                            setEpisodeStatus('all');
                          }}
                          className="text-sm font-bold text-brand-700 dark:text-brand-400"
                        >
                          Clear filters
                        </button>
                      </div>
                    )}
                  </>
                ) : (
                  <p className="rounded-2xl border border-dashed border-ink-300 p-6 text-sm text-ink-600 dark:border-ink-700 dark:text-ink-400">
                    No episodes yet. Select New episode to start planning.
                  </p>
                )}
              </>
            )}
          </div>
        </ViewContainer>

        {/* GROWTH LAB VIEW */}
        <ViewContainer active={activeView === 'growth'}>
          <div className="space-y-6">
            <div>
              <h2 className="text-2xl font-bold mb-2">Growth Lab</h2>
              <p className="text-sm text-ink-500 dark:text-ink-400">Leverage free tools for rapid expansion.</p>
            </div>

            <div className="rounded-2xl overflow-hidden border border-ink-200 dark:border-ink-800 shadow-sm">
              <div className="brand-stage relative isolate overflow-hidden bg-ink-950 px-4 py-5 text-paper">
                <div aria-hidden="true" className="brand-waves absolute inset-y-0 right-0 -z-10 w-2/3 opacity-45" />
                <h3 className="font-display text-base leading-tight text-retro-lime sm:text-xl">The Shorts-First Strategy</h3>
              </div>
              <div className="p-4 bg-card dark:bg-ink-900">
                <p className="text-xs text-ink-500 dark:text-ink-400 mb-4">
                  Choose a short exchange that stands on its own and share it before the full episode.
                </p>
                <button 
                  onClick={() => copyToClipboard("OFF TASK PODCAST: New episode out now. Three hosts. Three perspectives. Listen through the link in bio. #OffTaskPodcast")}
                  className="w-full py-2 bg-brand-600 text-white rounded-xl text-xs font-bold flex items-center justify-center gap-2"
                >
                  <Copy size={14} />
                  COPY SOCIAL DRAFT
                </button>
              </div>
            </div>

            <div className="space-y-4">
              <h3 className="font-bold text-lg">Resource Vault</h3>
              <div className="grid grid-cols-1 gap-3">
                {RESOURCE_VAULT.map((resource, i) => (
                  <a
                    key={i}
                    href={resource.url}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="p-4 bg-card dark:bg-ink-900 border border-ink-200 dark:border-ink-800 rounded-2xl flex items-center justify-between hover:border-brand-500/50 transition-colors"
                  >
                    <div>
                      <p className="text-[10px] text-brand-700 dark:text-brand-300 font-bold uppercase tracking-widest">{resource.category}</p>
                      <p className="text-sm font-bold mt-1">{resource.name}</p>
                      <p className="text-xs text-ink-500 dark:text-ink-400 mt-1">{resource.description}</p>
                    </div>
                    <ChevronRight className="w-5 h-5 text-ink-300" />
                  </a>
                ))}
              </div>
            </div>
          </div>
        </ViewContainer>

        {/* SETTINGS VIEW */}
        <ViewContainer active={activeView === 'settings'}>
          <div className="space-y-6">
            <h2 className="text-2xl font-bold mb-2">System</h2>
            
            <div className="space-y-3">
              <div className="p-4 bg-card dark:bg-ink-900 border border-ink-200 dark:border-ink-800 rounded-2xl flex items-center justify-between">
                <div>
                  <p className="text-sm font-bold">Dark Mode</p>
                  <p className="text-xs text-ink-500 dark:text-ink-400">Easier on the eyes at night.</p>
                </div>
                <button 
                  onClick={() => setIsDarkMode(!isDarkMode)}
                  role="switch"
                  aria-label="Dark mode"
                  aria-checked={isDarkMode}
                  className={cn(
                    "w-12 h-6 rounded-full p-1 transition-colors duration-200",
                    isDarkMode ? "bg-brand-500" : "bg-ink-200"
                  )}
                >
                  <div className={cn(
                    "w-4 h-4 bg-card rounded-full transition-transform duration-200",
                    isDarkMode ? "translate-x-6" : "translate-x-0"
                  )} />
                </button>
              </div>

              <div className="p-4 bg-card dark:bg-ink-900 border border-ink-200 dark:border-ink-800 rounded-2xl flex items-center justify-between">
                <div>
                  <p className="text-sm font-bold">Offline Persistence</p>
                  <p className="text-xs text-ink-500 dark:text-ink-400">All data saved locally.</p>
                </div>
                <Database className="w-5 h-5 text-ink-300" />
              </div>

              <button 
                onClick={() => {
                  setPlan(INITIAL_PLAN);
                  setEpisodes(INITIAL_EPISODES);
                  showToast('Progress reset to defaults.');
                }}
                className="w-full p-4 text-red-500 text-sm font-bold border border-red-100 dark:border-red-900/30 rounded-2xl hover:bg-red-50 dark:hover:bg-red-900/10 transition-colors"
              >
                RESET ALL PROGRESS
              </button>
            </div>

            <div className="pt-6 text-center">
              <p className="text-xs text-ink-600 dark:text-ink-400">Off Task Podcast Planner</p>
            </div>
          </div>
        </ViewContainer>
      </main>

      {/* Bottom Navigation */}
      <nav aria-label="Main navigation" className="fixed inset-x-0 bottom-0 z-50 border-t border-ink-200 bg-card/95 pb-[env(safe-area-inset-bottom)] backdrop-blur-md dark:border-ink-800 dark:bg-ink-900/95">
        <div className="mx-auto flex max-w-2xl gap-1 px-3 py-2 sm:px-6">
          {([
            { id: 'home', icon: Home, label: 'Home' },
            { id: 'roadmap', icon: Map, label: 'Roadmap' },
            { id: 'episodes', icon: Mic2, label: 'Episodes' },
            { id: 'growth', icon: TrendingUp, label: 'Growth' },
            { id: 'settings', icon: Settings, label: 'System' },
          ] as const).map((item) => (
            <button
              key={item.id}
              type="button"
              aria-current={activeView === item.id ? 'page' : undefined}
              onClick={() => {
                setSelectedEpisodeId(null);
                setActiveView(item.id);
              }}
              className={cn(
                "flex min-h-14 min-w-0 flex-1 flex-col items-center justify-center gap-1 rounded-xl px-1 transition-colors",
                activeView === item.id
                  ? "bg-brand-50 text-brand-700 dark:bg-ink-800 dark:text-brand-300"
                  : "text-ink-600 hover:bg-ink-50 dark:text-ink-300 dark:hover:bg-ink-800"
              )}
            >
              <item.icon size={20} />
              <span className="text-[10px] font-bold uppercase tracking-wide">{item.label}</span>
            </button>
          ))}
        </div>
      </nav>
    </div>
  );
}

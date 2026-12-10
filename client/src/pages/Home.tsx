import { useEffect, useMemo, useState } from "react";
import {
  Activity, Archive, ArrowUpRight, BarChart3, Check, CheckCircle2, ChevronRight,
  CircleDot, Command, Filter, FolderKanban, Layers3, ListFilter, Search, ShieldAlert,
  Sparkles, Target, X, Zap,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Badge } from "@/components/ui/badge";
import { trpc } from "@/lib/trpc";

const domainOptions = ["Producto", "Jugabilidad", "Movimiento", "Mundos y mapas", "Personajes", "Objetos y sistemas", "Modos", "Multijugador", "Seguridad y red", "Social"];
const statusLabels = { pending: "Pendiente", in_progress: "En progreso", blocked: "Bloqueado", completed: "Completado" } as const;
const priorityLabels = { low: "Baja", medium: "Media", high: "Alta", critical: "Crítica" } as const;
const statusTone = { pending: "text-slate-300 border-slate-500/40 bg-slate-500/10", in_progress: "text-cyan-200 border-cyan-300/40 bg-cyan-300/10", blocked: "text-amber-200 border-amber-300/40 bg-amber-300/10", completed: "text-emerald-200 border-emerald-300/40 bg-emerald-300/10" } as const;
const priorityTone = { low: "text-slate-300", medium: "text-cyan-200", high: "text-amber-200", critical: "text-rose-200" } as const;

type Status = keyof typeof statusLabels;
type Priority = keyof typeof priorityLabels;

function Metric({ label, value, hint, accent = "cyan", icon: Icon }: { label: string; value: string; hint: string; accent?: "cyan" | "amber" | "rose"; icon: typeof Activity }) {
  const colors = { cyan: "text-[#19d3c5]", amber: "text-[#f2b84b]", rose: "text-rose-300" };
  return <div className="nexo-panel rounded-xl p-4">
    <div className="flex items-center justify-between text-[11px] uppercase tracking-[.18em] text-slate-500"><span>{label}</span><Icon className={`h-4 w-4 ${colors[accent]}`} /></div>
    <div className="mt-3 flex items-end justify-between gap-3"><strong className="font-mono text-3xl font-semibold tracking-tight text-slate-100">{value}</strong><span className="text-right text-xs text-slate-500">{hint}</span></div>
  </div>;
}

function StatusBadge({ status }: { status: Status }) {
  return <Badge variant="outline" className={`rounded-md border px-2 py-1 text-[10px] uppercase tracking-[.12em] ${statusTone[status]}`}><CircleDot className="mr-1 h-3 w-3" />{statusLabels[status]}</Badge>;
}

function PriorityMark({ priority }: { priority: Priority }) {
  return <span className={`inline-flex items-center gap-1 text-[10px] uppercase tracking-[.14em] ${priorityTone[priority]}`}><Zap className="h-3 w-3" />{priorityLabels[priority]}</span>;
}

export default function Home() {
  const [view, setView] = useState<"dashboard" | "matrix">("dashboard");
  const [search, setSearch] = useState("");
  const [domain, setDomain] = useState("");
  const [status, setStatus] = useState<Status | "">("");
  const [priority, setPriority] = useState<Priority | "">("");
  const [topic, setTopic] = useState("");
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [saved, setSaved] = useState(false);

  const stats = trpc.spec.stats.useQuery(undefined, { staleTime: 20_000 });
  const items = trpc.spec.list.useQuery({ search: search || undefined, domain: domain || undefined, topic: topic || undefined, status: status || undefined, priority: priority || undefined, limit: 80 }, { staleTime: 10_000 });
  const detail = trpc.spec.get.useQuery({ id: selectedId ?? 0 }, { enabled: selectedId !== null });
  const utils = trpc.useUtils();
  const update = trpc.spec.update.useMutation({
    onSuccess: async () => { setSaved(true); await Promise.all([utils.spec.list.invalidate(), utils.spec.stats.invalidate(), utils.spec.get.invalidate()]); setTimeout(() => setSaved(false), 1800); },
  });

  useEffect(() => {
    if (selectedId === null && items.data?.[0]) setSelectedId(items.data[0].id);
  }, [items.data, selectedId]);

  const activeItem = detail.data;
  const totalVisible = items.data?.length ?? 0;
  const completion = stats.data?.progress ?? 0;
  const blocked = stats.data?.byStatus.find(row => row.status === "blocked")?.count ?? 0;
  const inProgress = stats.data?.byStatus.find(row => row.status === "in_progress")?.count ?? 0;
  const activeFilters = [domain, status, priority].filter(Boolean).length;
  const topicOptions = useMemo(() => [...new Set((items.data ?? []).map(item => item.topic))].sort(), [items.data]);

  const clearFilters = () => { setSearch(""); setDomain(""); setTopic(""); setStatus(""); setPriority(""); };

  return <div className="nexo-grid min-h-screen bg-[#070d17] text-slate-100">
    <div className="mx-auto flex min-h-screen max-w-[1600px]">
      <aside className="hidden w-[250px] shrink-0 border-r border-slate-700/30 bg-[#08111d]/90 px-4 py-5 lg:flex lg:flex-col">
        <div className="flex items-center gap-3 px-2">
          <div className="flex h-10 w-10 items-center justify-center overflow-hidden rounded-xl bg-[#1c5167] shadow-[0_0_24px_rgba(25,211,197,.16)]"><img src="/nexora-logo.png" alt="NEXORA" className="h-full w-full object-cover" /></div>
          <div><div className="text-lg font-black tracking-[.18em] text-white">NEXORA</div><div className="nexo-mono text-[9px] tracking-[.24em] text-[#19d3c5]">FRONTIER / OPS</div></div>
        </div>
        <div className="my-7 border-t border-slate-700/30" />
        <p className="px-3 text-[10px] uppercase tracking-[.2em] text-slate-600">Espacio de trabajo</p>
        <nav className="mt-3 space-y-1">
          <button onClick={() => setView("dashboard")} className={`flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-left text-sm transition ${view === "dashboard" ? "bg-[#19d3c5]/10 text-[#6de8df]" : "text-slate-400 hover:bg-white/5 hover:text-white"}`}><BarChart3 className="h-4 w-4" /> Resumen <span className="ml-auto text-[10px] text-slate-600">01</span></button>
          <button onClick={() => setView("matrix")} className={`flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-left text-sm transition ${view === "matrix" ? "bg-[#19d3c5]/10 text-[#6de8df]" : "text-slate-400 hover:bg-white/5 hover:text-white"}`}><FolderKanban className="h-4 w-4" /> Matriz <span className="ml-auto text-[10px] text-slate-600">02</span></button>
        </nav>
        <div className="mt-auto rounded-xl border border-[#19d3c5]/20 bg-[#19d3c5]/5 p-3"><div className="flex items-center gap-2 text-xs font-semibold text-[#8ff1e9]"><Sparkles className="h-4 w-4" /> Siguiente decisión</div><p className="mt-2 text-xs leading-5 text-slate-500">La especificación completa está lista para indexarse por lotes.</p><button onClick={() => setView("matrix")} className="mt-3 inline-flex items-center gap-1 text-xs text-[#19d3c5]">Abrir matriz <ArrowUpRight className="h-3 w-3" /></button></div>
      </aside>

      <main className="min-w-0 flex-1">
        <header className="sticky top-0 z-10 border-b border-slate-700/30 bg-[#07101b]/90 px-5 py-4 backdrop-blur-xl lg:px-8">
          <div className="flex flex-wrap items-center justify-between gap-4"><div><div className="flex items-center gap-2 text-[10px] uppercase tracking-[.2em] text-[#19d3c5]"><Command className="h-3.5 w-3.5" /> NEXORA / CONTROL DE PRODUCCIÓN</div><h1 className="mt-1 text-2xl font-semibold tracking-tight text-white">{view === "dashboard" ? "Señal de avance" : "Matriz de requisitos"}</h1></div><div className="flex items-center gap-3"><span className="hidden text-xs text-slate-500 sm:inline">Sincronización activa</span><div className="flex items-center gap-2 rounded-full border border-emerald-300/20 bg-emerald-300/5 px-3 py-1.5 text-xs text-emerald-200"><span className="h-1.5 w-1.5 rounded-full bg-emerald-300 shadow-[0_0_10px_#6ee7b7]" /> Base persistente</div></div></div>
        </header>

        <div className="px-5 py-6 lg:px-8 lg:py-8">
          {view === "dashboard" ? <>
            <section className="mb-7 flex flex-col justify-between gap-5 md:flex-row md:items-end"><div><p className="max-w-2xl text-sm leading-6 text-slate-400">Una consola para convertir 100.000 fichas de trabajo en decisiones visibles, secuenciadas y conectadas con el futuro prototipo jugable.</p></div><Button onClick={() => setView("matrix")} className="w-fit bg-[#19d3c5] text-[#041014] hover:bg-[#6de8df]"><Target className="h-4 w-4" /> Abrir matriz</Button></section>
            <section className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4"><Metric label="Catálogo total" value="100.000" hint={`${stats.data?.indexed ?? 0} indexadas`} icon={Archive} /><Metric label="Avance verificable" value={`${completion}%`} hint="fichas completadas" icon={CheckCircle2} /><Metric label="En trabajo" value={String(inProgress)} hint="decisiones activas" icon={Activity} accent="amber" /><Metric label="Riesgo abierto" value={String(blocked)} hint="bloqueos" icon={ShieldAlert} accent="rose" /></section>
            <section className="mt-7 grid gap-5 xl:grid-cols-[1.1fr_.9fr]"><div className="nexo-panel rounded-xl p-5"><div className="flex items-start justify-between"><div><p className="text-[10px] uppercase tracking-[.2em] text-slate-500">Mapa de trabajo</p><h2 className="mt-1 text-lg font-semibold text-white">Cobertura por dominio</h2></div><Layers3 className="h-5 w-5 text-[#19d3c5]" /></div><div className="mt-6 space-y-4">{(stats.data?.byDomain ?? []).slice(0, 8).map(row => <div key={row.domain}><div className="mb-1.5 flex justify-between text-xs"><span className="text-slate-300">{row.domain}</span><span className="nexo-mono text-slate-500">{row.completed}/{row.count}</span></div><div className="h-1.5 overflow-hidden rounded-full bg-slate-800"><div className="h-full rounded-full bg-[#19d3c5] transition-all" style={{ width: `${row.count ? Math.round((row.completed / row.count) * 100) : 0}%` }} /></div></div>)}</div></div><div className="nexo-panel rounded-xl p-5"><div className="flex items-start justify-between"><div><p className="text-[10px] uppercase tracking-[.2em] text-slate-500">Lectura operativa</p><h2 className="mt-1 text-lg font-semibold text-white">Estado del sistema</h2></div><Activity className="h-5 w-5 text-[#f2b84b]" /></div><div className="mt-6 space-y-3">{(stats.data?.byStatus ?? []).map(row => <div key={row.status} className="flex items-center justify-between border-b border-slate-700/30 pb-3 last:border-0"><div className="flex items-center gap-2"><span className={`h-2 w-2 rounded-full ${row.status === "blocked" ? "bg-[#f2b84b]" : row.status === "completed" ? "bg-emerald-300" : row.status === "in_progress" ? "bg-[#19d3c5]" : "bg-slate-500"}`} /><span className="text-sm text-slate-300">{statusLabels[row.status as Status]}</span></div><span className="nexo-mono text-sm text-slate-500">{row.count}</span></div>)}</div><button onClick={() => setView("matrix")} className="mt-4 flex items-center gap-2 text-xs text-[#19d3c5]">Explorar fichas <ChevronRight className="h-3 w-3" /></button></div></section>
          </> : <>
            <section className="nexo-panel rounded-xl p-4"><div className="flex flex-col gap-3 xl:flex-row xl:items-center"><div className="relative min-w-0 flex-1"><Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-600" /><Input value={search} onChange={event => setSearch(event.target.value)} placeholder="Buscar por título, resumen o clave..." className="h-10 border-slate-700/50 bg-[#08111d] pl-9 text-sm text-slate-200 placeholder:text-slate-600" /></div><div className="flex flex-wrap items-center gap-2"><select value={domain} onChange={event => setDomain(event.target.value)} className="h-10 rounded-md border border-slate-700/50 bg-[#08111d] px-3 text-xs text-slate-300 outline-none"><option value="">Todos los dominios</option>{domainOptions.map(option => <option key={option}>{option}</option>)}</select><select value={topic} onChange={event => setTopic(event.target.value)} className="h-10 max-w-[170px] rounded-md border border-slate-700/50 bg-[#08111d] px-3 text-xs text-slate-300 outline-none"><option value="">Todos los temas</option>{topicOptions.map(option => <option key={option}>{option}</option>)}</select><select value={status} onChange={event => setStatus(event.target.value as Status | "")} className="h-10 rounded-md border border-slate-700/50 bg-[#08111d] px-3 text-xs text-slate-300 outline-none"><option value="">Todos los estados</option>{Object.entries(statusLabels).map(([key, label]) => <option key={key} value={key}>{label}</option>)}</select><select value={priority} onChange={event => setPriority(event.target.value as Priority | "")} className="h-10 rounded-md border border-slate-700/50 bg-[#08111d] px-3 text-xs text-slate-300 outline-none"><option value="">Prioridad</option>{Object.entries(priorityLabels).map(([key, label]) => <option key={key} value={key}>{label}</option>)}</select>{activeFilters > 0 && <button onClick={clearFilters} className="inline-flex h-10 items-center gap-1 px-2 text-xs text-[#19d3c5]"><X className="h-3.5 w-3.5" /> Limpiar</button>}</div></div><div className="mt-3 flex items-center gap-2 text-[11px] text-slate-600"><Filter className="h-3.5 w-3.5" /> {activeFilters ? `${activeFilters} filtros activos · ` : ""}{totalVisible} fichas visibles <span className="mx-1">·</span> fuente: seed de arquitectura</div></section>
            <section className="mt-5 grid gap-5 xl:grid-cols-[minmax(0,1.08fr)_minmax(330px,.92fr)]"><div className="nexo-panel overflow-hidden rounded-xl"><div className="flex items-center justify-between border-b border-slate-700/30 px-5 py-4"><div><p className="text-[10px] uppercase tracking-[.2em] text-slate-500">Requisitos indexados</p><h2 className="mt-1 text-base font-semibold text-white">Cola de decisiones</h2></div><span className="nexo-mono text-xs text-slate-600">{totalVisible.toString().padStart(3, "0")}</span></div><div className="nexo-scroll max-h-[630px] overflow-y-auto">{items.isLoading ? <div className="p-8 text-sm text-slate-500">Cargando catálogo...</div> : items.data?.length ? items.data.map(item => <button key={item.id} onClick={() => setSelectedId(item.id)} className={`group flex w-full gap-4 border-b border-slate-700/25 px-5 py-4 text-left transition hover:bg-white/[.035] ${selectedId === item.id ? "bg-[#19d3c5]/[.07]" : ""}`}><div className="mt-1 flex h-7 w-7 shrink-0 items-center justify-center rounded-md border border-slate-700/60 bg-[#08111d] text-slate-500"><ListFilter className="h-3.5 w-3.5" /></div><div className="min-w-0 flex-1"><div className="flex flex-wrap items-center gap-2"><span className="nexo-mono text-[10px] text-[#19d3c5]">{item.stableKey}</span><StatusBadge status={item.status as Status} /></div><h3 className="mt-1 truncate text-sm font-medium text-slate-200 group-hover:text-white">{item.title}</h3><p className="mt-1 line-clamp-2 text-xs leading-5 text-slate-500">{item.summary}</p><div className="mt-3 flex items-center gap-3"><PriorityMark priority={item.priority as Priority} /><span className="text-[10px] text-slate-600">{item.domain} / {item.topic}</span></div></div><ChevronRight className={`mt-1 h-4 w-4 shrink-0 ${selectedId === item.id ? "text-[#19d3c5]" : "text-slate-700"}`} /></button>) : <div className="p-8 text-sm text-slate-500">No hay fichas con estos filtros.</div>}</div></div>
              <div className="nexo-panel rounded-xl p-5">{activeItem ? <><div className="flex items-start justify-between gap-4"><div><div className="nexo-mono text-[10px] tracking-[.12em] text-[#19d3c5]">{activeItem.stableKey}</div><h2 className="mt-2 text-xl font-semibold leading-tight text-white">{activeItem.title}</h2><p className="mt-2 text-xs text-slate-500">{activeItem.domain} <span className="mx-1 text-slate-700">/</span> {activeItem.topic}</p></div><button onClick={() => setSelectedId(null)} className="text-slate-600 hover:text-white"><X className="h-4 w-4" /></button></div><p className="mt-5 text-sm leading-6 text-slate-300">{activeItem.summary}</p><div className="mt-5 grid grid-cols-2 gap-2"><label className="text-[10px] uppercase tracking-[.14em] text-slate-600">Estado<select value={activeItem.status} onChange={event => update.mutate({ id: activeItem.id, status: event.target.value as Status })} className="mt-1 h-9 w-full rounded-md border border-slate-700/50 bg-[#08111d] px-2 text-xs text-slate-200 outline-none">{Object.entries(statusLabels).map(([key, label]) => <option key={key} value={key}>{label}</option>)}</select></label><label className="text-[10px] uppercase tracking-[.14em] text-slate-600">Prioridad<select value={activeItem.priority} onChange={event => update.mutate({ id: activeItem.id, priority: event.target.value as Priority })} className="mt-1 h-9 w-full rounded-md border border-slate-700/50 bg-[#08111d] px-2 text-xs text-slate-200 outline-none">{Object.entries(priorityLabels).map(([key, label]) => <option key={key} value={key}>{label}</option>)}</select></label></div>{saved && <div className="mt-3 flex items-center gap-2 text-xs text-emerald-300"><Check className="h-3.5 w-3.5" /> Seguimiento guardado</div>}<div className="mt-6 space-y-4"><article><div className="mb-2 flex items-center gap-2 text-[10px] uppercase tracking-[.16em] text-slate-600"><Target className="h-3.5 w-3.5" /> Requisitos</div><p className="text-xs leading-5 text-slate-400">{activeItem.requirements}</p></article><article><div className="mb-2 flex items-center gap-2 text-[10px] uppercase tracking-[.16em] text-slate-600"><Layers3 className="h-3.5 w-3.5" /> Dependencias</div><p className="text-xs leading-5 text-slate-400">{activeItem.dependencies}</p></article><article><div className="mb-2 flex items-center gap-2 text-[10px] uppercase tracking-[.16em] text-slate-600"><CheckCircle2 className="h-3.5 w-3.5" /> Criterio de aceptación</div><p className="text-xs leading-5 text-slate-400">{activeItem.acceptanceCriteria}</p></article></div><div className="mt-6 rounded-lg border border-dashed border-slate-700/60 bg-[#08111d]/60 p-3"><div className="flex items-center gap-2 text-xs text-slate-400"><ArrowUpRight className="h-3.5 w-3.5 text-[#19d3c5]" /> Trazabilidad preparada</div><p className="mt-1 text-[11px] leading-5 text-slate-600">Aquí se enlazarán tareas, código, pruebas y evidencias del futuro prototipo.</p></div></> : <div className="flex min-h-[360px] flex-col items-center justify-center text-center"><div className="flex h-12 w-12 items-center justify-center rounded-full border border-slate-700/50 bg-[#08111d]"><Search className="h-5 w-5 text-slate-600" /></div><p className="mt-4 text-sm text-slate-400">Selecciona una ficha para ver su contexto.</p></div>}</div>
            </section>
          </>}
        </div>
        <footer className="px-5 pb-6 text-[10px] uppercase tracking-[.18em] text-slate-700 lg:px-8">NEXORA / FRONTIER OPS <span className="mx-2">·</span> Panel de producción v0.1</footer>
      </main>
    </div>
  </div>;
}

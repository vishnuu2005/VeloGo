import React, { useCallback, useEffect, useState } from 'react';
import { ArrowLeftRight, CalendarClock, Loader2, Users } from 'lucide-react';
import { formatDateTime, getLocalDateTimeInputValue } from '../featureValidation';
import { RidePool, ridePoolApi } from '../../services/ridePoolApi';

interface Props {
  userId: string;
  userName: string;
  onNotice: (message: string, tone?: 'success' | 'error' | 'info') => void;
}

const field =
  'w-full rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-sm outline-none focus:border-violet-400 focus:ring-2 focus:ring-violet-100';

type PoolForm = {
  originArea: string;
  destinationArea: string;
  departureTime: string;
  maxSeats: number;
};

const initialForm = (): PoolForm => ({
  originArea: '',
  destinationArea: '',
  departureTime: getLocalDateTimeInputValue(new Date(Date.now() + 2 * 60 * 60_000)),
  maxSeats: 3,
});

export const RidePoolingModule: React.FC<Props> = ({ onNotice }) => {
  const [pools, setPools] = useState<RidePool[]>([]);
  const [joinedIds, setJoinedIds] = useState<string[]>([]);
  const [form, setForm] = useState<PoolForm>(initialForm);
  const [originFilter, setOriginFilter] = useState('');
  const [destFilter, setDestFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [creating, setCreating] = useState(false);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const loadPools = useCallback(async () => {
    setLoading(true);
    setErrorMsg(null);
    try {
      const data = await ridePoolApi.listOpen(originFilter, destFilter);
      setPools(data);
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Unable to load ride pools.';
      setErrorMsg(msg);
      onNotice(msg, 'error');
    } finally {
      setLoading(false);
    }
  }, [originFilter, destFilter, onNotice]);

  useEffect(() => {
    void loadPools();
  }, [loadPools]);

  const setValue = <K extends keyof PoolForm>(key: K, value: PoolForm[K]) =>
    setForm((current) => ({ ...current, [key]: value }));

  const createPool = async (event: React.FormEvent) => {
    event.preventDefault();
    setErrorMsg(null);
    if (!form.originArea.trim() || !form.destinationArea.trim()) {
      const msg = 'Origin area and destination area are required.';
      setErrorMsg(msg);
      onNotice(msg, 'error');
      return;
    }

    const departureTime = form.departureTime.length === 16 ? `${form.departureTime}:00` : form.departureTime;
    setCreating(true);
    try {
      const created = await ridePoolApi.create({
        originArea: form.originArea.trim(),
        destinationArea: form.destinationArea.trim(),
        departureTime,
        maxSeats: Number(form.maxSeats),
      });
      setPools((current) => [created, ...current]);
      setForm(initialForm());
      onNotice('Ride pool published.', 'success');
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Unable to publish ride pool.';
      setErrorMsg(msg);
      onNotice(msg, 'error');
    } finally {
      setCreating(false);
    }
  };

  const handleJoin = async (pool: RidePool) => {
    setBusyId(pool.id);
    setErrorMsg(null);
    try {
      const updated = await ridePoolApi.join(pool.id);
      setPools((current) => current.map((item) => (item.id === pool.id ? updated : item)));
      setJoinedIds((current) => [...current, pool.id]);
      onNotice('Joined ride pool!', 'success');
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Unable to join ride pool.';
      setErrorMsg(msg);
      onNotice(msg, 'error');
    } finally {
      setBusyId(null);
    }
  };

  const handleLeave = async (pool: RidePool) => {
    setBusyId(pool.id);
    setErrorMsg(null);
    try {
      const updated = await ridePoolApi.leave(pool.id);
      setPools((current) => current.map((item) => (item.id === pool.id ? updated : item)));
      setJoinedIds((current) => current.filter((id) => id !== pool.id));
      onNotice('Left ride pool.', 'info');
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Unable to leave ride pool.';
      setErrorMsg(msg);
      onNotice(msg, 'error');
    } finally {
      setBusyId(null);
    }
  };

  return (
    <section className="space-y-5">
      <div className="flex flex-col justify-between gap-2 sm:flex-row sm:items-end">
        <div>
          <h2 className="text-xl font-black text-slate-900">Ride-pooling discovery</h2>
          <p className="mt-1 text-sm text-slate-500">
            Browse open carpools by origin and destination, or publish a new pool.
          </p>
        </div>
        <span className="inline-flex items-center gap-1.5 rounded-full bg-violet-50 px-3 py-1 text-xs font-bold text-violet-700">
          <Users className="h-3.5 w-3.5" /> {pools.length} open pool(s)
        </span>
      </div>

      {errorMsg && (
        <div role="alert" className="rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-xs font-bold text-rose-700">
          {errorMsg}
        </div>
      )}

      <form onSubmit={createPool} className="grid gap-3 rounded-2xl border border-violet-100 bg-violet-50/40 p-5 sm:grid-cols-2">
        <div className="sm:col-span-2">
          <h3 className="font-extrabold text-slate-900">Publish a ride pool</h3>
        </div>
        <label className="block">
          <span className="mb-1 block text-xs font-bold uppercase text-slate-500">Origin area</span>
          <input
            className={field}
            value={form.originArea}
            onChange={(e) => setValue('originArea', e.target.value)}
            placeholder="e.g. Indiranagar"
            disabled={creating}
          />
        </label>
        <label className="block">
          <span className="mb-1 block text-xs font-bold uppercase text-slate-500">Destination area</span>
          <input
            className={field}
            value={form.destinationArea}
            onChange={(e) => setValue('destinationArea', e.target.value)}
            placeholder="e.g. Whitefield"
            disabled={creating}
          />
        </label>
        <label className="block">
          <span className="mb-1 block text-xs font-bold uppercase text-slate-500">Departure time</span>
          <input
            type="datetime-local"
            className={field}
            min={getLocalDateTimeInputValue()}
            value={form.departureTime}
            onChange={(e) => setValue('departureTime', e.target.value)}
            disabled={creating}
          />
        </label>
        <label className="block">
          <span className="mb-1 block text-xs font-bold uppercase text-slate-500">Max seats</span>
          <input
            type="number"
            min="1"
            max="6"
            className={field}
            value={form.maxSeats}
            onChange={(e) => setValue('maxSeats', Number(e.target.value))}
            disabled={creating}
          />
        </label>
        <div className="flex justify-end sm:col-span-2">
          <button
            type="submit"
            disabled={creating}
            className="inline-flex items-center gap-2 rounded-xl bg-violet-600 px-5 py-2.5 text-sm font-bold text-white hover:bg-violet-700 disabled:opacity-60"
          >
            {creating && <Loader2 className="h-4 w-4 animate-spin" />}
            {creating ? 'Publishing...' : 'Publish Ride Pool'}
          </button>
        </div>
      </form>

      <div className="grid gap-2 sm:grid-cols-2">
        <input
          className={field}
          value={originFilter}
          onChange={(e) => setOriginFilter(e.target.value)}
          placeholder="Filter by origin area..."
        />
        <input
          className={field}
          value={destFilter}
          onChange={(e) => setDestFilter(e.target.value)}
          placeholder="Filter by destination area..."
        />
      </div>

      {loading ? (
        <div className="flex items-center justify-center gap-2 rounded-2xl border border-slate-200 bg-white p-10 text-sm font-semibold text-slate-500">
          <Loader2 className="h-4 w-4 animate-spin text-violet-600" /> Loading open pools...
        </div>
      ) : pools.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 p-10 text-center">
          <ArrowLeftRight className="mx-auto h-7 w-7 text-slate-300" />
          <p className="mt-2 font-bold text-slate-700">No open ride pools match</p>
          <p className="mt-1 text-sm text-slate-500">Try clearing filters or publish a new pool above.</p>
        </div>
      ) : (
        <div className="grid gap-3 md:grid-cols-2">
          {pools.map((pool) => {
            const isJoined = joinedIds.includes(pool.id);
            const isBusy = busyId === pool.id;
            return (
              <article key={pool.id} className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <p className="font-extrabold text-slate-900">
                      {pool.originArea} <span className="text-slate-400">→</span> {pool.destinationArea}
                    </p>
                    <p className="mt-1 inline-flex items-center gap-1 text-xs text-slate-500">
                      <CalendarClock className="h-3.5 w-3.5" /> {formatDateTime(pool.departureTime)}
                    </p>
                  </div>
                  <span className="rounded-full bg-emerald-50 px-2.5 py-1 text-[11px] font-black text-emerald-700">
                    {pool.availableSeats} / {pool.maxSeats} seats left
                  </span>
                </div>
                <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-3">
                  <span className="text-[11px] font-bold uppercase text-slate-400">{pool.status}</span>
                  <div className="flex gap-2">
                    {!isJoined ? (
                      <button
                        type="button"
                        onClick={() => void handleJoin(pool)}
                        disabled={isBusy || pool.availableSeats <= 0}
                        className="rounded-xl bg-violet-600 px-3.5 py-1.5 text-xs font-bold text-white hover:bg-violet-700 disabled:opacity-50"
                      >
                        {isBusy ? 'Joining...' : 'Join'}
                      </button>
                    ) : (
                      <button
                        type="button"
                        onClick={() => void handleLeave(pool)}
                        disabled={isBusy}
                        className="rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-1.5 text-xs font-bold text-rose-700 hover:bg-rose-100 disabled:opacity-50"
                      >
                        {isBusy ? 'Leaving...' : 'Leave'}
                      </button>
                    )}
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </section>
  );
};

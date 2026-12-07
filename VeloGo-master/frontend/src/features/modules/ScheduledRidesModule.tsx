import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { AlertTriangle, CalendarClock, CarFront, Clock3, Loader2, MapPin, Trash2, X } from 'lucide-react';
import { formatDateTime, getLocalDateTimeInputValue } from '../featureValidation';
import { createCalendarDownload, exportScheduledRidesToIcs } from '../featureCalendar';
import { ScheduledRideRecord } from '../featureModels';
import { ScheduledRide, scheduledRidesApi } from '../../services/scheduledRidesApi';

interface Props {
  userId: string;
  onNotice: (message: string, tone?: 'success' | 'error' | 'info') => void;
}

type FormState = {
  pickupLocation: string;
  dropLocation: string;
  scheduledTime: string;
};

const emptyForm = (): FormState => ({
  pickupLocation: '',
  dropLocation: '',
  scheduledTime: getLocalDateTimeInputValue(new Date(Date.now() + 60 * 60_000)),
});

const inputClass =
  'w-full rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-sm outline-none transition focus:border-indigo-400 focus:ring-2 focus:ring-indigo-100';

const toBackendLocalDateTime = (value: string): string => {
  if (!value) return value;
  return value.length === 16 ? `${value}:00` : value;
};

const toCalendarRecord = (ride: ScheduledRide): ScheduledRideRecord => ({
  id: ride.id,
  pickup: ride.pickupLocation,
  destination: ride.dropLocation,
  vehicle: 'CAB',
  scheduledAt: ride.scheduledTime,
  passengerCount: 1,
  note: '',
  reminderMinutes: 30,
  estimatedFare: null,
  status: ride.status,
  createdAt: ride.createdAt,
  updatedAt: ride.createdAt,
  version: 1,
});

export const ScheduledRidesModule: React.FC<Props> = ({ userId, onNotice }) => {
  const [records, setRecords] = useState<ScheduledRide[]>([]);
  const [form, setForm] = useState<FormState>(emptyForm);
  const [filter, setFilter] = useState<'ALL' | 'SCHEDULED' | 'CANCELLED' | 'COMPLETED'>('ALL');
  const [search, setSearch] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [errorBanner, setErrorBanner] = useState<string | null>(null);

  const loadRides = useCallback(async () => {
    if (!userId) return;
    setLoading(true);
    setErrorBanner(null);
    try {
      const data = await scheduledRidesApi.getByUserId(userId);
      setRecords(data);
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Failed to load scheduled rides.';
      setErrorBanner(message);
      onNotice(message, 'error');
    } finally {
      setLoading(false);
    }
  }, [userId, onNotice]);

  useEffect(() => {
    void loadRides();
  }, [loadRides]);

  const visibleRecords = useMemo(
    () =>
      records
        .filter((record) => filter === 'ALL' || record.status === filter)
        .filter((record) =>
          `${record.pickupLocation} ${record.dropLocation}`.toLowerCase().includes(search.toLowerCase())
        )
        .sort((a, b) => a.scheduledTime.localeCompare(b.scheduledTime)),
    [records, filter, search]
  );

  const updateField = <K extends keyof FormState>(key: K, value: FormState[K]) =>
    setForm((current) => ({ ...current, [key]: value }));

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setErrorBanner(null);

    const pickupLocation = form.pickupLocation.trim();
    const dropLocation = form.dropLocation.trim();
    if (!pickupLocation || !dropLocation) {
      const msg = 'Pickup location and drop location are required.';
      setErrorBanner(msg);
      onNotice(msg, 'error');
      return;
    }

    if (!form.scheduledTime || new Date(form.scheduledTime).getTime() <= Date.now()) {
      const msg = 'Scheduled time must be in the future.';
      setErrorBanner(msg);
      onNotice(msg, 'error');
      return;
    }

    setSubmitting(true);
    try {
      const created = await scheduledRidesApi.create({
        userId,
        pickupLocation,
        dropLocation,
        scheduledTime: toBackendLocalDateTime(form.scheduledTime),
      });
      setRecords((current) => [...current, created]);
      setForm(emptyForm());
      setShowForm(false);
      onNotice('Scheduled ride created.', 'success');
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Unable to schedule ride.';
      setErrorBanner(message);
      onNotice(message, 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const cancel = async (record: ScheduledRide) => {
    setErrorBanner(null);
    setBusyId(record.id);
    try {
      const updated = await scheduledRidesApi.cancel(record.id);
      setRecords((current) => current.map((item) => (item.id === record.id ? updated : item)));
      onNotice('Scheduled ride cancelled.', 'info');
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Unable to cancel scheduled ride.';
      setErrorBanner(message);
      onNotice(message, 'error');
    } finally {
      setBusyId(null);
    }
  };

  const remove = async (record: ScheduledRide) => {
    if (!window.confirm('Delete this scheduled ride?')) return;
    setErrorBanner(null);
    setBusyId(record.id);
    try {
      await scheduledRidesApi.delete(record.id);
      setRecords((current) => current.filter((item) => item.id !== record.id));
      onNotice('Scheduled ride deleted.', 'info');
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Unable to delete scheduled ride.';
      setErrorBanner(message);
      onNotice(message, 'error');
    } finally {
      setBusyId(null);
    }
  };

  const startNew = () => {
    setErrorBanner(null);
    setForm(emptyForm());
    setShowForm(true);
  };

  const upcomingCount = records.filter(
    (record) => record.status === 'SCHEDULED' && new Date(record.scheduledTime).getTime() > Date.now()
  ).length;
  const cancelledCount = records.filter((record) => record.status === 'CANCELLED').length;

  return (
    <section className="space-y-5">
      <div className="grid gap-3 sm:grid-cols-3">
        <Metric label="Saved plans" value={records.length} icon={<CalendarClock className="h-5 w-5" />} />
        <Metric label="Upcoming" value={upcomingCount} icon={<Clock3 className="h-5 w-5" />} />
        <Metric label="Cancelled" value={cancelledCount} icon={<Trash2 className="h-5 w-5" />} />
      </div>

      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div>
          <h2 className="text-xl font-black text-slate-900">Scheduled rides</h2>
          <p className="mt-1 text-sm text-slate-500">Keep future travel plans organised before you need them.</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() =>
              createCalendarDownload(
                exportScheduledRidesToIcs(records.map(toCalendarRecord)),
                'velogo-scheduled-rides.ics'
              )
            }
            disabled={records.length === 0}
            className="rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-xs font-bold text-slate-600 disabled:opacity-50"
          >
            Export calendar
          </button>
          <button
            type="button"
            onClick={startNew}
            className="rounded-xl bg-indigo-600 px-4 py-2.5 text-sm font-bold text-white hover:bg-indigo-700"
          >
            + Schedule a ride
          </button>
        </div>
      </div>

      {errorBanner && (
        <div
          role="alert"
          className="flex items-start justify-between gap-3 rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800"
        >
          <div className="flex items-start gap-2.5">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-rose-600" />
            <div>
              <p className="font-bold">Could not complete scheduled ride action</p>
              <p className="mt-0.5 text-xs text-rose-700">{errorBanner}</p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => setErrorBanner(null)}
            aria-label="Dismiss error"
            className="rounded-lg p-1 text-rose-500 hover:bg-rose-100 hover:text-rose-700"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
      )}

      {showForm && (
        <form onSubmit={submit} className="grid gap-4 rounded-2xl border border-indigo-100 bg-indigo-50/50 p-5 sm:grid-cols-2">
          <div className="sm:col-span-2">
            <h3 className="font-extrabold text-slate-900">Plan a future ride</h3>
            <p className="text-xs text-slate-500">
              Schedule a pickup for a future time slot. Overlapping slots within 30 minutes are automatically rejected.
            </p>
          </div>
          <Field label="Pickup location">
            <input
              className={inputClass}
              value={form.pickupLocation}
              onChange={(event) => updateField('pickupLocation', event.target.value)}
              placeholder="e.g. Indiranagar Metro"
              disabled={submitting}
            />
          </Field>
          <Field label="Drop location">
            <input
              className={inputClass}
              value={form.dropLocation}
              onChange={(event) => updateField('dropLocation', event.target.value)}
              placeholder="e.g. Kempegowda Airport"
              disabled={submitting}
            />
          </Field>
          <Field label="Scheduled date and time">
            <input
              className={inputClass}
              type="datetime-local"
              min={getLocalDateTimeInputValue()}
              value={form.scheduledTime}
              onChange={(event) => updateField('scheduledTime', event.target.value)}
              disabled={submitting}
            />
          </Field>
          <div className="flex items-end justify-end gap-2 sm:col-span-2">
            <button
              type="button"
              onClick={() => setShowForm(false)}
              disabled={submitting}
              className="rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-bold text-slate-600 disabled:opacity-50"
            >
              Close
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="inline-flex items-center gap-2 rounded-xl bg-indigo-600 px-5 py-2 text-sm font-bold text-white hover:bg-indigo-700 disabled:opacity-60"
            >
              {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
              {submitting ? 'Scheduling...' : 'Save plan'}
            </button>
          </div>
        </form>
      )}

      <div className="flex flex-col gap-3 sm:flex-row">
        <input
          className={`${inputClass} sm:max-w-xs`}
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          placeholder="Search locations..."
        />
        <select
          className={`${inputClass} sm:max-w-48`}
          value={filter}
          onChange={(event) => setFilter(event.target.value as typeof filter)}
        >
          <option value="ALL">All plans</option>
          <option value="SCHEDULED">Scheduled</option>
          <option value="CANCELLED">Cancelled</option>
          <option value="COMPLETED">Completed</option>
        </select>
      </div>

      {loading ? (
        <div className="flex items-center justify-center gap-2 rounded-2xl border border-slate-200 bg-white px-5 py-10 text-sm font-semibold text-slate-500">
          <Loader2 className="h-4 w-4 animate-spin text-indigo-600" />
          Loading scheduled rides...
        </div>
      ) : visibleRecords.length === 0 ? (
        <EmptyState
          title="No scheduled rides yet"
          detail="Create a plan for your next appointment, class or journey."
        />
      ) : (
        <div className="grid gap-3">
          {visibleRecords.map((record) => {
            const isBusy = busyId === record.id;
            return (
              <article key={record.id} className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div className="flex items-start gap-3">
                    <div className="rounded-xl bg-indigo-50 p-3 text-indigo-600">
                      <CarFront className="h-5 w-5" />
                    </div>
                    <div>
                      <p className="font-extrabold text-slate-900">
                        {record.pickupLocation} <span className="text-slate-400">→</span> {record.dropLocation}
                      </p>
                      <p className="mt-1 text-xs text-slate-500">{formatDateTime(record.scheduledTime)}</p>
                    </div>
                  </div>
                  <StatusPill status={record.status} />
                </div>
                <div className="mt-4 flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 pt-3">
                  <span className="text-xs text-slate-400">Created {formatDateTime(record.createdAt)}</span>
                  <div className="flex gap-2">
                    {record.status === 'SCHEDULED' && (
                      <button
                        type="button"
                        onClick={() => void cancel(record)}
                        disabled={isBusy}
                        className="rounded-lg border border-rose-200 px-3 py-1.5 text-xs font-bold text-rose-600 hover:bg-rose-50 disabled:opacity-50"
                      >
                        {isBusy ? 'Cancelling...' : 'Cancel'}
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => void remove(record)}
                      disabled={isBusy}
                      className="rounded-lg px-2 py-1.5 text-xs font-bold text-slate-400 hover:text-rose-600 disabled:opacity-50"
                    >
                      Delete
                    </button>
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

const Field: React.FC<{ label: string; children: React.ReactNode }> = ({ label, children }) => (
  <label className="block">
    <span className="mb-1.5 block text-xs font-bold uppercase tracking-wide text-slate-500">{label}</span>
    {children}
  </label>
);

const Metric: React.FC<{ label: string; value: number; icon: React.ReactNode }> = ({ label, value, icon }) => (
  <div className="flex items-center gap-3 rounded-2xl border border-slate-200 bg-white p-4">
    <span className="rounded-xl bg-indigo-50 p-2 text-indigo-600">{icon}</span>
    <div>
      <p className="text-xs text-slate-500">{label}</p>
      <p className="text-xl font-black text-slate-900">{value}</p>
    </div>
  </div>
);

const EmptyState: React.FC<{ title: string; detail: string }> = ({ title, detail }) => (
  <div className="rounded-2xl border border-dashed border-slate-300 bg-slate-50 px-5 py-10 text-center">
    <MapPin className="mx-auto h-7 w-7 text-slate-300" />
    <p className="mt-2 font-bold text-slate-700">{title}</p>
    <p className="mt-1 text-sm text-slate-500">{detail}</p>
  </div>
);

const StatusPill: React.FC<{ status: string }> = ({ status }) => (
  <span
    className={`rounded-full px-2.5 py-1 text-[10px] font-black uppercase tracking-wide ${
      status === 'SCHEDULED'
        ? 'bg-emerald-50 text-emerald-700'
        : status === 'CANCELLED'
          ? 'bg-rose-50 text-rose-700'
          : 'bg-slate-100 text-slate-600'
    }`}
  >
    {status}
  </span>
);

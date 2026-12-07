import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { AlertTriangle, FileSearch, Loader2, Package, Search } from 'lucide-react';
import { formatDateTime } from '../featureValidation';
import { LostItemReportResponse, LostItemStatus, lostItemsApi } from '../../services/lostItemsApi';

interface Props {
  userId: string;
  phone?: string;
  onNotice: (message: string, tone?: 'success' | 'error' | 'info') => void;
}

type LostForm = {
  rideId: string;
  itemDescription: string;
};

const blankForm = (): LostForm => ({
  rideId: '',
  itemDescription: '',
});

const input =
  'w-full rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-sm outline-none focus:border-rose-400 focus:ring-2 focus:ring-rose-100';

const statusLabels: Record<LostItemStatus, string> = {
  REPORTED: 'Reported',
  FOUND: 'Found',
  RETURNED: 'Returned',
};

export const LostFoundModule: React.FC<Props> = ({ userId, onNotice }) => {
  const [reports, setReports] = useState<LostItemReportResponse[]>([]);
  const [form, setForm] = useState<LostForm>(blankForm);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState<'ALL' | LostItemStatus>('ALL');
  const [showForm, setShowForm] = useState(false);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const loadReports = useCallback(async () => {
    if (!userId) return;
    setLoading(true);
    setErrorMsg(null);
    try {
      const data = await lostItemsApi.getByUserId(userId);
      setReports(data);
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Unable to load lost item reports.';
      setErrorMsg(msg);
      onNotice(msg, 'error');
    } finally {
      setLoading(false);
    }
  }, [userId, onNotice]);

  useEffect(() => {
    void loadReports();
  }, [loadReports]);

  const visible = useMemo(
    () =>
      reports
        .filter((report) => statusFilter === 'ALL' || report.status === statusFilter)
        .filter((report) =>
          `${report.id} ${report.rideId || ''} ${report.itemDescription}`
            .toLowerCase()
            .includes(search.toLowerCase())
        ),
    [reports, statusFilter, search]
  );

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setErrorMsg(null);
    if (!form.itemDescription.trim()) {
      const msg = 'Please describe the lost item.';
      setErrorMsg(msg);
      onNotice(msg, 'error');
      return;
    }

    setSubmitting(true);
    try {
      const created = await lostItemsApi.create({
        userId,
        rideId: form.rideId.trim() || undefined,
        itemDescription: form.itemDescription.trim(),
      });
      setReports((current) => [created, ...current]);
      setForm(blankForm());
      setShowForm(false);
      onNotice('Lost item report submitted.', 'success');
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Unable to submit lost item report.';
      setErrorMsg(msg);
      onNotice(msg, 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const advanceStatus = async (report: LostItemReportResponse, nextStatus: LostItemStatus) => {
    setBusyId(report.id);
    setErrorMsg(null);
    try {
      const updated = await lostItemsApi.updateStatus(report.id, nextStatus);
      setReports((current) => current.map((item) => (item.id === report.id ? updated : item)));
      onNotice(`Report marked as ${statusLabels[nextStatus]}.`, 'info');
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Unable to update report status.';
      setErrorMsg(msg);
      onNotice(msg, 'error');
    } finally {
      setBusyId(null);
    }
  };

  const openCount = reports.filter((report) => report.status !== 'RETURNED').length;
  const returnedCount = reports.filter((report) => report.status === 'RETURNED').length;

  return (
    <section className="space-y-5">
      <div className="grid gap-3 sm:grid-cols-3">
        <Stat label="Total reports" value={reports.length} />
        <Stat label="Open reports" value={openCount} />
        <Stat label="Returned items" value={returnedCount} />
      </div>

      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-end">
        <div>
          <h2 className="text-xl font-black text-slate-900">Lost and found</h2>
          <p className="mt-1 text-sm text-slate-500">Report items left behind during a VeloGo ride.</p>
        </div>
        <button
          type="button"
          onClick={() => setShowForm((value) => !value)}
          className="rounded-xl bg-rose-600 px-4 py-2.5 text-sm font-bold text-white"
        >
          {showForm ? 'Hide form' : 'Report an item'}
        </button>
      </div>

      {errorMsg && (
        <div role="alert" className="flex items-start gap-2 rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-xs font-bold text-rose-700">
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{errorMsg}</span>
        </div>
      )}

      {showForm && (
        <form onSubmit={submit} className="grid gap-3 rounded-2xl border border-rose-100 bg-rose-50/50 p-5 sm:grid-cols-2">
          <div className="sm:col-span-2">
            <h3 className="font-extrabold text-slate-900">New lost-item report</h3>
          </div>
          <label className="block sm:col-span-2">
            <span className="mb-1.5 block text-xs font-bold uppercase text-slate-500">Ride ID (optional)</span>
            <input
              className={input}
              value={form.rideId}
              onChange={(event) => setForm((c) => ({ ...c, rideId: event.target.value }))}
              placeholder="Ride reference"
              disabled={submitting}
            />
          </label>
          <label className="block sm:col-span-2">
            <span className="mb-1.5 block text-xs font-bold uppercase text-slate-500">Item description</span>
            <textarea
              className={input}
              rows={3}
              maxLength={1000}
              value={form.itemDescription}
              onChange={(event) => setForm((c) => ({ ...c, itemDescription: event.target.value }))}
              placeholder="Colour, brand, distinguishing marks..."
              disabled={submitting}
            />
          </label>
          <div className="flex justify-end sm:col-span-2">
            <button
              type="submit"
              disabled={submitting}
              className="inline-flex items-center gap-2 rounded-xl bg-rose-600 px-5 py-2.5 text-sm font-bold text-white disabled:opacity-60"
            >
              {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
              {submitting ? 'Submitting...' : 'Submit report'}
            </button>
          </div>
        </form>
      )}

      <div className="flex flex-col gap-2 sm:flex-row">
        <div className="relative flex-1">
          <Search className="absolute left-3 top-3 h-4 w-4 text-slate-400" />
          <input
            className={`${input} pl-9`}
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Search by ride ID or description"
          />
        </div>
        <select
          className={`${input} sm:max-w-48`}
          value={statusFilter}
          onChange={(event) => setStatusFilter(event.target.value as typeof statusFilter)}
        >
          <option value="ALL">All statuses</option>
          {Object.entries(statusLabels).map(([key, value]) => (
            <option key={key} value={key}>
              {value}
            </option>
          ))}
        </select>
      </div>

      {loading ? (
        <div className="flex items-center justify-center gap-2 rounded-2xl border border-slate-200 bg-white p-10 text-sm font-semibold text-slate-500">
          <Loader2 className="h-4 w-4 animate-spin text-rose-600" /> Loading reports...
        </div>
      ) : visible.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 p-10 text-center">
          <Package className="mx-auto h-8 w-8 text-slate-300" />
          <p className="mt-2 font-bold text-slate-700">No reports found</p>
          <p className="mt-1 text-sm text-slate-500">Your submitted reports will appear here.</p>
        </div>
      ) : (
        <div className="grid gap-3">
          {visible.map((report) => {
            const isBusy = busyId === report.id;
            return (
              <article key={report.id} className="rounded-2xl border border-slate-200 bg-white p-4">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div className="flex items-start gap-3">
                    <span className="rounded-xl bg-rose-50 p-3 text-rose-600">
                      <FileSearch className="h-5 w-5" />
                    </span>
                    <div>
                      <h3 className="font-extrabold text-slate-900">{report.itemDescription}</h3>
                      <p className="mt-1 text-xs text-slate-500">
                        {report.rideId ? `Ride ${report.rideId} · ` : ''}
                        {formatDateTime(report.createdAt)}
                      </p>
                    </div>
                  </div>
                  <span
                    className={`rounded-full px-3 py-1 text-[10px] font-black ${
                      report.status === 'RETURNED'
                        ? 'bg-emerald-50 text-emerald-700'
                        : report.status === 'FOUND'
                          ? 'bg-sky-50 text-sky-700'
                          : 'bg-amber-50 text-amber-700'
                    }`}
                  >
                    {statusLabels[report.status]}
                  </span>
                </div>
                <div className="mt-3 flex justify-end gap-2 border-t border-slate-100 pt-3">
                  {report.status === 'REPORTED' && (
                    <button
                      type="button"
                      disabled={isBusy}
                      onClick={() => void advanceStatus(report, 'FOUND')}
                      className="rounded-lg border border-sky-200 bg-sky-50 px-3 py-1.5 text-xs font-bold text-sky-700 disabled:opacity-50"
                    >
                      Mark Found
                    </button>
                  )}
                  {report.status === 'FOUND' && (
                    <button
                      type="button"
                      disabled={isBusy}
                      onClick={() => void advanceStatus(report, 'RETURNED')}
                      className="rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-1.5 text-xs font-bold text-emerald-700 disabled:opacity-50"
                    >
                      Mark Returned
                    </button>
                  )}
                </div>
              </article>
            );
          })}
        </div>
      )}
    </section>
  );
};

const Stat: React.FC<{ label: string; value: number }> = ({ label, value }) => (
  <div className="rounded-2xl border border-slate-200 bg-white p-4">
    <p className="text-xs text-slate-500">{label}</p>
    <p className="mt-1 text-2xl font-black text-slate-900">{value}</p>
  </div>
);

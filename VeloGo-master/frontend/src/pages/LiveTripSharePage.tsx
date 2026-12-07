import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { AlertTriangle, CarFront, Clock, Loader2, MapPin, ShieldCheck } from 'lucide-react';
import { SharedTripStatusResponse, tripShareApi } from '../services/tripShareApi';

export const LiveTripSharePage: React.FC = () => {
  const { token } = useParams<{ token: string }>();
  const [trip, setTrip] = useState<SharedTripStatusResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!token) {
      setError('Missing trip share token.');
      setLoading(false);
      return;
    }

    let cancelled = false;
    const load = async () => {
      setLoading(true);
      setError(null);
      try {
        const data = await tripShareApi.getSharedTrip(token);
        if (!cancelled) setTrip(data);
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof Error
              ? err.message
              : 'This live trip link is invalid or has expired.'
          );
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    };

    void load();
    return () => {
      cancelled = true;
    };
  }, [token]);

  return (
    <div className="mx-auto max-w-xl px-4 py-12">
      <div className="rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
        <div className="flex items-center gap-3">
          <div className="rounded-2xl bg-indigo-50 p-3 text-indigo-600">
            <ShieldCheck className="h-6 w-6" />
          </div>
          <div>
            <h1 className="text-xl font-black text-slate-900">VeloGo Live Trip Status</h1>
            <p className="text-xs text-slate-500">Read-only shared ride progress</p>
          </div>
        </div>

        {loading ? (
          <div className="mt-8 flex items-center justify-center gap-2 py-10 text-sm font-semibold text-slate-500">
            <Loader2 className="h-5 w-5 animate-spin text-indigo-600" />
            Loading live trip status...
          </div>
        ) : error || !trip ? (
          <div className="mt-6 rounded-2xl border border-amber-200 bg-amber-50 p-6 text-center">
            <AlertTriangle className="mx-auto h-8 w-8 text-amber-600" />
            <h2 className="mt-3 text-base font-extrabold text-amber-950">Link Unavailable or Expired</h2>
            <p className="mt-1 text-xs text-amber-800">
              {error || 'This trip share link is no longer active.'}
            </p>
            <Link
              to="/"
              className="mt-4 inline-block rounded-xl bg-slate-900 px-4 py-2 text-xs font-bold text-white"
            >
              Go to VeloGo Home
            </Link>
          </div>
        ) : (
          <div className="mt-6 space-y-5">
            <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl bg-slate-50 p-4">
              <div className="flex items-center gap-2 text-xs font-bold text-slate-600">
                <CarFront className="h-4 w-4 text-indigo-600" />
                <span>{trip.vehicleCategory}</span>
              </div>
              <span className="rounded-full bg-emerald-100 px-3 py-1 text-xs font-black uppercase tracking-wide text-emerald-800">
                {trip.status}
              </span>
            </div>

            <div className="space-y-3 rounded-2xl border border-slate-100 p-4">
              <div className="flex items-start gap-3">
                <MapPin className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
                <div>
                  <p className="text-[10px] font-bold uppercase tracking-wide text-slate-400">Pickup</p>
                  <p className="text-sm font-bold text-slate-900">{trip.pickupAddress}</p>
                </div>
              </div>
              <div className="flex items-start gap-3">
                <MapPin className="mt-0.5 h-4 w-4 shrink-0 text-rose-600" />
                <div>
                  <p className="text-[10px] font-bold uppercase tracking-wide text-slate-400">Drop-off</p>
                  <p className="text-sm font-bold text-slate-900">{trip.destAddress}</p>
                </div>
              </div>
            </div>

            <div className="flex items-center justify-between rounded-2xl bg-indigo-50 px-4 py-3 text-xs font-bold text-indigo-900">
              <span className="inline-flex items-center gap-1.5">
                <Clock className="h-4 w-4 text-indigo-600" />
                Estimated Duration / ETA
              </span>
              <span>{trip.etaMinutes != null ? `${trip.etaMinutes} mins` : 'Calculating...'}</span>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};


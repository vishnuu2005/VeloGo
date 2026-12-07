import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  Check,
  ContactRound,
  Edit3,
  Loader2,
  Phone,
  Plus,
  ShieldAlert,
  ShieldCheck,
  Star,
  Trash2,
  UserRound,
} from 'lucide-react';
import { SosAlertResponse, TrustedContact, trustedContactsApi } from '../../services/trustedContactsApi';

interface Props {
  userId: string;
  onNotice: (message: string, tone?: 'success' | 'error' | 'info') => void;
}

type ContactForm = {
  name: string;
  phone: string;
  relationship: string;
  isPrimary: boolean;
};

const blank = (): ContactForm => ({
  name: '',
  phone: '',
  relationship: 'FAMILY',
  isPrimary: false,
});

const input =
  'w-full rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-sm outline-none focus:border-emerald-400 focus:ring-2 focus:ring-emerald-100';

const RELATIONSHIP_LABELS: Record<string, string> = {
  FAMILY: 'Family',
  FRIEND: 'Friend',
  COLLEAGUE: 'Colleague',
  OTHER: 'Other',
};

export const TrustedContactsModule: React.FC<Props> = ({ userId, onNotice }) => {
  const [contacts, setContacts] = useState<TrustedContact[]>([]);
  const [form, setForm] = useState<ContactForm>(blank);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [showForm, setShowForm] = useState(false);
  const [search, setSearch] = useState('');
  const [relationshipFilter, setRelationshipFilter] = useState('ALL');
  const [copiedId, setCopiedId] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const [showSosModal, setShowSosModal] = useState(false);
  const [sosLocation, setSosLocation] = useState('');
  const [sosMessage, setSosMessage] = useState('');
  const [sendingSos, setSendingSos] = useState(false);
  const [sosReceipt, setSosReceipt] = useState<SosAlertResponse | null>(null);

  const loadContacts = useCallback(async () => {
    if (!userId) return;
    setLoading(true);
    setErrorMessage(null);
    try {
      const data = await trustedContactsApi.getByUserId(userId);
      setContacts(data);
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Failed to load trusted contacts.';
      setErrorMessage(msg);
      onNotice(msg, 'error');
    } finally {
      setLoading(false);
    }
  }, [userId, onNotice]);

  useEffect(() => {
    void loadContacts();
  }, [loadContacts]);

  const visible = useMemo(
    () =>
      contacts
        .filter((contact) => relationshipFilter === 'ALL' || contact.relationship === relationshipFilter)
        .filter((contact) => `${contact.name} ${contact.phone}`.toLowerCase().includes(search.toLowerCase()))
        .sort((a, b) => Number(b.isPrimary) - Number(a.isPrimary) || a.name.localeCompare(b.name)),
    [contacts, relationshipFilter, search]
  );

  const update = <K extends keyof ContactForm>(key: K, value: ContactForm[K]) =>
    setForm((current) => ({ ...current, [key]: value }));

  const openNew = () => {
    setEditingId(null);
    setForm(blank());
    setErrorMessage(null);
    setShowForm(true);
  };

  const openEdit = (contact: TrustedContact) => {
    setEditingId(contact.id);
    setForm({
      name: contact.name,
      phone: contact.phone,
      relationship: contact.relationship,
      isPrimary: contact.isPrimary,
    });
    setErrorMessage(null);
    setShowForm(true);
  };

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setErrorMessage(null);
    if (!form.name.trim() || !form.phone.trim()) {
      const msg = 'Name and phone number are required.';
      setErrorMessage(msg);
      onNotice(msg, 'error');
      return;
    }

    setSubmitting(true);
    try {
      if (editingId) {
        await trustedContactsApi.update(editingId, {
          name: form.name.trim(),
          phone: form.phone.trim(),
          relationship: form.relationship,
          isPrimary: form.isPrimary,
        });
        onNotice('Trusted contact updated.', 'success');
      } else {
        await trustedContactsApi.create({
          userId,
          name: form.name.trim(),
          phone: form.phone.trim(),
          relationship: form.relationship,
          isPrimary: form.isPrimary,
        });
        onNotice('Trusted contact added.', 'success');
      }
      setForm(blank());
      setEditingId(null);
      setShowForm(false);
      await loadContacts();
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Unable to save trusted contact.';
      setErrorMessage(msg);
      onNotice(msg, 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const remove = async (contact: TrustedContact) => {
    if (!window.confirm(`Remove ${contact.name} from trusted contacts?`)) return;
    setBusyId(contact.id);
    setErrorMessage(null);
    try {
      await trustedContactsApi.delete(contact.id);
      setContacts((current) => current.filter((item) => item.id !== contact.id));
      onNotice('Contact removed.', 'info');
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Unable to remove contact.';
      setErrorMessage(msg);
      onNotice(msg, 'error');
    } finally {
      setBusyId(null);
    }
  };

  const makePrimary = async (contact: TrustedContact) => {
    setBusyId(contact.id);
    setErrorMessage(null);
    try {
      await trustedContactsApi.update(contact.id, { isPrimary: true });
      await loadContacts();
      onNotice(`${contact.name} is now your primary trusted contact.`, 'success');
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Unable to update primary contact.';
      setErrorMessage(msg);
      onNotice(msg, 'error');
    } finally {
      setBusyId(null);
    }
  };

  const copyPhone = async (contact: TrustedContact) => {
    try {
      await navigator.clipboard.writeText(contact.phone);
      setCopiedId(contact.id);
      window.setTimeout(() => setCopiedId(null), 1800);
    } catch {
      onNotice('Clipboard access is unavailable in this browser.', 'error');
    }
  };

  const handleConfirmSos = async () => {
    setSendingSos(true);
    setErrorMessage(null);
    try {
      const response = await trustedContactsApi.triggerSos({
        userId,
        location: sosLocation.trim() || undefined,
        message: sosMessage.trim() || undefined,
      });
      setSosReceipt(response);
      setShowSosModal(false);
      setSosLocation('');
      setSosMessage('');
      onNotice(`SOS alert sent to ${response.notifiedCount} trusted contact(s).`, 'success');
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Failed to send SOS alert.';
      setErrorMessage(msg);
      onNotice(msg, 'error');
    } finally {
      setSendingSos(false);
    }
  };

  return (
    <section className="space-y-5">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-end">
        <div>
          <h2 className="text-xl font-black text-slate-900">Trusted contacts</h2>
          <p className="mt-1 text-sm text-slate-500">
            Manage up to 5 emergency contacts and trigger instant SOS alerts.
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => setShowSosModal(true)}
            disabled={contacts.length === 0}
            className="inline-flex items-center gap-2 rounded-xl bg-rose-600 px-4 py-2.5 text-sm font-bold text-white shadow-sm hover:bg-rose-700 disabled:opacity-40"
          >
            <ShieldAlert className="h-4 w-4" /> One-Tap SOS
          </button>
          <button
            type="button"
            onClick={openNew}
            disabled={contacts.length >= 5}
            className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-bold text-white disabled:opacity-40"
          >
            <Plus className="h-4 w-4" /> Add contact
          </button>
        </div>
      </div>

      <div className="grid gap-3 sm:grid-cols-3">
        <Metric label="Saved contacts" value={`${contacts.length} / 5`} />
        <Metric
          label="Primary contact"
          value={contacts.find((contact) => contact.isPrimary)?.name || 'Not set'}
        />
        <Metric label="SOS status" value={sosReceipt ? `Sent (${sosReceipt.notifiedCount})` : 'Ready'} />
      </div>

      {errorMessage && (
        <div role="alert" className="flex items-start gap-2.5 rounded-2xl border border-rose-200 bg-rose-50 p-3.5 text-sm text-rose-800">
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-rose-600" />
          <span>{errorMessage}</span>
        </div>
      )}

      {sosReceipt && (
        <div className="rounded-2xl border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-900">
          <p className="font-extrabold">Emergency SOS Alert Sent (ID: {sosReceipt.alertId})</p>
          <p className="mt-1 text-xs text-emerald-800">
            Notified {sosReceipt.notifiedCount} contact(s) · Location: {sosReceipt.location}
          </p>
        </div>
      )}

      {showForm && (
        <form onSubmit={submit} className="grid gap-3 rounded-2xl border border-emerald-100 bg-emerald-50/50 p-5 sm:grid-cols-2">
          <div className="sm:col-span-2">
            <h3 className="font-extrabold text-slate-900">{editingId ? 'Edit contact' : 'Add trusted contact'}</h3>
            <p className="text-xs text-slate-500">Add up to 5 verified emergency contacts.</p>
          </div>
          <Field label="Full name">
            <input
              className={input}
              value={form.name}
              onChange={(event) => update('name', event.target.value)}
              placeholder="Contact name"
              disabled={submitting}
            />
          </Field>
          <Field label="Phone number">
            <input
              className={input}
              value={form.phone}
              onChange={(event) => update('phone', event.target.value)}
              placeholder="+919876543210"
              disabled={submitting}
            />
          </Field>
          <Field label="Relationship">
            <select
              className={input}
              value={form.relationship}
              onChange={(event) => update('relationship', event.target.value)}
              disabled={submitting}
            >
              <option value="FAMILY">Family</option>
              <option value="FRIEND">Friend</option>
              <option value="COLLEAGUE">Colleague</option>
              <option value="OTHER">Other</option>
            </select>
          </Field>
          <div className="flex items-end pb-2">
            <label className="flex items-center gap-2 text-xs font-semibold text-slate-600">
              <input
                type="checkbox"
                checked={form.isPrimary}
                onChange={(event) => update('isPrimary', event.target.checked)}
                disabled={submitting}
              />
              Make primary contact
            </label>
          </div>
          <div className="flex justify-end gap-2 sm:col-span-2">
            <button
              type="button"
              onClick={() => setShowForm(false)}
              disabled={submitting}
              className="rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-bold text-slate-600"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting || (!editingId && contacts.length >= 5)}
              className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-5 py-2 text-sm font-bold text-white disabled:opacity-50"
            >
              {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
              {editingId ? 'Save changes' : 'Save contact'}
            </button>
          </div>
        </form>
      )}

      <div className="flex flex-col gap-2 sm:flex-row">
        <input
          className={`${input} flex-1`}
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          placeholder="Search contacts"
        />
        <select
          className={`${input} sm:max-w-48`}
          value={relationshipFilter}
          onChange={(event) => setRelationshipFilter(event.target.value)}
        >
          <option value="ALL">All relationships</option>
          <option value="FAMILY">Family</option>
          <option value="FRIEND">Friend</option>
          <option value="COLLEAGUE">Colleague</option>
          <option value="OTHER">Other</option>
        </select>
      </div>

      {loading ? (
        <div className="flex items-center justify-center gap-2 rounded-2xl border border-slate-200 bg-white p-10 text-sm font-semibold text-slate-500">
          <Loader2 className="h-4 w-4 animate-spin text-emerald-600" /> Loading trusted contacts...
        </div>
      ) : visible.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 p-10 text-center">
          <ContactRound className="mx-auto h-8 w-8 text-slate-300" />
          <p className="mt-2 font-bold text-slate-700">No trusted contacts found</p>
          <p className="mt-1 text-sm text-slate-500">Add family or friends you may want to notify during a trip.</p>
        </div>
      ) : (
        <div className="grid gap-3 md:grid-cols-2">
          {visible.map((contact) => {
            const isBusy = busyId === contact.id;
            return (
              <article key={contact.id} className="rounded-2xl border border-slate-200 bg-white p-4">
                <div className="flex items-start gap-3">
                  <span className="rounded-xl bg-emerald-50 p-3 text-emerald-700">
                    <UserRound className="h-5 w-5" />
                  </span>
                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <h3 className="font-extrabold text-slate-900">{contact.name}</h3>
                      {contact.isPrimary && (
                        <span className="rounded-full bg-amber-50 px-2 py-0.5 text-[9px] font-black text-amber-700">
                          <Star className="mr-1 inline h-3 w-3" />Primary
                        </span>
                      )}
                    </div>
                    <p className="mt-1 text-xs text-slate-500">
                      {RELATIONSHIP_LABELS[contact.relationship] || contact.relationship}
                    </p>
                    <button
                      type="button"
                      onClick={() => void copyPhone(contact)}
                      className="mt-2 inline-flex items-center gap-1 text-sm font-semibold text-emerald-700"
                    >
                      <Phone className="h-3.5 w-3.5" />
                      {contact.phone}
                      {copiedId === contact.id && <Check className="h-3.5 w-3.5" />}
                    </button>
                  </div>
                </div>
                <div className="mt-4 flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 pt-3">
                  <span className="inline-flex items-center gap-1 text-[10px] text-slate-500">
                    <ShieldCheck className="h-3 w-3" /> Ready for SOS alerts
                  </span>
                  <div className="flex gap-1">
                    <button
                      type="button"
                      onClick={() => void makePrimary(contact)}
                      disabled={isBusy}
                      title="Set primary"
                      className="rounded-lg p-2 text-slate-400 hover:text-amber-500 disabled:opacity-40"
                    >
                      <Star className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => openEdit(contact)}
                      disabled={isBusy}
                      title="Edit"
                      className="rounded-lg p-2 text-slate-400 hover:text-emerald-600 disabled:opacity-40"
                    >
                      <Edit3 className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => void remove(contact)}
                      disabled={isBusy}
                      title="Remove"
                      className="rounded-lg p-2 text-slate-400 hover:text-rose-600 disabled:opacity-40"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      )}

      {showSosModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <div className="flex items-center gap-3">
              <div className="rounded-xl bg-rose-100 p-2.5 text-rose-600">
                <ShieldAlert className="h-6 w-6" />
              </div>
              <div>
                <h3 className="text-lg font-black text-slate-900">Confirm Emergency SOS</h3>
                <p className="text-xs text-slate-500">
                  This will alert all {contacts.length} of your trusted contact(s).
                </p>
              </div>
            </div>
            <div className="mt-4 space-y-3">
              <Field label="Current location (optional)">
                <input
                  className={input}
                  value={sosLocation}
                  onChange={(e) => setSosLocation(e.target.value)}
                  placeholder="e.g. MG Road Metro, Bengaluru"
                  disabled={sendingSos}
                />
              </Field>
              <Field label="Emergency message (optional)">
                <input
                  className={input}
                  value={sosMessage}
                  onChange={(e) => setSosMessage(e.target.value)}
                  placeholder="Need immediate assistance"
                  disabled={sendingSos}
                />
              </Field>
            </div>
            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowSosModal(false)}
                disabled={sendingSos}
                className="rounded-xl border border-slate-200 px-4 py-2 text-sm font-bold text-slate-600"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => void handleConfirmSos()}
                disabled={sendingSos}
                className="inline-flex items-center gap-2 rounded-xl bg-rose-600 px-4 py-2 text-sm font-bold text-white hover:bg-rose-700 disabled:opacity-60"
              >
                {sendingSos && <Loader2 className="h-4 w-4 animate-spin" />}
                {sendingSos ? 'Sending SOS...' : 'Send SOS Alert'}
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
};

const Field: React.FC<{ label: string; children: React.ReactNode }> = ({ label, children }) => (
  <label className="block">
    <span className="mb-1.5 block text-xs font-bold uppercase text-slate-500">{label}</span>
    {children}
  </label>
);

const Metric: React.FC<{ label: string; value: string | number }> = ({ label, value }) => (
  <div className="rounded-2xl border border-slate-200 bg-white p-4">
    <p className="text-xs text-slate-500">{label}</p>
    <p className="mt-1 truncate text-xl font-black text-slate-900">{value}</p>
  </div>
);

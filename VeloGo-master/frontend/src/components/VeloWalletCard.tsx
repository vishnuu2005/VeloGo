import React, { useCallback, useEffect, useState } from 'react';
import { ArrowDownLeft, ArrowUpRight, Loader2, Plus, Wallet } from 'lucide-react';
import { walletApi, WalletResponse, WalletTransaction } from '../services/walletApi';

interface VeloWalletCardProps {
  userId: string;
}

const QUICK_AMOUNTS = [100, 250, 500, 1000];

export const VeloWalletCard: React.FC<VeloWalletCardProps> = ({ userId }) => {
  const [wallet, setWallet] = useState<WalletResponse | null>(null);
  const [transactions, setTransactions] = useState<WalletTransaction[]>([]);
  const [loading, setLoading] = useState(true);
  const [toppingUp, setToppingUp] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadWallet = useCallback(async () => {
    if (!userId) return;
    setLoading(true);
    setError(null);
    try {
      const [bal, tx] = await Promise.all([
        walletApi.getBalance(userId),
        walletApi.getTransactions(userId),
      ]);
      setWallet(bal);
      setTransactions(tx);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to load VeloWallet.');
    } finally {
      setLoading(false);
    }
  }, [userId]);

  useEffect(() => {
    void loadWallet();
  }, [loadWallet]);

  const handleQuickTopUp = async (amount: number) => {
    setToppingUp(true);
    setError(null);
    try {
      const updated = await walletApi.topUp(userId, amount, `Quick top-up ₹${amount}`);
      setWallet(updated);
      const tx = await walletApi.getTransactions(userId);
      setTransactions(tx);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Top-up failed.');
    } finally {
      setToppingUp(false);
    }
  };

  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <div className="rounded-xl bg-indigo-50 p-3 text-indigo-600">
            <Wallet className="h-5 w-5" />
          </div>
          <div>
            <h3 className="text-base font-black text-slate-900">VeloWallet</h3>
            <p className="text-xs text-slate-500">Instant cashless ride payments</p>
          </div>
        </div>
        <div className="text-right">
          <p className="text-[10px] font-bold uppercase tracking-wide text-slate-400">Available Balance</p>
          <p className="text-2xl font-black text-slate-900">
            ₹{Number(wallet?.balance || 0).toFixed(2)}
          </p>
        </div>
      </div>

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 px-3 py-2 text-xs font-bold text-rose-700">
          {error}
        </div>
      )}

      <div className="flex flex-wrap items-center gap-2">
        <span className="text-xs font-bold text-slate-500">Quick Top-Up:</span>
        {QUICK_AMOUNTS.map((amt) => (
          <button
            key={amt}
            type="button"
            disabled={toppingUp || loading}
            onClick={() => void handleQuickTopUp(amt)}
            className="inline-flex items-center gap-1 rounded-xl border border-indigo-200 bg-indigo-50 px-3 py-1.5 text-xs font-bold text-indigo-700 hover:bg-indigo-100 disabled:opacity-50"
          >
            <Plus className="h-3 w-3" /> ₹{amt}
          </button>
        ))}
      </div>

      <div>
        <h4 className="mb-2 text-xs font-bold uppercase tracking-wide text-slate-500">
          Transaction Ledger
        </h4>
        {loading ? (
          <div className="flex items-center gap-2 py-4 text-xs text-slate-500">
            <Loader2 className="h-4 w-4 animate-spin text-indigo-600" /> Loading transactions...
          </div>
        ) : transactions.length === 0 ? (
          <p className="rounded-xl border border-dashed border-slate-200 p-4 text-center text-xs text-slate-400">
            No wallet transactions yet.
          </p>
        ) : (
          <div className="overflow-x-auto rounded-xl border border-slate-100">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-50 text-[10px] font-bold uppercase text-slate-500">
                <tr>
                  <th className="px-3 py-2">Type</th>
                  <th className="px-3 py-2">Reference</th>
                  <th className="px-3 py-2 text-right">Amount</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {transactions.slice(0, 6).map((tx) => (
                  <tr key={tx.id}>
                    <td className="px-3 py-2 font-bold">
                      {tx.type === 'CREDIT' ? (
                        <span className="inline-flex items-center gap-1 text-emerald-700">
                          <ArrowDownLeft className="h-3.5 w-3.5" /> CREDIT
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-1 text-rose-700">
                          <ArrowUpRight className="h-3.5 w-3.5" /> DEBIT
                        </span>
                      )}
                    </td>
                    <td className="px-3 py-2 text-slate-600">{tx.reference}</td>
                    <td className="px-3 py-2 text-right font-extrabold text-slate-900">
                      {tx.type === 'CREDIT' ? '+' : '-'}₹{Number(tx.amount).toFixed(2)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};

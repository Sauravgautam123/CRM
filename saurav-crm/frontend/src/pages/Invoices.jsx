import { useEffect, useState } from 'react';
import { api, fmtINR } from '../api.js';
import { PageHead, Card, StatusPill, Loading, DataTable, Empty } from '../components/ui.jsx';

export function Invoices() {
  const [invoices, setInvoices] = useState(null);
  const [filter, setFilter] = useState('');
  const [selected, setSelected] = useState(null);
  const [syncMsg, setSyncMsg] = useState('');
  const [syncing, setSyncing] = useState(false);

  async function load() {
    const q = filter ? `?status=${filter}` : '';
    setInvoices(await api.get(`/invoices${q}`));
  }
  useEffect(() => { load(); }, [filter]);

  async function syncPostpaid() {
    setSyncing(true);
    setSyncMsg('');
    try {
      const res = await api.post('/invoices/sync-postpaid', {});
      setSyncMsg(`Checked ${res.postpaidSubscribers} postpaid subscriber(s) — ${res.invoicesCreated} new invoice(s) created.`);
      load();
    } catch (err) {
      setSyncMsg(err.message);
    } finally {
      setSyncing(false);
    }
  }

  return (
    <>
      <PageHead
        title="Invoices"
        desc="Integrated with your existing invoice system's data model - linked to both Subscribers and Resellers."
      />
      <div className="card" style={{ marginBottom: 14, background: 'rgba(155,127,255,.06)', borderColor: 'var(--violet)' }}>
        <div className="note" style={{ margin: 0, color: 'var(--text-dim)' }}>
          This page is the integration slot for your existing Invoice System. It currently reads/writes the
          same <code>invoices</code> table used by Billing AI. If your invoice backend lives elsewhere, point
          the calls in <code>src/pages/Invoices.jsx</code> at your existing API and keep this nav entry / route
          exactly as-is — nothing else in the CRM needs to change.
        </div>
      </div>

      <Card title="Postpaid → Invoice Sync" tag="automatic on create">
        <div className="note" style={{ marginTop: 0 }}>
          Every Postpaid subscriber automatically gets a current-cycle invoice the moment they're created
          (or converted from Prepaid). Use this button to backfill any postpaid subscribers that existed
          before this sync was turned on.
        </div>
        <button className="btn violet" onClick={syncPostpaid} disabled={syncing}>{syncing ? 'Syncing…' : 'Sync Postpaid Subscribers Now'}</button>
        {syncMsg && <div className="note" style={{ color: 'var(--mint)' }}>{syncMsg}</div>}
      </Card>

      <Card title="All Invoices" tag={invoices ? `${invoices.length} total` : ''}>
        <div style={{ marginBottom: 12 }}>
          {['', 'Paid', 'Unpaid'].map((s) => (
            <button key={s || 'all'} className={filter === s ? 'btn' : 'btn secondary'} style={{ padding: '6px 14px', fontSize: 12, marginRight: 8 }} onClick={() => setFilter(s)}>
              {s || 'All'}
            </button>
          ))}
        </div>
        {invoices === null ? <Loading /> : (
          <DataTable
            headers={['ID', 'Customer', 'Type', 'Cycle', 'Amount', 'Status']}
            rows={invoices.map((inv) => (
              <tr key={inv.id} className="clickable" onClick={() => setSelected(inv)}>
                <td className="strong">{inv.id}</td>
                <td className="strong">{inv.subscriberId || inv.resellerId}</td>
                <td>{inv.customerType}</td>
                <td>{inv.cycle}</td>
                <td className="strong">{fmtINR(inv.amount)}</td>
                <td><StatusPill status={inv.status} /></td>
              </tr>
            ))}
          />
        )}
      </Card>

      {selected && (
        <Card title={`Invoice ${selected.id}`} tag={selected.customerType}>
          <div className="note" style={{ margin: '0 0 10px' }}>
            {selected.customerType === 'RESELLER' ? 'Reseller' : 'Subscriber'}: <b style={{ color: 'var(--text)' }}>{selected.subscriberId || selected.resellerId}</b> · Cycle: {selected.cycle} · <StatusPill status={selected.status} />
          </div>
          {selected.lineItems && selected.lineItems.length > 0 ? (
            <DataTable headers={['Description', 'Amount']} rows={selected.lineItems.map((li) => (
              <tr key={li.id}><td>{li.label}</td><td className="strong">{fmtINR(li.amount)}</td></tr>
            ))} />
          ) : <Empty text="No line items on record." />}
          <div style={{ marginTop: 12, fontWeight: 600 }}>Total: {fmtINR(selected.amount)}</div>
          <button className="btn secondary" style={{ marginTop: 12 }} onClick={() => setSelected(null)}>Close</button>
        </Card>
      )}
    </>
  );
}

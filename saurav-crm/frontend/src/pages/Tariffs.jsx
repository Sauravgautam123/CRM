import { useEffect, useState } from 'react';
import { api, fmtINR } from '../api.js';
import { PageHead, Card, StatusPill, Loading, DataTable } from '../components/ui.jsx';

export function CreateTariff() {
  const [form, setForm] = useState({ name: '', category: 'Prepaid', price: 0, validityDays: 30, dataGb: 10, voice: 'Unlimited', sms: 100 });
  const [msg, setMsg] = useState('');

  async function submit(e) {
    e.preventDefault();
    const created = await api.post('/tariffs', form);
    setMsg(`Created ${created.id} — ${created.name} as Draft. Activate it under Tariff Plans before it becomes selectable for customers.`);
    setForm({ name: '', category: 'Prepaid', price: 0, validityDays: 30, dataGb: 10, voice: 'Unlimited', sms: 100 });
  }

  return (
    <>
      <PageHead title="Create Tariff" desc="Define a new prepaid, postpaid, or broadband plan." />
      <Card>
        <form className="form-grid" onSubmit={submit}>
          <div className="field"><label>Plan Name</label><input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></div>
          <div className="field"><label>Category</label>
            <select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>
              <option>Prepaid</option><option>Postpaid</option><option>Broadband</option>
            </select>
          </div>
          <div className="field"><label>Price (₹)</label><input type="number" required value={form.price} onChange={(e) => setForm({ ...form, price: Number(e.target.value) })} /></div>
          <div className="field"><label>Validity (days)</label><input type="number" required value={form.validityDays} onChange={(e) => setForm({ ...form, validityDays: Number(e.target.value) })} /></div>
          <div className="field"><label>Data (GB, use 9999 for unlimited)</label><input type="number" required value={form.dataGb} onChange={(e) => setForm({ ...form, dataGb: Number(e.target.value) })} /></div>
          <div className="field"><label>Voice</label><input value={form.voice} onChange={(e) => setForm({ ...form, voice: e.target.value })} /></div>
          <div className="field"><label>SMS</label><input type="number" value={form.sms} onChange={(e) => setForm({ ...form, sms: Number(e.target.value) })} /></div>
          {form.category === 'Broadband' && (
            <div className="field"><label>Speed (Mbps)</label><input type="number" value={form.speedMbps || ''} onChange={(e) => setForm({ ...form, speedMbps: Number(e.target.value) })} /></div>
          )}
          <div style={{ gridColumn: 'span 2' }} className="card">
            New plans are always saved as <b>Draft</b> and won't be selectable when creating a customer until you Activate them under Tariff Plans.
          </div>
          <div style={{ gridColumn: 'span 2' }}><button className="btn" type="submit">Create Tariff (as Draft)</button></div>
        </form>
        {msg && <div className="note">{msg}</div>}
      </Card>
    </>
  );
}

function ConfirmPopup({ open, title, message, onConfirm, onCancel }) {
  if (!open) return null;
  return (
    <div style={{ position: 'fixed', inset: 0, background: 'rgba(0,0,0,.5)', display: 'flex', alignItems: 'center', justifyContent: 'center', zIndex: 999 }}>
      <div className="card" style={{ maxWidth: 420, width: '90%' }}>
        <h3 style={{ marginTop: 0 }}>{title}</h3>
        <p className="note" style={{ marginTop: 0 }}>{message}</p>
        <div style={{ display: 'flex', gap: 8, marginTop: 14 }}>
          <button className="btn violet" onClick={onConfirm}>Yes, Continue</button>
          <button className="btn secondary" onClick={onCancel}>Cancel</button>
        </div>
      </div>
    </div>
  );
}

export function TariffPlans() {
  const [tariffs, setTariffs] = useState(null);
  const [confirmAction, setConfirmAction] = useState(null); // { tariff, action }

  async function load() {
    setTariffs(await api.get('/tariffs'));
  }
  useEffect(() => { load(); }, []);

  async function runAction() {
    const { tariff, action } = confirmAction;
    setConfirmAction(null);
    try {
      await api.post(`/tariffs/${tariff.id}/${action}`, {});
      load();
    } catch (err) {
      alert(err.message);
    }
  }

  const confirmCopy = {
    activate: { title: 'Activate this plan?', message: 'Once active, this plan becomes selectable when creating a customer.' },
    deactivate: { title: 'Deactivate this plan?', message: 'It will no longer be selectable for new customers, but existing subscribers are unaffected.' },
    archive: { title: 'Archive this plan?', message: 'This is permanent — an archived plan can never be reactivated. Create a new plan instead if needed later.' },
  };

  return (
    <>
      <PageHead title="Tariff Plans" desc="All configured plans across categories. New plans start as Draft — activate to make them selectable for customers." />
      <Card title="All Plans" tag={tariffs ? `${tariffs.length} total` : ''}>
        {tariffs === null ? <Loading /> : (
          <DataTable
            headers={['ID', 'Name', 'Category', 'Price', 'Validity', 'Data', 'Status', 'Actions']}
            rows={tariffs.map((t) => (
              <tr key={t.id}>
                <td className="strong">{t.id}</td><td>{t.name}</td><td>{t.category}</td>
                <td className="strong">{fmtINR(t.price)}</td><td>{t.validityDays}d</td>
                <td>{t.dataGb >= 9999 ? 'Unlimited' : `${t.dataGb} GB`}</td>
                <td><StatusPill status={t.status} /></td>
                <td>
                  {t.status === 'Draft' && <button className="btn" style={{ padding: '4px 9px', fontSize: 11 }} onClick={() => setConfirmAction({ tariff: t, action: 'activate' })}>Activate</button>}
                  {t.status === 'Active' && (
                    <>
                      <button className="btn secondary" style={{ padding: '4px 9px', fontSize: 11 }} onClick={() => setConfirmAction({ tariff: t, action: 'deactivate' })}>Deactivate</button>
                      <button className="btn secondary" style={{ padding: '4px 9px', fontSize: 11, marginLeft: 6 }} onClick={() => setConfirmAction({ tariff: t, action: 'archive' })}>Archive</button>
                    </>
                  )}
                  {t.status === 'Inactive' && (
                    <>
                      <button className="btn" style={{ padding: '4px 9px', fontSize: 11 }} onClick={() => setConfirmAction({ tariff: t, action: 'activate' })}>Activate</button>
                      <button className="btn secondary" style={{ padding: '4px 9px', fontSize: 11, marginLeft: 6 }} onClick={() => setConfirmAction({ tariff: t, action: 'archive' })}>Archive</button>
                    </>
                  )}
                  {t.status === 'Archived' && <span className="note" style={{ margin: 0 }}>No actions available</span>}
                </td>
              </tr>
            ))}
          />
        )}
      </Card>

      <ConfirmPopup
        open={!!confirmAction}
        title={confirmAction ? confirmCopy[confirmAction.action].title : ''}
        message={confirmAction ? confirmCopy[confirmAction.action].message : ''}
        onConfirm={runAction}
        onCancel={() => setConfirmAction(null)}
      />
    </>
  );
}

export function BroadbandPlan() {
  const [tariffs, setTariffs] = useState(null);
  useEffect(() => { api.get('/tariffs?category=Broadband').then(setTariffs); }, []);
  return (
    <>
      <PageHead title="BroadBand Plan" desc="Fiber and broadband-specific plans." />
      <div className="grid cols-3">
        {tariffs === null ? <Loading /> : tariffs.map((t) => (
          <Card key={t.id} title={t.name}>
            <StatusPill status={t.status} />
            <div style={{ fontFamily: 'var(--mono)', fontSize: 24, color: 'var(--blue)', marginTop: 10 }}>
              {fmtINR(t.price)}<span style={{ fontSize: 12, color: 'var(--text-faint)' }}>/mo</span>
            </div>
            <div className="note">Speed: {t.speedMbps || '-'} Mbps · Validity: {t.validityDays} days · Unlimited data</div>
          </Card>
        ))}
      </div>
    </>
  );
}

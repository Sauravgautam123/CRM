import { useEffect, useState } from 'react';
import { api, fmtINR } from '../api.js';
import { PageHead, Card, StatusPill, BarRow, Loading, Empty, DataTable } from '../components/ui.jsx';

function SubscriberRow({ s, onSelect }) {
  return (
    <tr className="clickable" onClick={() => onSelect(s.id)}>
      <td className="strong">{s.id}</td><td>{s.name}</td><td>{s.msisdn}</td>
      <td>{s.plan}</td><td>{s.type}</td>
      <td>{s.type === 'Prepaid' ? fmtINR(s.balance) : '-'}</td>
      <td><StatusPill status={s.status} /></td>
    </tr>
  );
}

function emptySubscriber() {
  return { name: '', msisdn: '', plan: '', type: 'Postpaid', address: '', email: '', alternateNumber: '', organizationId: '', creditLimit: 0, billingCycleDay: 1, balance: 0 };
}

export function SubscriberManagement() {
  const [subs, setSubs] = useState(null);
  const [form, setForm] = useState(emptySubscriber());
  const [plans, setPlans] = useState([]);
  const [warnings, setWarnings] = useState([]);
  const [selectedId, setSelectedId] = useState(null);

  async function load() {
    setSubs(await api.get('/subscribers'));
  }
  useEffect(() => { load(); }, []);

  // Dynamic plan dropdown: fetch only Active plans for the selected connection type.
  // No hardcoded values - refreshes automatically whenever the type changes or new
  // plans are created under Tariff / Plan Management.
  useEffect(() => {
    let cancelled = false;
    api.get(`/tariffs?category=${form.type}`).then((tariffs) => {
      if (cancelled) return;
      const active = tariffs.filter((t) => t.status === 'Active');
      setPlans(active);
      // Keep the currently selected plan if still valid, else default to the first option.
      if (!active.some((t) => t.name === form.plan)) {
        setForm((f) => ({ ...f, plan: active[0]?.name || '' }));
      }
    });
    return () => { cancelled = true; };
  }, [form.type]);

  async function submit(e) {
    e.preventDefault();
    const res = await api.post('/subscribers', form);
    setWarnings(res.postpaidRuleWarnings || []);
    setForm(emptySubscriber());
    load();
  }

  if (selectedId) return <Customer360 id={selectedId} onBack={() => { setSelectedId(null); load(); }} />;

  return (
    <>
      <PageHead title="Subscriber Management" desc="Full subscriber base with add / edit, CBM balance, and postpaid rule validation." />
      <Card title="Add Subscriber">
        <form className="form-grid" onSubmit={submit}>
          <div className="field"><label>Name</label><input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></div>
          <div className="field"><label>MSISDN</label><input required value={form.msisdn} onChange={(e) => setForm({ ...form, msisdn: e.target.value })} /></div>
          <div className="field"><label>Type</label>
            <select value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })}>
              <option>Postpaid</option><option>Prepaid</option><option>Broadband</option>
            </select>
          </div>
          <div className="field"><label>Plan {form.type === 'Postpaid' && <span className="tag" style={{ marginLeft: 6 }}>auto-loaded postpaid plans</span>}</label>
            <select required value={form.plan} onChange={(e) => setForm({ ...form, plan: e.target.value })}>
              {plans.length === 0 && <option value="">No active {form.type.toLowerCase()} plans - create one first</option>}
              {plans.map((p) => <option key={p.id} value={p.name}>{p.name} — ₹{p.price}</option>)}
            </select>
          </div>
          <div className="field"><label>Address</label><input value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} /></div>

          {form.type === 'Prepaid' && (
            <div className="field"><label>Opening Balance (₹) — CBM</label>
              <input type="number" value={form.balance} onChange={(e) => setForm({ ...form, balance: Number(e.target.value) })} />
            </div>
          )}

          {form.type !== 'Prepaid' && (
            <>
              <div className="field"><label>Email (postpaid rule)</label><input value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
              <div className="field"><label>Alternate Number (postpaid rule)</label><input value={form.alternateNumber} onChange={(e) => setForm({ ...form, alternateNumber: e.target.value })} /></div>
              <div className="field"><label>Organization ID (corporate, optional)</label><input value={form.organizationId} onChange={(e) => setForm({ ...form, organizationId: e.target.value })} /></div>
              <div className="field"><label>Credit Limit (₹, postpaid rule)</label><input type="number" value={form.creditLimit} onChange={(e) => setForm({ ...form, creditLimit: Number(e.target.value) })} /></div>
              <div className="field"><label>Billing Cycle Day (1-28)</label><input type="number" min="1" max="28" value={form.billingCycleDay} onChange={(e) => setForm({ ...form, billingCycleDay: Number(e.target.value) })} /></div>
            </>
          )}

          <div style={{ gridColumn: 'span 2' }}><button className="btn" type="submit">Add Subscriber</button></div>
        </form>
        {warnings.length > 0 && (
          <div className="note" style={{ color: 'var(--amber)' }}>
            Postpaid rule warnings: {warnings.join(' ')}
          </div>
        )}
      </Card>

      <Card title="All Subscribers" tag={subs ? `${subs.length} total` : ''}>
        {subs === null ? <Loading /> : (
          <DataTable
            headers={['ID', 'Name', 'MSISDN', 'Plan', 'Type', 'Balance (CBM)', 'Status']}
            rows={subs.map((s) => <SubscriberRow key={s.id} s={s} onSelect={setSelectedId} />)}
          />
        )}
      </Card>
    </>
  );
}

export function SearchSubscriber() {
  const [query, setQuery] = useState('');
  const [results, setResults] = useState(null);
  const [selectedId, setSelectedId] = useState(null);

  async function runSearch() {
    if (!query.trim()) { setResults(null); return; }
    setResults(await api.get(`/subscribers?search=${encodeURIComponent(query)}`));
  }

  if (selectedId) return <Customer360 id={selectedId} onBack={() => setSelectedId(null)} />;

  return (
    <>
      <PageHead title="Search Subscriber" desc="Find a subscriber by name, MSISDN, or subscriber ID." />
      <Card>
        <div className="prompt-box">
          <input placeholder="Type name, MSISDN or ID…" value={query}
            onChange={(e) => setQuery(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && runSearch()} />
          <button className="btn" onClick={runSearch}>Search</button>
        </div>
        {results === null ? <Empty text="Start typing to search the subscriber base." /> : (
          <DataTable
            headers={['ID', 'Name', 'MSISDN', 'Plan', 'Type', 'Balance (CBM)', 'Status']}
            rows={results.map((s) => <SubscriberRow key={s.id} s={s} onSelect={setSelectedId} />)}
          />
        )}
      </Card>
    </>
  );
}

export function Customer360({ id, onBack }) {
  const [sub, setSub] = useState(null);
  const [ai, setAi] = useState(null);
  const [rechargeAmt, setRechargeAmt] = useState(100);
  const [history, setHistory] = useState([]);

  async function load() {
    const [s, a, h] = await Promise.all([
      api.get(`/subscribers/${id}`),
      api.get(`/subscribers/${id}/ai-360`),
      api.get(`/subscribers/${id}/balance-history`),
    ]);
    setSub(s); setAi(a); setHistory(h);
  }
  useEffect(() => { load(); }, [id]);

  async function recharge(type) {
    await api.post(`/subscribers/${id}/recharge`, { amount: rechargeAmt, type });
    load();
  }

  if (!sub || !ai) return <Loading />;

  return (
    <>
      <PageHead title="Customer 360" desc="AI-augmented subscriber profile with CBM balance controls." />
      <div style={{ marginBottom: 14 }}><button className="btn secondary" onClick={onBack}>← Back</button></div>
      <div className="grid cols-2">
        <Card>
          <div className="customer-snap">
            <div className="avatar">{sub.name.split(' ').map((w) => w[0]).join('').slice(0, 2)}</div>
            <div>
              <div style={{ fontWeight: 600, fontSize: 15 }}>{sub.name} <StatusPill status={sub.status} /></div>
              <div style={{ fontSize: 11.5, color: 'var(--text-faint)', marginTop: 2 }}>{sub.type} · {sub.plan} · {sub.tenureMonths} mo tenure</div>
              <div style={{ fontSize: 11.5, color: 'var(--text-faint)', marginTop: 2 }}>{sub.msisdn} · {sub.email || '-'} · {sub.address || '-'}</div>
              {sub.organizationId && <div style={{ fontSize: 11.5, color: 'var(--text-faint)', marginTop: 2 }}>Org: {sub.organizationId}</div>}
            </div>
          </div>
          <div style={{ marginTop: 16 }}>
            <BarRow label="Churn risk" valLabel={`${ai.churnRisk}%`} pct={ai.churnRisk} color={ai.churnRisk > 60 ? 'var(--coral)' : ai.churnRisk > 30 ? 'var(--amber)' : 'var(--mint)'} />
            <BarRow label="Payment risk" valLabel={`${ai.paymentRisk}%`} pct={ai.paymentRisk} color={ai.paymentRisk > 60 ? 'var(--coral)' : ai.paymentRisk > 30 ? 'var(--amber)' : 'var(--mint)'} />
            <BarRow label="Sentiment (30d)" valLabel={ai.sentiment} pct={ai.sentiment === 'Positive' ? 70 : ai.sentiment === 'Neutral' ? 45 : 20} color="var(--blue)" />
          </div>
          <div className="note">{ai.note}</div>
        </Card>

        <Card title="AI Recommendation" tag="next best offer">
          <div style={{ fontSize: 14, fontWeight: 600, marginBottom: 8 }}>{ai.nextBestOffer}</div>
          <div className="note" style={{ marginTop: 0 }}>Generated from usage pattern, tenure, and payment history.</div>
        </Card>
      </div>

      {sub.type === 'Prepaid' && (
        <Card title="Customer Balance Management (CBM)" tag="prepaid">
          <div style={{ fontSize: 24, fontFamily: 'var(--mono)', color: 'var(--mint)', marginBottom: 10 }}>{fmtINR(sub.balance)}</div>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 12 }}>
            <input type="number" value={rechargeAmt} onChange={(e) => setRechargeAmt(Number(e.target.value))} style={{ width: 120, background: 'var(--surface-2)', border: '1px solid var(--border)', borderRadius: 8, padding: '9px 11px', color: 'var(--text)' }} />
            <button className="btn" onClick={() => recharge('RECHARGE')}>Recharge</button>
            <button className="btn secondary" onClick={() => recharge('DEBIT')}>Debit / Usage Charge</button>
          </div>
          <DataTable headers={['Type', 'Amount', 'Balance After', 'When']} rows={history.map((h) => (
            <tr key={h.id}><td>{h.type}</td><td className="strong">{fmtINR(h.amount)}</td><td className="strong">{fmtINR(h.balanceAfter)}</td><td>{h.timestamp?.slice(0, 19).replace('T', ' ')}</td></tr>
          ))} />
        </Card>
      )}

      {sub.type !== 'Prepaid' && (
        <Card title="Postpaid Account Rules" tag="CBM · credit control">
          <div className="grid cols-3">
            <div><div className="note" style={{ margin: 0 }}>Credit Limit</div><div style={{ fontFamily: 'var(--mono)', fontSize: 18 }}>{fmtINR(sub.creditLimit)}</div></div>
            <div><div className="note" style={{ margin: 0 }}>Billing Cycle Day</div><div style={{ fontFamily: 'var(--mono)', fontSize: 18 }}>{sub.billingCycleDay}</div></div>
            <div><div className="note" style={{ margin: 0 }}>Alternate Number</div><div style={{ fontFamily: 'var(--mono)', fontSize: 18 }}>{sub.alternateNumber || '-'}</div></div>
          </div>
        </Card>
      )}
    </>
  );
}

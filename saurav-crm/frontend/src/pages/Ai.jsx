import { useEffect, useRef, useState } from 'react';
import { api, fmtINR } from '../api.js';
import { PageHead, Card, Pill, StatusPill, BarRow, Loading, DataTable } from '../components/ui.jsx';

function useChart(ref, config) {
  useEffect(() => {
    if (!ref.current || !config) return;
    const chart = new Chart(ref.current, config);
    return () => chart.destroy();
  }, [ref, config]);
}

const COLORS = { blue: '#4C8EFF', mint: '#35D399', coral: '#FF6B6A', amber: '#FFB74A', violet: '#9B7FFF', grid: '#171F28' };

export function AIOverview() {
  const [insights, setInsights] = useState(null);
  const [failurePred, setFailurePred] = useState(null);
  const [churn, setChurn] = useState(null);

  useEffect(() => {
    api.get('/ai/insights').then(setInsights);
    api.get('/billing/failure-prediction').then(setFailurePred);
    api.get('/ai/churn-summary').then(setChurn);
  }, []);

  if (!insights || !failurePred || !churn) return <Loading />;
  const highChurn = churn.filter((c) => c.churnRisk > 60).length;

  return (
    <>
      <PageHead title="AI Overview" desc="Real-time AI signal across billing, collections, fraud and retention." />
      <div className="grid cols-4">
        <div className="card kpi"><h3>Billing Health Score</h3><div className="num mint">87<span style={{ fontSize: 13, color: 'var(--text-faint)' }}>/100</span></div><div className="delta">+3 pts vs last cycle</div></div>
        <div className="card kpi"><h3>Billing Risk Accounts</h3><div className="num amber">{failurePred.length}</div><div className="delta">flagged before run</div></div>
        <div className="card kpi"><h3>High Churn-Risk</h3><div className="num coral">{highChurn}</div><div className="delta">of {churn.length} subscribers</div></div>
        <div className="card kpi"><h3>Fraud Alerts</h3><div className="num blue">3</div><div className="delta">1 high severity</div></div>
      </div>
      <Card title="AI Dashboard Insights" tag="auto-generated" span={2}>
        {insights.map((i, idx) => (
          <div className="insight-item" key={idx}><div className="ico">{i.icon}</div><div className="txt"><b>{i.title}</b><div>{i.sub}</div></div></div>
        ))}
      </Card>
    </>
  );
}

export function BillingAI() {
  const [data, setData] = useState(null);
  const [invoices, setInvoices] = useState(null);
  const [invoiceId, setInvoiceId] = useState('');
  const [summary, setSummary] = useState('Select an invoice to see its AI explanation.');
  const anomalyRef = useRef(null);
  const forecastRef = useRef(null);

  useEffect(() => {
    Promise.all([
      api.get('/billing/failure-prediction'),
      api.get('/billing/anomalies'),
      api.get('/billing/billing-groups'),
      api.get('/billing/revenue-leakage'),
      api.get('/billing/revenue-forecast'),
    ]).then(([failurePred, anomalies, groups, leakage, forecast]) => setData({ failurePred, anomalies, groups, leakage, forecast }));
    api.get('/billing/invoices').then((inv) => { setInvoices(inv); if (inv[0]) setInvoiceId(inv[0].id); });
  }, []);

  useEffect(() => {
    if (invoiceId) api.get(`/billing/invoices/${invoiceId}/ai-summary`).then((r) => setSummary(r.summary));
  }, [invoiceId]);

  useChart(anomalyRef, data && {
    type: 'bar',
    data: { labels: data.anomalies.labels, datasets: [
      { label: 'Failed runs', data: data.anomalies.failedRuns, backgroundColor: COLORS.coral },
      { label: 'Expected', data: data.anomalies.expected, backgroundColor: COLORS.grid },
    ]},
    options: { plugins: { legend: { labels: { boxWidth: 8, font: { size: 10 } } } }, scales: { x: { grid: { display: false } }, y: { grid: { color: COLORS.grid } } } },
  });
  useChart(forecastRef, data && {
    type: 'line',
    data: { labels: data.forecast.labels, datasets: [{ label: 'Forecast revenue (₹L)', data: data.forecast.forecastLakh, borderColor: COLORS.blue, backgroundColor: 'rgba(76,142,255,.12)', fill: true, tension: .35 }] },
    options: { plugins: { legend: { display: false } }, scales: { x: { grid: { display: false } }, y: { grid: { color: COLORS.grid } } } },
  });

  if (!data || !invoices) return <Loading />;

  return (
    <>
      <PageHead title="Billing AI" desc="Failure prediction, root cause, smart grouping, invoice explanation, and revenue leakage." />
      <div className="grid cols-2">
        <Card title="Billing Failure Prediction" tag="pre-run">
          <DataTable headers={['Subscriber', 'Name', 'Risk', 'Reason']} rows={data.failurePred.map((p, i) => (
            <tr key={i}><td className="strong">{p.subscriberId}</td><td>{p.name}</td><td><Pill text={p.risk} type={p.risk === 'High' ? 'high' : 'med'} /></td><td>{p.reason}</td></tr>
          ))} />
        </Card>
        <Card title="Root Cause & Auto-Retry" tag="AI diagnostics">
          <div className="insight-item"><div className="ico">⚠️</div><div className="txt"><b>Root cause</b><div>{data.anomalies.rootCause}</div></div></div>
          <div className="insight-item"><div className="ico">🔁</div><div className="txt"><b>Auto-retry suggestion</b><div>{data.anomalies.autoRetrySuggestion}</div></div></div>
        </Card>
      </div>
      <div className="grid cols-3" style={{ marginTop: 14 }}>
        <Card title="Smart Billing Grouping">
          {data.groups.map((g) => <BarRow key={g.group} label={g.group} valLabel={g.accounts.toLocaleString()} pct={Math.min(100, g.accounts / 200)} color="var(--blue)" />)}
        </Card>
        <Card title="Invoice AI Summary" tag="pick an invoice">
          <select value={invoiceId} onChange={(e) => setInvoiceId(e.target.value)} style={{ width: '100%', background: 'var(--surface-2)', border: '1px solid var(--border)', borderRadius: 8, padding: '9px 11px', color: 'var(--text)' }}>
            {invoices.map((i) => <option key={i.id} value={i.id}>{i.id} — {fmtINR(i.amount)}</option>)}
          </select>
          <div className="note">{summary}</div>
        </Card>
        <Card title="Revenue Leakage Detection">
          <DataTable headers={['Type', 'Accounts', 'Impact']} rows={data.leakage.map((l, i) => (
            <tr key={i}><td>{l.type}</td><td className="strong">{l.accounts}</td><td className="strong">{fmtINR(l.impact)}</td></tr>
          ))} />
        </Card>
      </div>
      <div className="grid cols-2" style={{ marginTop: 14 }}>
        <Card title="Billing Run Anomalies" tag="7-day"><canvas ref={anomalyRef}></canvas></Card>
        <Card title="AI Revenue Forecast" tag="next 3 cycles"><canvas ref={forecastRef}></canvas></Card>
      </div>
    </>
  );
}

export function CollectionsAI() {
  const [risk, setRisk] = useState(null);
  const [dunning, setDunning] = useState(null);
  const [collection, setCollection] = useState(null);
  const collRef = useRef(null);

  useEffect(() => {
    api.get('/ai/risk-scoring').then(setRisk);
    api.get('/ai/dunning-plan').then(setDunning);
    api.get('/ai/collection-prediction').then(setCollection);
  }, []);

  useChart(collRef, collection && {
    type: 'line',
    data: { labels: collection.labels, datasets: [{ label: 'Predicted collection %', data: collection.predictedCollectionPct, borderColor: COLORS.mint, backgroundColor: 'rgba(53,211,153,.12)', fill: true, tension: .35 }] },
    options: { plugins: { legend: { display: false } }, scales: { x: { grid: { display: false } }, y: { grid: { color: COLORS.grid }, min: 0, max: 100 } } },
  });

  if (!risk || !dunning || !collection) return <Loading />;

  return (
    <>
      <PageHead title="Collections & Risk" desc="Risk scoring, AI dunning, collection prediction, and credit limit recommendation." />
      <div className="grid cols-2">
        <Card title="Risk Scoring" tag="payment risk">
          <DataTable headers={['Subscriber', 'Score', 'Band', 'Credit Limit']} rows={risk.map((r, i) => (
            <tr key={i}><td className="strong">{r.subscriberId}</td><td className="strong">{r.score}</td><td><Pill text={r.band} type={r.band === 'High' ? 'high' : r.band === 'Medium' ? 'med' : 'low'} /></td><td className="strong">{fmtINR(r.creditLimit)}</td></tr>
          ))} />
        </Card>
        <Card title="AI Dunning — Personalized Reminders">
          {dunning.length === 0 ? <div className="empty">No overdue accounts right now.</div> : dunning.map((d, i) => (
            <div className="insight-item" key={i}><div className="ico">💬</div><div className="txt"><b>{d.subscriberId} — {d.action}</b><div>{d.reason}</div></div></div>
          ))}
        </Card>
      </div>
      <div className="grid cols-2" style={{ marginTop: 14 }}>
        <Card title="Collection Prediction" tag="next 30 days"><canvas ref={collRef}></canvas></Card>
        <Card title="Payment Failure Prediction">
          <BarRow label="Card expiring" valLabel="412" pct={44} color="var(--coral)" />
          <BarRow label="Insufficient balance" valLabel="288" pct={31} color="var(--amber)" />
          <BarRow label="Bank auto-debit issue" valLabel="176" pct={20} color="var(--amber)" />
          <BarRow label="Other" valLabel="64" pct={9} color="var(--text-faint)" />
        </Card>
      </div>
    </>
  );
}

export function FraudAI() {
  const [alerts, setAlerts] = useState(null);
  const [usage, setUsage] = useState(null);
  const [churn, setChurn] = useState(null);
  const usageRef = useRef(null);

  useEffect(() => {
    api.get('/ai/fraud-alerts').then(setAlerts);
    api.get('/ai/usage-anomaly').then(setUsage);
    api.get('/ai/churn-summary').then(setChurn);
  }, []);

  useChart(usageRef, usage && {
    type: 'line',
    data: { labels: usage.labels, datasets: [
      { label: 'Data (normalized)', data: usage.dataUsage, borderColor: COLORS.blue, tension: .35 },
      { label: 'Voice (normalized)', data: usage.voiceUsage, borderColor: COLORS.violet, tension: .35 },
    ]},
    options: { plugins: { legend: { labels: { boxWidth: 8, font: { size: 10 } } } }, scales: { x: { grid: { display: false } }, y: { grid: { color: COLORS.grid } } } },
  });

  if (!alerts || !usage || !churn) return <Loading />;

  return (
    <>
      <PageHead title="Fraud & Retention" desc="Fraud analytics, usage anomalies, churn prediction and next-best-offer." />
      <div className="grid cols-2">
        <Card title="Fraud Analytics" tag="live alerts">
          {alerts.map((a, i) => <div className="insight-item" key={i}><div className="ico">{a.severity === 'high' ? '🛑' : '⚠️'}</div><div className="txt"><b>{a.title}</b><div>{a.detail}</div></div></div>)}
        </Card>
        <Card title="Usage Anomaly Detection" tag="data · voice"><canvas ref={usageRef}></canvas></Card>
      </div>
      <Card title="Churn Prediction & Retention Offers" tag="AI recommended" span={1}>
        <DataTable headers={['Subscriber', 'Name', 'Churn Risk', 'Recommended Offer']} rows={churn.slice(0, 8).map((c, i) => (
          <tr key={i}><td className="strong">{c.subscriberId}</td><td>{c.name}</td><td><Pill text={`${c.churnRisk}%`} type={c.churnRisk > 60 ? 'high' : c.churnRisk > 30 ? 'med' : 'low'} /></td><td>{c.offer}</td></tr>
        ))} />
      </Card>
    </>
  );
}

export function SupportAI() {
  const [messages, setMessages] = useState([{ from: 'bot', text: 'Hi! I can help with billing, recharge, plans or complaints. What do you need?' }]);
  const [input, setInput] = useState('');
  const [lookupQuery, setLookupQuery] = useState('');
  const [lookup, setLookup] = useState(null);
  const logRef = useRef(null);

  useEffect(() => { if (logRef.current) logRef.current.scrollTop = logRef.current.scrollHeight; }, [messages]);

  async function send() {
    if (!input.trim()) return;
    const msg = input;
    setMessages((m) => [...m, { from: 'user', text: msg }]);
    setInput('');
    const res = await api.post('/ai/chatbot', { message: msg });
    setMessages((m) => [...m, { from: 'bot', text: res.reply }]);
  }

  async function runLookup() {
    if (!lookupQuery.trim()) return;
    const res = await api.get(`/ai/customer-lookup?query=${encodeURIComponent(lookupQuery)}`);
    setLookup(res);
  }

  return (
    <>
      <PageHead title="Support & Chatbot" desc="AI virtual assistant, sentiment analysis, ticket routing — with full customer lookup for agents." />
      <div className="grid cols-2">
        <Card title="AI Virtual Assistant" tag="24/7">
          <div className="chat-widget">
            <div className="chat-log" ref={logRef}>
              {messages.map((m, i) => <div className={`msg ${m.from === 'bot' ? 'bot' : 'user'}`} key={i}>{m.text}</div>)}
            </div>
            <div className="chat-input">
              <input placeholder="Ask about billing, plans, complaints…" value={input} onChange={(e) => setInput(e.target.value)} onKeyDown={(e) => e.key === 'Enter' && send()} />
              <button className="btn" onClick={send}>Send</button>
            </div>
          </div>
        </Card>

        <Card title="Sentiment Analysis" tag="tickets & chats">
          <BarRow label="Positive" valLabel="52%" pct={52} color="var(--mint)" />
          <BarRow label="Neutral" valLabel="33%" pct={33} color="var(--blue)" />
          <BarRow label="Negative" valLabel="15%" pct={15} color="var(--coral)" />
          <div className="note">Negative sentiment concentrated in billing-dispute tickets — routed to priority queue.</div>
          <h3 style={{ marginTop: 18 }}>AI Ticket Routing <span className="tag">auto-assign</span></h3>
          <DataTable headers={['Ticket', 'Topic', 'Routed to']} rows={[
            ['#T-8821', 'Billing dispute', 'Revenue Assurance'],
            ['#T-8830', 'SIM swap request', 'Fraud & Security'],
            ['#T-8841', 'Plan upgrade', 'Retention Desk'],
          ].map((r) => <tr key={r[0]}><td className="strong">{r[0]}</td><td>{r[1]}</td><td>{r[2]}</td></tr>)} />
        </Card>
      </div>

      <Card title="Customer Lookup" tag="check customer details" span={1}>
        <div className="prompt-box">
          <input placeholder="Search name, MSISDN, or subscriber ID while on a call…" value={lookupQuery} onChange={(e) => setLookupQuery(e.target.value)} onKeyDown={(e) => e.key === 'Enter' && runLookup()} />
          <button className="btn" onClick={runLookup}>Look Up</button>
        </div>
        {lookup && !lookup.found && <div className="empty">No matching customer found.</div>}
        {lookup && lookup.found && (
          <div className="grid cols-3" style={{ marginTop: 10 }}>
            <div>
              <div style={{ fontWeight: 600, fontSize: 14 }}>{lookup.subscriber.name} <StatusPill status={lookup.subscriber.status} /></div>
              <div className="note" style={{ marginTop: 6 }}>
                {lookup.subscriber.id} · {lookup.subscriber.msisdn}<br />
                {lookup.subscriber.type} · {lookup.subscriber.plan}<br />
                {lookup.subscriber.email && <>Email: {lookup.subscriber.email}<br /></>}
                {lookup.subscriber.alternateNumber && <>Alt #: {lookup.subscriber.alternateNumber}<br /></>}
                {lookup.subscriber.organizationId && <>Org: {lookup.subscriber.organizationId}<br /></>}
                {lookup.subscriber.type === 'Prepaid' ? <>Balance: {fmtINR(lookup.subscriber.balance)}</> : <>Credit Limit: {fmtINR(lookup.subscriber.creditLimit)}</>}
              </div>
            </div>
            <div>
              <div className="note" style={{ margin: 0, fontWeight: 600, color: 'var(--text)' }}>AI 360</div>
              <BarRow label="Churn risk" valLabel={`${lookup.ai360.churnRisk}%`} pct={lookup.ai360.churnRisk} color="var(--amber)" />
              <BarRow label="Payment risk" valLabel={`${lookup.ai360.paymentRisk}%`} pct={lookup.ai360.paymentRisk} color="var(--coral)" />
              <div className="note">{lookup.ai360.note}</div>
              {lookup.postpaidRuleWarnings.length > 0 && <div className="note" style={{ color: 'var(--amber)' }}>Rule warnings: {lookup.postpaidRuleWarnings.join(' ')}</div>}
            </div>
            <div>
              <div className="note" style={{ margin: 0, fontWeight: 600, color: 'var(--text)' }}>Recent Invoices</div>
              {lookup.recentInvoices.length === 0 ? <div className="empty">None on record.</div> : lookup.recentInvoices.map((inv) => (
                <div key={inv.id} className="note">{inv.id} · {inv.cycle} · {fmtINR(inv.amount)} · <StatusPill status={inv.status} /></div>
              ))}
            </div>
          </div>
        )}
      </Card>
    </>
  );
}

export function ReportsAI() {
  const [prompt, setPrompt] = useState('Show unpaid invoices this month');
  const [output, setOutput] = useState('');
  const [notifPlan, setNotifPlan] = useState(null);

  useEffect(() => { api.get('/ai/notifications-plan').then(setNotifPlan); }, []);

  async function runReport(text) {
    setOutput('Generating…');
    const res = await api.post('/ai/report', { prompt: text });
    let out = `Report: ${res.title}\n\n`;
    if (res.total !== undefined) out += `Total: ${res.total}${res.totalAmount ? ' · ' + fmtINR(res.totalAmount) : ''}\n\n`;
    if (res.rows && res.rows.length) out += res.rows.map((r) => Object.entries(r).map(([k, v]) => `${k}: ${v}`).join(' · ')).join('\n');
    else if (res.note) out += res.note;
    setOutput(out);
  }

  return (
    <>
      <PageHead title="Reports & Notify" desc="Ask for a report in plain language; AI drafts it from live billing and CRM data." />
      <Card title="AI Report Generator" tag="prompt-to-report">
        <div className="prompt-box">
          <input value={prompt} onChange={(e) => setPrompt(e.target.value)} />
          <button className="btn violet" onClick={() => runReport(prompt)}>Generate</button>
        </div>
        <div>
          {['Show unpaid invoices this month', 'Top churn-risk accounts', 'Revenue leakage by category'].map((q) => (
            <span className="chip" key={q} onClick={() => { setPrompt(q); runReport(q); }}>{q}</span>
          ))}
        </div>
        {output && <div className="report-out" style={{ display: 'block' }}>{output}</div>}
      </Card>

      <Card title="Smart Notification Engine" tag="best time · best channel">
        {notifPlan ? (
          <DataTable headers={['Segment', 'Channel', 'Send Window']} rows={notifPlan.map((p, i) => (
            <tr key={i}><td>{p.segment}</td><td className="strong">{p.channel}</td><td className="strong">{p.window}</td></tr>
          ))} />
        ) : <Loading />}
      </Card>
    </>
  );
}

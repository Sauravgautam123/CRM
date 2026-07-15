import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { PageHead, Card, StatusPill, Loading, DataTable, Empty } from '../components/ui.jsx';

const SCHEDULE_LABELS = {
  IMMEDIATE: 'Run Immediately',
  DATE: 'Schedule by Date',
  TIME: 'Schedule by Time',
  MULTIPLE_DAYS: 'Multiple Days',
  WEEKLY: 'Weekly',
  MONTHLY: 'Monthly',
  BEFORE_TIME: 'Before Specific Time',
  AFTER_TIME: 'After Specific Time',
  EXACT_TIME: 'Exact Scheduled Time',
};
const WEEKDAYS = ['MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT', 'SUN'];

function emptyForm() {
  return {
    name: '', description: '', targetSegment: '', offerDescription: '', smsTemplate: '', senderId: 'NEOTEL',
    channel: 'SMS', scheduleType: 'IMMEDIATE', scheduleDate: '', scheduleTime: '', repeatEnabled: false,
    repeatDays: '', repeatDayOfMonth: '', startDate: '', endDate: '',
  };
}

export function Campaigns() {
  const [campaigns, setCampaigns] = useState(null);
  const [form, setForm] = useState(emptyForm());
  const [openId, setOpenId] = useState(null);

  async function load() {
    setCampaigns(await api.get('/campaigns'));
  }
  useEffect(() => { load(); }, []);

  function toggleDay(day) {
    const days = form.repeatDays ? form.repeatDays.split(',') : [];
    const next = days.includes(day) ? days.filter((d) => d !== day) : [...days, day];
    setForm({ ...form, repeatDays: next.join(',') });
  }

  async function submit(e) {
    e.preventDefault();
    await api.post('/campaigns', form);
    setForm(emptyForm());
    load();
  }

  async function setStatus(id, status) {
    await api.put(`/campaigns/${id}`, { status });
    load();
  }

  const needsSchedule = form.scheduleType !== 'IMMEDIATE';
  const needsDays = form.scheduleType === 'MULTIPLE_DAYS' || form.scheduleType === 'WEEKLY';

  return (
    <>
      <PageHead title="Campaign Management" desc="Create and track targeted marketing campaigns with flexible scheduling, MSISDN targeting, and delivery reporting." />

      <Card title="New Campaign">
        <form className="form-grid" onSubmit={submit}>
          <div className="field"><label>Campaign Name</label><input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></div>
          <div className="field"><label>Target Segment</label><input required placeholder="e.g. High churn risk" value={form.targetSegment} onChange={(e) => setForm({ ...form, targetSegment: e.target.value })} /></div>
          <div className="field" style={{ gridColumn: 'span 2' }}><label>Description</label><input value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></div>
          <div className="field" style={{ gridColumn: 'span 2' }}><label>SMS Template</label><input required placeholder="Dear customer, ..." value={form.smsTemplate} onChange={(e) => setForm({ ...form, smsTemplate: e.target.value })} /></div>
          <div className="field"><label>Sender ID</label><input value={form.senderId} onChange={(e) => setForm({ ...form, senderId: e.target.value })} /></div>
          <div className="field"><label>Channel</label>
            <select value={form.channel} onChange={(e) => setForm({ ...form, channel: e.target.value })}>
              <option>SMS</option><option>WhatsApp</option><option>Email</option><option>Push</option>
            </select>
          </div>

          <div className="field"><label>Scheduling</label>
            <select value={form.scheduleType} onChange={(e) => setForm({ ...form, scheduleType: e.target.value })}>
              {Object.entries(SCHEDULE_LABELS).map(([val, label]) => <option key={val} value={val}>{label}</option>)}
            </select>
          </div>
          {(form.scheduleType === 'DATE' || form.scheduleType === 'EXACT_TIME' || needsDays === false && needsSchedule) && (
            <div className="field"><label>Date</label><input type="date" value={form.scheduleDate} onChange={(e) => setForm({ ...form, scheduleDate: e.target.value })} /></div>
          )}
          {(form.scheduleType === 'TIME' || form.scheduleType === 'BEFORE_TIME' || form.scheduleType === 'AFTER_TIME' || form.scheduleType === 'EXACT_TIME') && (
            <div className="field"><label>Time</label><input type="time" value={form.scheduleTime} onChange={(e) => setForm({ ...form, scheduleTime: e.target.value })} /></div>
          )}
          {needsDays && (
            <div className="field" style={{ gridColumn: 'span 2' }}>
              <label>Days</label>
              <div>
                {WEEKDAYS.map((d) => (
                  <span key={d} className="chip" style={{ background: form.repeatDays?.includes(d) ? 'var(--blue)' : undefined, color: form.repeatDays?.includes(d) ? '#fff' : undefined }} onClick={() => toggleDay(d)}>{d}</span>
                ))}
              </div>
            </div>
          )}
          {form.scheduleType === 'MONTHLY' && (
            <div className="field"><label>Day of Month</label><input type="number" min="1" max="28" value={form.repeatDayOfMonth || ''} onChange={(e) => setForm({ ...form, repeatDayOfMonth: e.target.value })} /></div>
          )}
          <div className="field">
            <label><input type="checkbox" checked={form.repeatEnabled} onChange={(e) => setForm({ ...form, repeatEnabled: e.target.checked })} style={{ width: 'auto', marginRight: 8 }} />Repeat Campaign</label>
          </div>

          <div className="field"><label>Start Date</label><input type="date" value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} /></div>
          <div className="field"><label>End Date</label><input type="date" value={form.endDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} /></div>

          <div style={{ gridColumn: 'span 2' }}><button className="btn violet" type="submit">Create Campaign</button></div>
        </form>
      </Card>

      <Card title="All Campaigns" tag={campaigns ? `${campaigns.length} total` : ''}>
        {campaigns === null ? <Loading /> : (
          <DataTable
            headers={['Name', 'Segment', 'Schedule', 'Reach', 'Delivered/Failed', 'Status', 'Action']}
            rows={campaigns.map((c) => (
              <tr key={c.id}>
                <td className="strong">{c.name}</td><td>{c.targetSegment}</td>
                <td>{SCHEDULE_LABELS[c.scheduleType] || c.scheduleType}</td>
                <td className="strong">{c.targetCount?.toLocaleString()}</td>
                <td className="strong">{c.deliveredCount || 0} / {c.failedCount || 0}</td>
                <td><StatusPill status={c.status} /></td>
                <td>
                  <button className="btn secondary" style={{ padding: '5px 10px', fontSize: 11, marginRight: 6 }} onClick={() => setOpenId(openId === c.id ? null : c.id)}>{openId === c.id ? 'Close' : 'Manage'}</button>
                  {c.status === 'Draft' || c.status === 'Scheduled' ? <button className="btn" style={{ padding: '5px 10px', fontSize: 11 }} onClick={() => setStatus(c.id, 'Active')}>Launch Now</button> : null}
                </td>
              </tr>
            ))}
          />
        )}
      </Card>

      {openId && <CampaignDetail id={openId} onChanged={load} />}
    </>
  );
}

function CampaignDetail({ id, onChanged }) {
  const [targets, setTargets] = useState(null);
  const [manualMsisdn, setManualMsisdn] = useState('');
  const [importText, setImportText] = useState('');
  const [subscribers, setSubscribers] = useState(null);
  const [selectedSubs, setSelectedSubs] = useState(new Set());
  const [subSearch, setSubSearch] = useState('');
  const [report, setReport] = useState(null);
  const [logs, setLogs] = useState(null);
  const [notice, setNotice] = useState('');

  async function loadTargets() {
    setTargets(await api.get(`/campaigns/${id}/targets`));
  }
  async function loadLogs() {
    setLogs(await api.get(`/campaigns/${id}/logs`));
  }
  useEffect(() => { loadTargets(); loadLogs(); }, [id]);

  async function loadSubscribers() {
    const q = subSearch ? `?search=${encodeURIComponent(subSearch)}` : '';
    setSubscribers(await api.get(`/subscribers${q}`));
  }

  async function addManual() {
    if (!manualMsisdn.match(/^\d{10}$/)) { setNotice('MSISDN must be exactly 10 digits.'); return; }
    await api.post(`/campaigns/${id}/targets`, { msisdn: manualMsisdn, source: 'MANUAL' });
    setManualMsisdn('');
    loadTargets();
  }

  async function importBulk() {
    const res = await api.post(`/campaigns/${id}/targets/import`, { msisdns: importText });
    setNotice(`Imported ${res.added}, skipped ${res.skipped} (invalid format).`);
    setImportText('');
    loadTargets();
  }

  async function addFromSubscribers() {
    const ids = Array.from(selectedSubs);
    if (ids.length === 0) { setNotice('Select at least one subscriber first.'); return; }
    const res = await api.post(`/campaigns/${id}/targets/from-subscribers`, { subscriberIds: ids });
    setNotice(`${res.added} subscriber(s) added as targets.`);
    setSelectedSubs(new Set());
    loadTargets();
  }

  async function removeTarget(targetId) {
    await api.del(`/campaigns/${id}/targets/${targetId}`);
    loadTargets();
  }

  async function launch() {
    try {
      await api.post(`/campaigns/${id}/launch`, {});
      setNotice('Campaign launched - delivery simulated.');
      loadTargets(); loadLogs(); onChanged();
      loadReport();
    } catch (err) {
      setNotice(err.message);
    }
  }

  async function loadReport() {
    setReport(await api.get(`/campaigns/${id}/delivery-report`));
  }

  async function retryFailed() {
    const res = await api.post(`/campaigns/${id}/retry-failed`, {});
    setNotice(`Retried ${res.retried}, recovered ${res.recovered}.`);
    loadTargets(); loadLogs(); loadReport();
  }

  function toggleSub(subId) {
    setSelectedSubs((prev) => {
      const next = new Set(prev);
      next.has(subId) ? next.delete(subId) : next.add(subId);
      return next;
    });
  }

  return (
    <div className="grid cols-2" style={{ marginTop: 14 }}>
      <Card title="MSISDN Management" tag="add · import · bulk select">
        <div style={{ display: 'flex', gap: 8, marginBottom: 10 }}>
          <input placeholder="10-digit MSISDN" value={manualMsisdn} onChange={(e) => setManualMsisdn(e.target.value)} style={{ flex: 1, background: 'var(--surface-2)', border: '1px solid var(--border)', borderRadius: 8, padding: '9px 11px', color: 'var(--text)' }} />
          <button className="btn" onClick={addManual}>Add MSISDN</button>
        </div>
        <textarea placeholder="Paste MSISDNs separated by commas or new lines to bulk import…" value={importText} onChange={(e) => setImportText(e.target.value)}
          style={{ width: '100%', minHeight: 70, background: 'var(--surface-2)', border: '1px solid var(--border)', borderRadius: 8, padding: '9px 11px', color: 'var(--text)', fontFamily: 'var(--mono)', fontSize: 12 }} />
        <button className="btn secondary" style={{ marginTop: 8 }} onClick={importBulk}>Import MSISDNs</button>

        <h3 style={{ marginTop: 18 }}>From Subscriber Management <span className="tag">bulk selection</span></h3>
        <div style={{ display: 'flex', gap: 8, marginBottom: 8 }}>
          <input placeholder="Search subscribers…" value={subSearch} onChange={(e) => setSubSearch(e.target.value)} style={{ flex: 1, background: 'var(--surface-2)', border: '1px solid var(--border)', borderRadius: 8, padding: '9px 11px', color: 'var(--text)' }} />
          <button className="btn secondary" onClick={loadSubscribers}>Search</button>
        </div>
        {subscribers && (
          <>
            <div style={{ maxHeight: 180, overflowY: 'auto', border: '1px solid var(--border)', borderRadius: 8, padding: 8 }}>
              {subscribers.map((s) => (
                <label key={s.id} style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 12, padding: '4px 0' }}>
                  <input type="checkbox" checked={selectedSubs.has(s.id)} onChange={() => toggleSub(s.id)} />
                  {s.id} — {s.name} ({s.msisdn})
                </label>
              ))}
            </div>
            <button className="btn violet" style={{ marginTop: 8 }} onClick={addFromSubscribers}>Add Selected ({selectedSubs.size})</button>
          </>
        )}
        {notice && <div className="note">{notice}</div>}

        <h3 style={{ marginTop: 18 }}>Current Targets <span className="tag">{targets ? `${targets.length} total` : ''}</span></h3>
        {targets === null ? <Loading /> : targets.length === 0 ? <Empty text="No targets added yet." /> : (
          <DataTable headers={['MSISDN', 'Source', 'Status', '']} rows={targets.map((t) => (
            <tr key={t.id}><td className="strong">{t.msisdn}</td><td>{t.source}</td><td><StatusPill status={t.deliveryStatus === 'DELIVERED' ? 'Paid' : t.deliveryStatus === 'FAILED' ? 'Unpaid' : 'Draft'} /></td>
              <td><button className="btn secondary" style={{ padding: '3px 8px', fontSize: 10 }} onClick={() => removeTarget(t.id)}>Remove</button></td></tr>
          ))} />
        )}
      </Card>

      <Card title="Delivery & Logs" tag="progress · report · retry">
        <div style={{ display: 'flex', gap: 8, marginBottom: 12 }}>
          <button className="btn" onClick={launch}>Launch Campaign</button>
          <button className="btn secondary" onClick={loadReport}>Refresh Delivery Report</button>
          <button className="btn secondary" onClick={retryFailed}>Retry Failed Messages</button>
        </div>
        {report && (
          <div className="grid cols-3" style={{ marginBottom: 14 }}>
            <div><div className="note" style={{ margin: 0 }}>Delivered</div><div style={{ fontFamily: 'var(--mono)', fontSize: 18, color: 'var(--mint)' }}>{report.delivered}</div></div>
            <div><div className="note" style={{ margin: 0 }}>Failed</div><div style={{ fontFamily: 'var(--mono)', fontSize: 18, color: 'var(--coral)' }}>{report.failed}</div></div>
            <div><div className="note" style={{ margin: 0 }}>Pending</div><div style={{ fontFamily: 'var(--mono)', fontSize: 18, color: 'var(--amber)' }}>{report.pending}</div></div>
          </div>
        )}
        <h3>Campaign Logs</h3>
        {logs === null ? <Loading /> : logs.length === 0 ? <Empty /> : (
          <DataTable headers={['When', 'Event', 'Details']} rows={logs.map((l) => (
            <tr key={l.id}><td>{l.timestamp?.slice(0, 19).replace('T', ' ')}</td><td className="strong">{l.event}</td><td>{l.details}</td></tr>
          ))} />
        )}
      </Card>
    </div>
  );
}

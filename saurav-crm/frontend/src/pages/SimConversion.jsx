import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { PageHead, Card, StatusPill, Loading, DataTable, Empty } from '../components/ui.jsx';

function emptyForm() {
  return {
    subscriberId: '', conversionType: 'PREPAID_TO_POSTPAID', reason: '',
    oldSimNumber: '', newSimNumber: '', imsiNumber: '', ki: '', opcValue: '', iccid: '',
    msisdn: '', simType: 'Physical', simStatus: 'Pending Activation',
  };
}

const CONVERSION_LABELS = {
  PREPAID_TO_POSTPAID: 'Prepaid → Postpaid',
  POSTPAID_TO_PREPAID: 'Postpaid → Prepaid',
  SIM_SWAP: 'SIM Swap (same plan)',
  PHYSICAL_TO_ESIM: 'Physical SIM → eSIM',
  ESIM_TO_PHYSICAL: 'eSIM → Physical SIM',
};

export function SimConversion() {
  const [tab, setTab] = useState('requests'); // requests | history
  const [requests, setRequests] = useState(null);
  const [history, setHistory] = useState(null);
  const [form, setForm] = useState(emptyForm());
  const [eligibility, setEligibility] = useState(null);
  const [checking, setChecking] = useState(false);
  const [errors, setErrors] = useState([]);
  const [message, setMessage] = useState(null);
  const [auditFor, setAuditFor] = useState(null);
  const [auditLog, setAuditLog] = useState(null);

  const requiresSimIdentifiers = form.conversionType === 'PHYSICAL_TO_ESIM' || form.conversionType === 'ESIM_TO_PHYSICAL';

  async function load() {
    setRequests(await api.get('/sim-conversion'));
  }
  useEffect(() => { load(); }, []);

  useEffect(() => {
    if (tab === 'history') api.get('/sim-conversion/history').then(setHistory);
  }, [tab]);

  async function checkEligibility() {
    if (!form.subscriberId) { setErrors(['Enter a Subscriber ID first.']); return; }
    setChecking(true);
    setErrors([]);
    try {
      const res = await api.get(`/sim-conversion/eligibility?subscriberId=${encodeURIComponent(form.subscriberId)}&conversionType=${form.conversionType}`);
      setEligibility(res);
    } catch (err) {
      setEligibility({ eligible: false, notes: [err.message] });
    }
    setChecking(false);
  }

  function validate() {
    const errs = [];
    if (!form.subscriberId.trim()) errs.push('Subscriber ID is required.');
    if (requiresSimIdentifiers && !form.imsiNumber.trim()) errs.push('IMSI Number is required for SIM type conversion.');
    return errs;
  }

  async function submit(e) {
    e.preventDefault();
    const errs = validate();
    if (errs.length) { setErrors(errs); return; }
    try {
      const created = await api.post('/sim-conversion', form);
      setMessage(`Request #${created.id} submitted — status: ${created.status}.`);
      setForm(emptyForm());
      setEligibility(null);
      setErrors([]);
      load();
    } catch (err) {
      setErrors([err.message]);
    }
  }

  async function setStatus(id, status) {
    await api.put(`/sim-conversion/${id}/status`, { status });
    load();
  }

  async function viewAudit(id) {
    setAuditFor(id);
    setAuditLog(await api.get(`/sim-conversion/${id}/audit-log`));
  }

  return (
    <>
      <PageHead title="SIM Conversion" desc="Prepaid ↔ Postpaid, SIM swap, and Physical ↔ eSIM conversion, with AI eligibility checks and full audit logging." />

      <Card title="New Conversion Request">
        <form className="form-grid" onSubmit={submit}>
          <div className="field"><label>Subscriber ID</label><input placeholder="e.g. SUB-1002" value={form.subscriberId} onChange={(e) => setForm({ ...form, subscriberId: e.target.value })} /></div>
          <div className="field"><label>Conversion Type</label>
            <select value={form.conversionType} onChange={(e) => setForm({ ...form, conversionType: e.target.value })}>
              {Object.entries(CONVERSION_LABELS).map(([val, label]) => <option key={val} value={val}>{label}</option>)}
            </select>
          </div>

          <div className="field"><label>MSISDN</label><input value={form.msisdn} onChange={(e) => setForm({ ...form, msisdn: e.target.value })} /></div>
          <div className="field"><label>SIM Type</label>
            <select value={form.simType} onChange={(e) => setForm({ ...form, simType: e.target.value })}>
              <option>Physical</option><option>eSIM</option>
            </select>
          </div>
          <div className="field"><label>Old SIM Number</label><input value={form.oldSimNumber} onChange={(e) => setForm({ ...form, oldSimNumber: e.target.value })} /></div>
          <div className="field"><label>New SIM Number</label><input value={form.newSimNumber} onChange={(e) => setForm({ ...form, newSimNumber: e.target.value })} /></div>

          <div className="field"><label>IMSI Number {requiresSimIdentifiers && '*'}</label><input value={form.imsiNumber} onChange={(e) => setForm({ ...form, imsiNumber: e.target.value })} /></div>
          <div className="field"><label>KI</label><input value={form.ki} onChange={(e) => setForm({ ...form, ki: e.target.value })} /></div>
          <div className="field"><label>OPC Value</label><input value={form.opcValue} onChange={(e) => setForm({ ...form, opcValue: e.target.value })} /></div>
          <div className="field"><label>ICCID (if available)</label><input value={form.iccid} onChange={(e) => setForm({ ...form, iccid: e.target.value })} /></div>

          <div className="field"><label>SIM Status</label>
            <select value={form.simStatus} onChange={(e) => setForm({ ...form, simStatus: e.target.value })}>
              <option>Pending Activation</option><option>Active</option><option>Inactive</option><option>Blocked</option>
            </select>
          </div>
          <div className="field"><label>Reason</label><input value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} /></div>

          <div style={{ gridColumn: 'span 2', display: 'flex', gap: 10 }}>
            <button type="button" className="btn secondary" onClick={checkEligibility} disabled={checking}>{checking ? 'Checking…' : 'Check AI Eligibility'}</button>
            <button className="btn violet" type="submit">Submit Request</button>
          </div>
        </form>

        {eligibility && (
          <div className="note" style={{ color: eligibility.eligible ? 'var(--mint)' : 'var(--coral)' }}>
            {eligibility.eligible ? 'Eligible: ' : 'Not eligible: '}{eligibility.notes.join(' ')}
          </div>
        )}
        {errors.length > 0 && <div className="note" style={{ color: 'var(--coral)' }}>{errors.join(' ')}</div>}
        {message && <div className="note" style={{ color: 'var(--mint)' }}>{message}</div>}
      </Card>

      <div style={{ display: 'flex', gap: 8, margin: '14px 0' }}>
        <button className={tab === 'requests' ? 'btn' : 'btn secondary'} onClick={() => setTab('requests')}>Conversion Requests</button>
        <button className={tab === 'history' ? 'btn' : 'btn secondary'} onClick={() => setTab('history')}>Conversion History (Audit)</button>
      </div>

      {tab === 'requests' && (
        <Card title="Conversion Requests" tag={requests ? `${requests.length} total` : ''}>
          {requests === null ? <Loading /> : (
            <DataTable
              headers={['ID', 'Subscriber', 'Type', 'SIM Type', 'Status', 'AI Note', 'Action']}
              rows={requests.map((r) => (
                <tr key={r.id}>
                  <td className="strong">{r.id}</td><td className="strong">{r.subscriberId}</td>
                  <td>{CONVERSION_LABELS[r.conversionType] || r.conversionType}</td>
                  <td>{r.simType}</td>
                  <td><StatusPill status={r.status} /></td>
                  <td style={{ maxWidth: 240 }}>{r.aiEligibilityNote}</td>
                  <td>
                    {r.status === 'Pending' && (
                      <>
                        <button className="btn" style={{ padding: '5px 10px', fontSize: 11, marginRight: 6 }} onClick={() => setStatus(r.id, 'Completed')}>Approve</button>
                        <button className="btn secondary" style={{ padding: '5px 10px', fontSize: 11, marginRight: 6 }} onClick={() => setStatus(r.id, 'Rejected')}>Reject</button>
                      </>
                    )}
                    <button className="btn secondary" style={{ padding: '5px 10px', fontSize: 11 }} onClick={() => viewAudit(r.id)}>Audit Log</button>
                  </td>
                </tr>
              ))}
            />
          )}
        </Card>
      )}

      {tab === 'history' && (
        <Card title="Conversion History" tag="all requests, audit trail">
          {history === null ? <Loading /> : history.length === 0 ? <Empty /> : (
            <DataTable headers={['When', 'Request', 'Action', 'Details']} rows={history.map((h) => (
              <tr key={h.id}><td>{h.timestamp?.slice(0, 19).replace('T', ' ')}</td><td className="strong">#{h.requestId}</td><td>{h.action}</td><td>{h.details}</td></tr>
            ))} />
          )}
        </Card>
      )}

      {auditFor && (
        <Card title={`Audit Log — Request #${auditFor}`} tag="who did what, when">
          {auditLog === null ? <Loading /> : auditLog.length === 0 ? <Empty /> : (
            <DataTable headers={['When', 'Action', 'Details']} rows={auditLog.map((a) => (
              <tr key={a.id}><td>{a.timestamp?.slice(0, 19).replace('T', ' ')}</td><td>{a.action}</td><td>{a.details}</td></tr>
            ))} />
          )}
          <button className="btn secondary" style={{ marginTop: 10 }} onClick={() => setAuditFor(null)}>Close</button>
        </Card>
      )}
    </>
  );
}

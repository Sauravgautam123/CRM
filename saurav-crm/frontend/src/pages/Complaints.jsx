import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { PageHead, Card, StatusPill, Pill, Loading, DataTable, Empty } from '../components/ui.jsx';

const TYPES = ['Internet', 'Voice Call', 'SMS', 'Recharge', 'Top-up', 'Billing', 'Invoice', 'SIM', 'Network', 'VAS', 'Roaming', 'Others'];
const PRIORITIES = ['Low', 'Medium', 'High', 'Critical'];
const STATUSES = ['Open', 'Assigned', 'In Progress', 'Pending Customer', 'Resolved', 'Closed'];
const emptyForm = { subscriberId: '', msisdn: '', complaintType: 'Internet', description: '', assignedEngineer: '', priority: 'Medium', status: 'Open' };

export function Complaints() {
  const [complaints, setComplaints] = useState(null);
  const [dashboard, setDashboard] = useState(null);
  const [q, setQ] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [priorityFilter, setPriorityFilter] = useState('');
  const [form, setForm] = useState(emptyForm);
  const [editing, setEditing] = useState(null);
  const [errors, setErrors] = useState([]);

  async function load() {
    const [list, dash] = await Promise.all([
      (q || statusFilter || priorityFilter)
        ? api.get(`/complaints/search?q=${encodeURIComponent(q)}&status=${statusFilter}&priority=${priorityFilter}`)
        : api.get('/complaints'),
      api.get('/complaints/dashboard'),
    ]);
    setComplaints(list);
    setDashboard(dash);
  }
  useEffect(() => { load(); /* eslint-disable-next-line */ }, [statusFilter, priorityFilter]);

  function startEdit(c) {
    setEditing(c.id);
    setForm({ subscriberId: c.subscriberId || '', msisdn: c.msisdn || '', complaintType: c.complaintType, description: c.description || '', assignedEngineer: c.assignedEngineer || '', priority: c.priority, status: c.status });
  }

  async function submit(e) {
    e.preventDefault();
    try {
      if (editing) await api.put(`/complaints/${editing}`, form);
      else await api.post('/complaints', form);
      setForm(emptyForm);
      setEditing(null);
      setErrors([]);
      load();
    } catch (err) {
      setErrors([err.message]);
    }
  }

  async function remove(id) {
    if (!confirm('Delete this complaint?')) return;
    await api.del(`/complaints/${id}`);
    load();
  }

  const priorityType = { Critical: 'high', High: 'high', Medium: 'med', Low: 'low' };

  return (
    <>
      <PageHead title="Complaint Management" desc="Track, assign, and resolve customer complaints across every channel." />

      {dashboard && (
        <div className="grid cols-4">
          <div className="card kpi"><h3>Open</h3><div className="num blue">{dashboard.open}</div></div>
          <div className="card kpi"><h3>Pending (all open states)</h3><div className="num amber">{dashboard.open + dashboard.assigned + dashboard.inProgress + dashboard.pendingCustomer}</div></div>
          <div className="card kpi"><h3>Closed</h3><div className="num mint">{dashboard.closed + dashboard.resolved}</div></div>
          <div className="card kpi"><h3>SLA Breached</h3><div className="num coral">{dashboard.slaBreached}</div></div>
        </div>
      )}

      <Card title={editing ? `Edit ${editing}` : 'New Complaint'} tag={editing ? 'editing' : ''}>
        <form className="form-grid" onSubmit={submit}>
          <div className="field"><label>Subscriber ID</label><input value={form.subscriberId} onChange={(e) => setForm({ ...form, subscriberId: e.target.value })} /></div>
          <div className="field"><label>MSISDN</label><input value={form.msisdn} onChange={(e) => setForm({ ...form, msisdn: e.target.value })} /></div>
          <div className="field"><label>Complaint Type</label>
            <select value={form.complaintType} onChange={(e) => setForm({ ...form, complaintType: e.target.value })}>
              {TYPES.map((t) => <option key={t} value={t}>{t}</option>)}
            </select>
          </div>
          <div className="field"><label>Priority</label>
            <select value={form.priority} onChange={(e) => setForm({ ...form, priority: e.target.value })}>
              {PRIORITIES.map((p) => <option key={p} value={p}>{p}</option>)}
            </select>
          </div>
          <div className="field"><label>Assigned Engineer</label><input value={form.assignedEngineer} onChange={(e) => setForm({ ...form, assignedEngineer: e.target.value })} /></div>
          {editing && (
            <div className="field"><label>Status</label>
              <select value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
                {STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
              </select>
            </div>
          )}
          <div className="field" style={{ gridColumn: 'span 2' }}><label>Description</label><input value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></div>
          <div style={{ gridColumn: 'span 2', display: 'flex', gap: 8 }}>
            <button className="btn" type="submit">{editing ? 'Save Changes' : 'Create Complaint'}</button>
            {editing && <button type="button" className="btn secondary" onClick={() => { setEditing(null); setForm(emptyForm); }}>Cancel</button>}
          </div>
        </form>
        {errors.length > 0 && <div className="note" style={{ color: 'var(--coral)' }}>{errors.join(' ')}</div>}
      </Card>

      <Card title="All Complaints" tag={complaints ? `${complaints.length} total` : ''}>
        <div className="prompt-box">
          <input placeholder="Search complaint #, MSISDN, description…" value={q} onChange={(e) => setQ(e.target.value)} onKeyDown={(e) => e.key === 'Enter' && load()} />
          <button className="btn" onClick={load}>Search</button>
        </div>
        <div style={{ display: 'flex', gap: 8, marginBottom: 10 }}>
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} style={{ background: 'var(--surface-2)', border: '1px solid var(--border)', borderRadius: 8, padding: '7px 10px', color: 'var(--text)' }}>
            <option value="">All statuses</option>
            {STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
          </select>
          <select value={priorityFilter} onChange={(e) => setPriorityFilter(e.target.value)} style={{ background: 'var(--surface-2)', border: '1px solid var(--border)', borderRadius: 8, padding: '7px 10px', color: 'var(--text)' }}>
            <option value="">All priorities</option>
            {PRIORITIES.map((p) => <option key={p} value={p}>{p}</option>)}
          </select>
        </div>

        {complaints === null ? <Loading /> : complaints.length === 0 ? <Empty text="No complaints found." /> : (
          <DataTable
            headers={['Number', 'MSISDN', 'Type', 'Priority', 'Status', 'Engineer', 'SLA', 'Actions']}
            rows={complaints.map((c) => (
              <tr key={c.id}>
                <td className="strong">{c.id}</td><td>{c.msisdn || '-'}</td><td>{c.complaintType}</td>
                <td><Pill text={c.priority} type={priorityType[c.priority]} /></td>
                <td><StatusPill status={c.status} /></td>
                <td>{c.assignedEngineer || '-'}</td>
                <td>{isBreached(c) ? <Pill text="Breached" type="high" /> : <Pill text="OK" type="low" />}</td>
                <td>
                  <button className="btn secondary" style={{ padding: '4px 8px', fontSize: 11 }} onClick={() => startEdit(c)}>Edit</button>
                  <button className="btn secondary" style={{ padding: '4px 8px', fontSize: 11, marginLeft: 6 }} onClick={() => remove(c.id)}>Delete</button>
                </td>
              </tr>
            ))}
          />
        )}
      </Card>
    </>
  );
}

function isBreached(c) {
  const openStatuses = ['Open', 'Assigned', 'In Progress', 'Pending Customer'];
  if (!openStatuses.includes(c.status) || !c.slaHours || !c.createdDate) return false;
  const created = new Date(c.createdDate);
  return new Date() > new Date(created.getTime() + c.slaHours * 3600 * 1000);
}

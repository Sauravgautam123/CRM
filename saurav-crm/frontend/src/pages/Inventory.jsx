import { useEffect, useRef, useState } from 'react';
import { api, downloadFile } from '../api.js';
import { PageHead, Card, StatusPill, Loading, DataTable, Empty } from '../components/ui.jsx';

const SIM_TYPES = ['Physical SIM', 'Micro SIM', 'Nano SIM', 'eSIM'];
const STATUSES = ['Available', 'Assigned', 'Reserved', 'Blocked'];
const emptyForm = { msisdn: '', imsi: '', ki: '', opc: '', iccid: '', simType: 'Physical SIM', status: 'Available', batchNumber: '', vendor: '', purchaseDate: '' };

export function Inventory() {
  const [items, setItems] = useState(null);
  const [q, setQ] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [simTypeFilter, setSimTypeFilter] = useState('');
  const [form, setForm] = useState(emptyForm);
  const [errors, setErrors] = useState([]);
  const [uploadReport, setUploadReport] = useState(null);
  const [uploading, setUploading] = useState(false);
  const [assigningId, setAssigningId] = useState(null);
  const [assignSubscriberId, setAssignSubscriberId] = useState('');
  const fileInputRef = useRef(null);

  async function load() {
    const results = (q || statusFilter || simTypeFilter)
      ? await api.get(`/inventory/search?q=${encodeURIComponent(q)}&status=${statusFilter}&simType=${encodeURIComponent(simTypeFilter)}`)
      : await api.get('/inventory');
    setItems(results);
  }
  useEffect(() => { load(); /* eslint-disable-next-line */ }, [statusFilter, simTypeFilter]);

  async function submit(e) {
    e.preventDefault();
    if (!form.imsi.trim()) { setErrors(['IMSI is required.']); return; }
    try {
      await api.post('/inventory', form);
      setForm(emptyForm);
      setErrors([]);
      load();
    } catch (err) {
      setErrors([err.message]);
    }
  }

  async function remove(id) {
    if (!confirm('Delete this inventory record? This cannot be undone.')) return;
    await api.del(`/inventory/${id}`);
    load();
  }

  async function assign(id) {
    if (!assignSubscriberId.trim()) return;
    try {
      await api.post(`/inventory/${id}/assign`, { subscriberId: assignSubscriberId });
      setAssigningId(null);
      setAssignSubscriberId('');
      load();
    } catch (err) {
      setErrors([err.message]);
    }
  }

  async function unassign(id) {
    await api.post(`/inventory/${id}/unassign`, {});
    load();
  }

  async function handleUpload(e) {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    setUploadReport(null);
    try {
      const report = await api.upload('/inventory/upload', file);
      setUploadReport(report);
      load();
    } catch (err) {
      setErrors([err.message]);
    } finally {
      setUploading(false);
      if (fileInputRef.current) fileInputRef.current.value = '';
    }
  }

  return (
    <>
      <PageHead title="Inventory Management" desc="Upload, search, assign, and track SIM stock." />

      <Card title="Add SIM to Inventory">
        <form className="form-grid" onSubmit={submit}>
          <div className="field"><label>MSISDN</label><input value={form.msisdn} onChange={(e) => setForm({ ...form, msisdn: e.target.value })} /></div>
          <div className="field"><label>IMSI *</label><input value={form.imsi} onChange={(e) => setForm({ ...form, imsi: e.target.value })} required /></div>
          <div className="field"><label>KI</label><input value={form.ki} onChange={(e) => setForm({ ...form, ki: e.target.value })} /></div>
          <div className="field"><label>OPC</label><input value={form.opc} onChange={(e) => setForm({ ...form, opc: e.target.value })} /></div>
          <div className="field"><label>ICCID</label><input value={form.iccid} onChange={(e) => setForm({ ...form, iccid: e.target.value })} /></div>
          <div className="field"><label>SIM Type</label>
            <select value={form.simType} onChange={(e) => setForm({ ...form, simType: e.target.value })}>
              {SIM_TYPES.map((s) => <option key={s} value={s}>{s}</option>)}
            </select>
          </div>
          <div className="field"><label>Status</label>
            <select value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
              {STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
            </select>
          </div>
          <div className="field"><label>Batch Number</label><input value={form.batchNumber} onChange={(e) => setForm({ ...form, batchNumber: e.target.value })} /></div>
          <div className="field"><label>Vendor</label><input value={form.vendor} onChange={(e) => setForm({ ...form, vendor: e.target.value })} /></div>
          <div className="field"><label>Purchase Date</label><input type="date" value={form.purchaseDate} onChange={(e) => setForm({ ...form, purchaseDate: e.target.value })} /></div>
          <div style={{ gridColumn: 'span 2' }}><button className="btn" type="submit">Add SIM</button></div>
        </form>
        {errors.length > 0 && <div className="note" style={{ color: 'var(--coral)' }}>{errors.join(' ')}</div>}
      </Card>

      <Card title="Upload / Download">
        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
          <button className="btn secondary" onClick={() => downloadFile('/inventory/template', 'sim_inventory_template.xlsx')}>Download Excel Template</button>
          <button className="btn secondary" onClick={() => downloadFile('/inventory/export', 'sim_inventory_export.xlsx')}>Export to Excel</button>
          <button className="btn violet" onClick={() => fileInputRef.current?.click()} disabled={uploading}>
            {uploading ? 'Uploading…' : 'Upload Inventory Excel'}
          </button>
          <input ref={fileInputRef} type="file" accept=".xlsx" style={{ display: 'none' }} onChange={handleUpload} />
        </div>
        {uploadReport && (
          <div className="note" style={{ marginTop: 10 }}>
            <b>Upload report:</b> {uploadReport.totalRows} rows · {uploadReport.imported} imported · {uploadReport.skipped} skipped · {uploadReport.failed} failed
            {uploadReport.errors?.length > 0 && (
              <ul style={{ margin: '8px 0 0', paddingLeft: 18, maxHeight: 140, overflowY: 'auto' }}>
                {uploadReport.errors.map((e, i) => <li key={i}>{e}</li>)}
              </ul>
            )}
          </div>
        )}
      </Card>

      <Card title="All Inventory" tag={items ? `${items.length} total` : ''}>
        <div className="prompt-box">
          <input placeholder="Search MSISDN, IMSI, ICCID, batch, vendor…" value={q} onChange={(e) => setQ(e.target.value)} onKeyDown={(e) => e.key === 'Enter' && load()} />
          <button className="btn" onClick={load}>Search</button>
        </div>
        <div style={{ display: 'flex', gap: 8, marginBottom: 10 }}>
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} style={{ background: 'var(--surface-2)', border: '1px solid var(--border)', borderRadius: 8, padding: '7px 10px', color: 'var(--text)' }}>
            <option value="">All statuses</option>
            {STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
          </select>
          <select value={simTypeFilter} onChange={(e) => setSimTypeFilter(e.target.value)} style={{ background: 'var(--surface-2)', border: '1px solid var(--border)', borderRadius: 8, padding: '7px 10px', color: 'var(--text)' }}>
            <option value="">All SIM types</option>
            {SIM_TYPES.map((s) => <option key={s} value={s}>{s}</option>)}
          </select>
        </div>

        {items === null ? <Loading /> : items.length === 0 ? <Empty text="No SIM inventory yet." /> : (
          <DataTable
            headers={['ID', 'MSISDN', 'IMSI', 'ICCID', 'Type', 'Status', 'Batch', 'Vendor', 'Assigned', 'Actions']}
            rows={items.map((it) => (
              <tr key={it.id}>
                <td className="strong">{it.id}</td>
                <td>{it.msisdn || '-'}</td><td>{it.imsi}</td><td>{it.iccid || '-'}</td>
                <td>{it.simType}</td><td><StatusPill status={it.status} /></td>
                <td>{it.batchNumber || '-'}</td><td>{it.vendor || '-'}</td>
                <td>{it.assignedSubscriberId || '-'}</td>
                <td>
                  {it.status === 'Available' && assigningId !== it.id && (
                    <button className="btn secondary" style={{ padding: '4px 8px', fontSize: 11 }} onClick={() => setAssigningId(it.id)}>Assign</button>
                  )}
                  {assigningId === it.id && (
                    <span style={{ display: 'inline-flex', gap: 6 }}>
                      <input style={{ width: 90, background: 'var(--surface-2)', border: '1px solid var(--border)', borderRadius: 6, padding: '4px 6px', color: 'var(--text)' }} placeholder="SUB-1001" value={assignSubscriberId} onChange={(e) => setAssignSubscriberId(e.target.value)} />
                      <button className="btn" style={{ padding: '4px 8px', fontSize: 11 }} onClick={() => assign(it.id)}>OK</button>
                    </span>
                  )}
                  {it.status === 'Assigned' && <button className="btn secondary" style={{ padding: '4px 8px', fontSize: 11, marginLeft: 6 }} onClick={() => unassign(it.id)}>Unassign</button>}
                  <button className="btn secondary" style={{ padding: '4px 8px', fontSize: 11, marginLeft: 6 }} onClick={() => remove(it.id)}>Delete</button>
                </td>
              </tr>
            ))}
          />
        )}
      </Card>
    </>
  );
}

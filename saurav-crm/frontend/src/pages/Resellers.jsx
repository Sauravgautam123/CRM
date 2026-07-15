import { useEffect, useState } from 'react';
import { api, fmtINR, fmtCBM } from '../api.js';
import { PageHead, Card, StatusPill, Loading, DataTable, Empty } from '../components/ui.jsx';

function emptyReseller() {
  return {
    resellerName: '', shopBusinessName: '', ownerName: '', mobileNumber: '', email: '',
    groupName: '', address: '', city: '', state: '', country: 'India', pinCode: '',
    gstNumber: '', panNumber: '', walletBalance: '', discountPct: '', creditLimit: '', totalAmount: '',
    paymentTerms: 'Net 30', status: 'Active', notes: '',
  };
}

/** Item 4: client-side preview of the same calc the backend performs on save. */
function calcPreview(totalAmount, discountPct) {
  const total = Number(totalAmount);
  const pct = Number(discountPct);
  if (!totalAmount || !discountPct || Number.isNaN(total) || Number.isNaN(pct)) return null;
  const discountAmount = Math.round(total * pct) / 100;
  return { discountAmount, finalAmount: Math.round((total - discountAmount) * 100) / 100 };
}

export function Reseller() {
  const [page, setPage] = useState(0);
  const [pageData, setPageData] = useState(null);
  const [search, setSearch] = useState('');
  const [form, setForm] = useState(emptyReseller());
  const [editingId, setEditingId] = useState(null);
  const [errors, setErrors] = useState([]);
  const [selected, setSelected] = useState(null);
  const [topupAmt, setTopupAmt] = useState(1000);
  const pageSize = 8;

  async function load() {
    const q = search ? `&search=${encodeURIComponent(search)}` : '';
    setPageData(await api.get(`/resellers?page=${page}&size=${pageSize}${q}`));
  }
  useEffect(() => { load(); }, [page, search]);

  function validateClientSide() {
    const errs = [];
    if (!form.resellerName.trim()) errs.push('Reseller Name is required.');
    if (!form.mobileNumber.trim()) errs.push('Mobile Number is required.');
    else if (!/^\d{10}$/.test(form.mobileNumber)) errs.push('Mobile Number must be exactly 10 digits.');
    if (form.email && !form.email.includes('@')) errs.push('Email format looks invalid.');
    if (form.gstNumber && form.gstNumber.length !== 15) errs.push('GST Number must be 15 characters.');
    if (form.panNumber && form.panNumber.length !== 10) errs.push('PAN Number must be 10 characters.');
    return errs;
  }

  async function submit(e) {
    e.preventDefault();
    const clientErrors = validateClientSide();
    if (clientErrors.length) { setErrors(clientErrors); return; }
    const payload = {
      ...form,
      walletBalance: form.walletBalance === '' ? null : Number(form.walletBalance),
      creditLimit: form.creditLimit === '' ? null : Number(form.creditLimit),
      totalAmount: form.totalAmount === '' ? null : Number(form.totalAmount),
      discountPct: form.discountPct === '' ? null : Number(form.discountPct),
    };
    try {
      if (editingId) await api.put(`/resellers/${editingId}`, payload);
      else await api.post('/resellers', payload);
      setForm(emptyReseller());
      setEditingId(null);
      setErrors([]);
      setPage(0);
      load();
    } catch (err) {
      setErrors([err.message]);
    }
  }

  function startEdit(r) {
    setEditingId(r.id);
    setForm({ ...emptyReseller(), ...r });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  async function remove(id) {
    if (!confirm('Delete this reseller? This cannot be undone.')) return;
    await api.del(`/resellers/${id}`);
    load();
  }

  async function topup(id, type) {
    await api.post(`/resellers/${id}/topup`, { amount: topupAmt, type });
    load();
    if (selected) setSelected(await api.get(`/resellers/${id}`));
  }

  const totalPages = pageData ? pageData.totalPages : 1;
  const preview = calcPreview(form.totalAmount, form.discountPct);

  return (
    <>
      <PageHead title="Reseller" desc="Single unified reseller module - add, edit, search, and manage wallet balance (CBM)." />

      <Card title={editingId ? `Edit Reseller — ${editingId}` : 'Add Reseller'}>
        <form className="form-grid" onSubmit={submit}>
          <div className="field"><label>Reseller Name *</label><input value={form.resellerName} onChange={(e) => setForm({ ...form, resellerName: e.target.value })} /></div>
          <div className="field"><label>Shop / Business Name</label><input value={form.shopBusinessName} onChange={(e) => setForm({ ...form, shopBusinessName: e.target.value })} /></div>
          <div className="field"><label>Owner Name</label><input value={form.ownerName} onChange={(e) => setForm({ ...form, ownerName: e.target.value })} /></div>
          <div className="field"><label>Mobile Number *</label><input value={form.mobileNumber} onChange={(e) => setForm({ ...form, mobileNumber: e.target.value })} /></div>
          <div className="field"><label>Email ID</label><input value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
          <div className="field"><label>Group Name</label><input value={form.groupName} onChange={(e) => setForm({ ...form, groupName: e.target.value })} /></div>
          <div className="field"><label>Address</label><input value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} /></div>
          <div className="field"><label>City</label><input value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} /></div>
          <div className="field"><label>State</label><input value={form.state} onChange={(e) => setForm({ ...form, state: e.target.value })} /></div>
          <div className="field"><label>Country</label><input value={form.country} onChange={(e) => setForm({ ...form, country: e.target.value })} /></div>
          <div className="field"><label>PIN Code</label><input value={form.pinCode} onChange={(e) => setForm({ ...form, pinCode: e.target.value })} /></div>
          <div className="field"><label>GST Number (optional)</label><input value={form.gstNumber} onChange={(e) => setForm({ ...form, gstNumber: e.target.value })} /></div>
          <div className="field"><label>PAN Number (optional)</label><input value={form.panNumber} onChange={(e) => setForm({ ...form, panNumber: e.target.value })} /></div>
          <div className="field"><label>Amount to Purchase / Wallet Recharge</label><input type="number" placeholder="Enter Opening Balance" value={form.walletBalance} onChange={(e) => setForm({ ...form, walletBalance: e.target.value })} /></div>
          <div className="field"><label>Credit Limit</label><input type="number" placeholder="Enter Credit Limit" value={form.creditLimit} onChange={(e) => setForm({ ...form, creditLimit: e.target.value })} /></div>
          <div className="field"><label>Payment Terms</label>
            <select value={form.paymentTerms} onChange={(e) => setForm({ ...form, paymentTerms: e.target.value })}>
              <option>Net 15</option><option>Net 30</option><option>Prepaid</option><option>COD</option>
            </select>
          </div>
          <div className="field"><label>Status</label>
            <select value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
              <option>Active</option><option>Inactive</option>
            </select>
          </div>
          <div className="field" style={{ gridColumn: 'span 2' }}><label>Notes</label><input value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} /></div>

          <div style={{ gridColumn: 'span 2' }}>
            <h4 style={{ margin: '4px 0 8px', color: 'var(--text-dim)', fontSize: 13, textTransform: 'uppercase', letterSpacing: '.5px' }}>Credit Limit Section — Discount Calculation</h4>
          </div>
          <div className="field"><label>Total Amount</label><input type="number" placeholder="e.g. 10000" value={form.totalAmount} onChange={(e) => setForm({ ...form, totalAmount: e.target.value })} /></div>
          <div className="field"><label>Discount %</label><input type="number" placeholder="e.g. 15" value={form.discountPct} onChange={(e) => setForm({ ...form, discountPct: e.target.value })} /></div>
          <div style={{ gridColumn: 'span 2' }} className="card">
            <div style={{ display: 'flex', justifyContent: 'space-between' }}>
              <span>Discount Amount</span><b>{preview ? fmtINR(preview.discountAmount) : 'Enter amount & discount %'}</b>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 6 }}>
              <span>Final Payable Amount</span><b>{preview ? fmtINR(preview.finalAmount) : '—'}</b>
            </div>
            <div className="note" style={{ marginTop: 6 }}>Calculated automatically — no manual entry.</div>
          </div>

          <div style={{ gridColumn: 'span 2', display: 'flex', gap: 10 }}>
            <button className="btn" type="submit">{editingId ? 'Save Changes' : 'Add Reseller'}</button>
            {editingId && <button type="button" className="btn secondary" onClick={() => { setEditingId(null); setForm(emptyReseller()); setErrors([]); }}>Cancel</button>}
          </div>
        </form>
        {errors.length > 0 && <div className="note" style={{ color: 'var(--coral)' }}>{errors.join(' ')}</div>}
      </Card>

      <Card title="All Resellers" tag={pageData ? `${pageData.totalElements} total` : ''}>
        <div className="prompt-box">
          <input placeholder="Search by name, business, mobile, or ID…" value={search} onChange={(e) => { setSearch(e.target.value); setPage(0); }} />
        </div>
        {pageData === null ? <Loading /> : (
          <>
            <DataTable
              headers={['ID', 'Reseller', 'Group', 'City', 'Mobile', 'Credit Limit', 'Wallet (CBM)', 'Payable', 'Status', 'Actions']}
              rows={pageData.content.map((r) => (
                <tr key={r.id}>
                  <td className="strong">{r.id}</td>
                  <td className="clickable" onClick={() => setSelected(r)} style={{ cursor: 'pointer' }}>{r.resellerName}</td>
                  <td>{r.groupName || '—'}</td><td>{r.city}</td><td>{r.mobileNumber}</td>
                  <td>{fmtCBM(r.creditLimit, 'Enter Credit Limit')}</td>
                  <td className="strong">{fmtCBM(r.walletBalance, 'Enter Opening Balance')}</td>
                  <td><b>{fmtCBM(r.finalPayableAmount)}</b></td>
                  <td><StatusPill status={r.status} /></td>
                  <td>
                    <button className="btn secondary" style={{ padding: '4px 9px', fontSize: 11, marginRight: 6 }} onClick={() => startEdit(r)}>Edit</button>
                    <button className="btn secondary" style={{ padding: '4px 9px', fontSize: 11 }} onClick={() => remove(r.id)}>Delete</button>
                  </td>
                </tr>
              ))}
            />
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 12 }}>
              <span className="note" style={{ margin: 0 }}>Page {page + 1} of {Math.max(totalPages, 1)}</span>
              <div style={{ display: 'flex', gap: 8 }}>
                <button className="btn secondary" disabled={page === 0} onClick={() => setPage((p) => Math.max(0, p - 1))}>← Prev</button>
                <button className="btn secondary" disabled={page + 1 >= totalPages} onClick={() => setPage((p) => p + 1)}>Next →</button>
              </div>
            </div>
          </>
        )}
      </Card>

      {selected && (
        <Card title={`Wallet — ${selected.resellerName}`} tag="reseller CBM">
          <div style={{ fontSize: 24, fontFamily: 'var(--mono)', color: 'var(--mint)', marginBottom: 10 }}>{fmtCBM(selected.walletBalance, 'Enter Opening Balance')}</div>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <input type="number" value={topupAmt} onChange={(e) => setTopupAmt(Number(e.target.value))} style={{ width: 120, background: 'var(--surface-2)', border: '1px solid var(--border)', borderRadius: 8, padding: '9px 11px', color: 'var(--text)' }} />
            <button className="btn" onClick={() => topup(selected.id, 'TOPUP')}>Top Up</button>
            <button className="btn secondary" onClick={() => topup(selected.id, 'DEBIT')}>Debit</button>
            <button className="btn secondary" onClick={() => setSelected(null)}>Close</button>
          </div>
        </Card>
      )}
    </>
  );
}

export function ResellerSalesReport() {
  const [report, setReport] = useState(null);
  useEffect(() => { api.get('/resellers/sales-report').then(setReport); }, []);
  if (!report) return <Loading />;
  const s = report.summary;

  return (
    <>
      <PageHead title="Reseller Sales Report" desc="Aggregated performance across all resellers." />
      <div className="grid cols-4">
        <div className="card kpi"><h3>Total Sales</h3><div className="num blue">{fmtINR(s.totalSales)}</div><div className="delta">{s.count} resellers · {s.activeCount} active</div></div>
        <div className="card kpi"><h3>Total Activations</h3><div className="num mint">{s.totalActivations}</div><div className="delta">this cycle</div></div>
        <div className="card kpi"><h3>Total Commission</h3><div className="num amber">{fmtINR(Math.round(s.totalCommission))}</div><div className="delta">this cycle</div></div>
        <div className="card kpi"><h3>Total Wallet Balance</h3><div className="num amber">{fmtINR(Math.round(s.totalWalletBalance))}</div><div className="delta">CBM total</div></div>
      </div>
      <div className="grid cols-2" style={{ marginTop: 14 }}>
        <Card title="Top Performers">
          {report.topPerformers.length === 0 ? <Empty /> : (
            <DataTable headers={['ID', 'Name', 'City', 'Sales']} rows={report.topPerformers.map((r) => (
              <tr key={r.id}><td className="strong">{r.id}</td><td>{r.resellerName}</td><td>{r.city}</td><td className="strong">{fmtINR(r.monthlySales)}</td></tr>
            ))} />
          )}
        </Card>
        <Card title="Sales by State">
          <DataTable headers={['State', 'Sales']} rows={Object.entries(report.byRegion).map(([state, sales]) => (
            <tr key={state}><td>{state}</td><td className="strong">{fmtINR(sales)}</td></tr>
          ))} />
        </Card>
      </div>
    </>
  );
}

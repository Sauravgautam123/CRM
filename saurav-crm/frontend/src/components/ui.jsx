export function PageHead({ title, desc }) {
  return (
    <div className="page-head">
      <h1>{title}</h1>
      <p>{desc}</p>
    </div>
  );
}

export function Card({ title, tag, children, span }) {
  return (
    <div className="card" style={span ? { gridColumn: `span ${span}` } : undefined}>
      {title && (
        <h3>
          {title}
          {tag && <span className="tag">{tag}</span>}
        </h3>
      )}
      {children}
    </div>
  );
}

export function StatusPill({ status }) {
  const map = {
    Active: 'active', Suspended: 'suspended', Draft: 'draft', Paid: 'paid', Unpaid: 'unpaid',
    Pending: 'med', Approved: 'low', Rejected: 'high', Completed: 'low',
    Inactive: 'draft', Archived: 'high',
    Available: 'low', Assigned: 'med', Reserved: 'med', Blocked: 'high',
    Open: 'high', 'In Progress': 'med', 'Pending Customer': 'med', Resolved: 'low', Closed: 'draft',
  };
  return <span className={`pill ${map[status] || 'ai'}`}>{status}</span>;
}

export function Pill({ text, type }) {
  return <span className={`pill ${type}`}>{text}</span>;
}

export function BarRow({ label, valLabel, pct, color }) {
  return (
    <div className="bar-row">
      <span className="lbl">{label}</span>
      <div className="bar-track"><div className="bar-fill" style={{ width: `${pct}%`, background: color }}></div></div>
      <span className="val">{valLabel}</span>
    </div>
  );
}

export function Loading() {
  return <div className="loading">Loading…</div>;
}

export function Empty({ text = 'No records found.' }) {
  return <div className="empty">{text}</div>;
}

export function DataTable({ headers, rows }) {
  if (!rows || rows.length === 0) return <Empty />;
  return (
    <table>
      <tbody>
        <tr>{headers.map((h) => <th key={h}>{h}</th>)}</tr>
        {rows}
      </tbody>
    </table>
  );
}

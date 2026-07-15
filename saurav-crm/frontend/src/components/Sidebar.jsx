import { useState } from 'react';

export const NAV = [
  {
    id: 'subscriber-master', label: 'Subscriber Master', icon: '👤',
    children: [
      { id: 'subscriber-management', label: 'Subscriber Management' },
      { id: 'search-subscriber', label: 'Search Subscriber' },
    ],
  },
  {
    id: 'reseller-management', label: 'Reseller Management', icon: '◆',
    children: [
      { id: 'reseller', label: 'Reseller' },
      { id: 'reseller-sales-report', label: 'Reseller Sales Report' },
    ],
  },
  {
    id: 'invoice-group', label: 'Invoice', icon: '🧾',
    children: [
      { id: 'invoices', label: 'Invoices' },
    ],
  },
  {
    id: 'tariff-plan-management', label: 'Tariff / Plan Management', icon: '▦',
    children: [
      { id: 'create-tariff', label: 'Create Tariff' },
      { id: 'tariff-plans', label: 'Tariff Plans' },
      { id: 'broadband-plan', label: 'BroadBand Plan' },
    ],
  },
  {
    id: 'inventory-group', label: 'Inventory Management', icon: '📶',
    children: [
      { id: 'inventory', label: 'SIM Inventory' },
    ],
  },
  {
    id: 'complaint-group', label: 'Complaint Management', icon: '🛠️',
    children: [
      { id: 'complaints', label: 'Complaints' },
    ],
  },
  {
    id: 'sim-conversion-group', label: 'SIM Conversion', icon: '🔄',
    children: [
      { id: 'sim-conversion', label: 'Conversion Requests' },
    ],
  },
  {
    id: 'campaigns-group', label: 'Campaign Management', icon: '📣',
    children: [
      { id: 'campaigns', label: 'Campaigns' },
    ],
  },
  {
    id: 'ai-insights', label: 'AI Insights', icon: '✦',
    children: [
      { id: 'ai-overview', label: 'Overview' },
      { id: 'ai-billing', label: 'Billing AI' },
      { id: 'ai-collections', label: 'Collections & Risk' },
      { id: 'ai-fraud', label: 'Fraud & Retention' },
      { id: 'ai-support', label: 'Support & Chatbot' },
      { id: 'ai-reports', label: 'Reports & Notify' },
    ],
  },
];

export default function Sidebar({ active, onNavigate, apiStatus }) {
  const [openGroups, setOpenGroups] = useState(() => {
    const g = NAV.find((grp) => grp.children.some((c) => c.id === active));
    return new Set(g ? [g.id] : [NAV[0].id]);
  });

  function toggleGroup(id) {
    setOpenGroups((prev) => {
      const next = new Set(prev);
      next.has(id) ? next.delete(id) : next.add(id);
      return next;
    });
  }

  return (
    <aside className="sidebar">
      <div className="brand">
        <div className="brand-bars"><i></i><i></i><i></i><i></i></div>
        <div>
          <div className="brand-name">Saurav CRM</div>
          <div className="brand-sub">Telecom BSS Platform</div>
        </div>
      </div>
      <nav className="nav">
        {NAV.map((group) => (
          <div className={`nav-group ${openGroups.has(group.id) ? 'open' : ''}`} key={group.id}>
            <div className="nav-group-head" onClick={() => toggleGroup(group.id)}>
              <span>{group.icon} {group.label}</span>
              <span className="chev">▾</span>
            </div>
            <div className="nav-children">
              {group.children.map((c) => (
                <div
                  key={c.id}
                  className={`nav-item ${c.id === active ? 'active' : ''}`}
                  onClick={() => onNavigate(c.id)}
                >
                  {c.label}
                </div>
              ))}
            </div>
          </div>
        ))}
      </nav>
      <div className="sidebar-foot">{apiStatus}</div>
    </aside>
  );
}

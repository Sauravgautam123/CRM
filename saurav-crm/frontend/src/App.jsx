import { useEffect, useState } from 'react';
import Sidebar from './components/Sidebar.jsx';
import { api } from './api.js';
import { SubscriberManagement, SearchSubscriber } from './pages/Subscribers.jsx';
import { Reseller, ResellerSalesReport } from './pages/Resellers.jsx';
import { CreateTariff, TariffPlans, BroadbandPlan } from './pages/Tariffs.jsx';
import { SimConversion } from './pages/SimConversion.jsx';
import { Campaigns } from './pages/Campaigns.jsx';
import { Invoices } from './pages/Invoices.jsx';
import { Inventory } from './pages/Inventory.jsx';
import { Complaints } from './pages/Complaints.jsx';
import { AIOverview, BillingAI, CollectionsAI, FraudAI, SupportAI, ReportsAI } from './pages/Ai.jsx';

const routes = {
  'subscriber-management': SubscriberManagement,
  'search-subscriber': SearchSubscriber,
  'reseller': Reseller,
  'reseller-sales-report': ResellerSalesReport,
  'create-tariff': CreateTariff,
  'tariff-plans': TariffPlans,
  'broadband-plan': BroadbandPlan,
  'sim-conversion': SimConversion,
  'campaigns': Campaigns,
  'invoices': Invoices,
  'inventory': Inventory,
  'complaints': Complaints,
  'ai-overview': AIOverview,
  'ai-billing': BillingAI,
  'ai-collections': CollectionsAI,
  'ai-fraud': FraudAI,
  'ai-support': SupportAI,
  'ai-reports': ReportsAI,
};

const TICKER_ITEMS = [
  'flagged billing-failure risks before this run',
  'routed support tickets automatically today',
  'recommended credit limit changes for at-risk accounts',
  'generated invoice summaries in the last hour',
  'sent personalized dunning reminders to overdue accounts',
];

export default function App() {
  const [page, setPage] = useState('ai-overview');
  const [apiStatus, setApiStatus] = useState('Connecting to API…');
  const [searchBox, setSearchBox] = useState('');

  useEffect(() => {
    api.get('/health')
      .then((h) => setApiStatus(`API connected · LLM: ${h.llmProvider}`))
      .catch(() => setApiStatus('API not reachable — start the Spring Boot backend (see README).'));
  }, []);

  const Page = routes[page] || (() => <div className="empty">Page not implemented yet.</div>);

  return (
    <div className="app">
      <Sidebar active={page} onNavigate={setPage} apiStatus={apiStatus} />
      <main>
        <div className="topbar">
          <div className="search">
            <span>🔎</span>
            <input
              placeholder="Search subscriber, MSISDN, invoice…"
              value={searchBox}
              onChange={(e) => setSearchBox(e.target.value)}
              onKeyDown={(e) => { if (e.key === 'Enter') setPage('search-subscriber'); }}
            />
          </div>
          <div className="ticker">
            <div className="ticker-track">
              {[...TICKER_ITEMS, ...TICKER_ITEMS].map((t, i) => <span key={i}>● <b>AI</b> {t}</span>)}
            </div>
          </div>
        </div>
        <div id="content">
          <Page />
        </div>
      </main>
    </div>
  );
}

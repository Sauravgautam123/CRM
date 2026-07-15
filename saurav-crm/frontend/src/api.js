const BASE = '/api';

async function handle(res) {
  if (!res.ok) {
    const err = await res.json().catch(() => ({ error: res.statusText }));
    throw new Error(err.error || 'Request failed');
  }
  if (res.status === 204) return null;
  return res.json();
}

export const api = {
  get: (path) => fetch(`${BASE}${path}`).then(handle),
  post: (path, body) => fetch(`${BASE}${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  }).then(handle),
  put: (path, body) => fetch(`${BASE}${path}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  }).then(handle),
  del: (path) => fetch(`${BASE}${path}`, { method: 'DELETE' }).then(handle),
  // Excel upload (multipart) - separate from post() above since that always
  // sends JSON, which breaks multipart/form-data uploads.
  upload: (path, file) => {
    const formData = new FormData();
    formData.append('file', file);
    return fetch(`${BASE}${path}`, { method: 'POST', body: formData }).then(handle);
  },
};

export async function downloadFile(path, filename) {
  const res = await fetch(`${BASE}${path}`);
  if (!res.ok) throw new Error(`Download failed: ${res.status}`);
  const blob = await res.blob();
  const url = window.URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  window.URL.revokeObjectURL(url);
}

export function fmtINR(n) {
  return '₹' + Number(n || 0).toLocaleString('en-IN');
}

/**
 * CBM (Customer Balance Management) fields - credit limit, wallet/opening balance,
 * discount amount, payable amount - should never show a bare 0 or 0.00. Null,
 * undefined, and exactly-zero all render as a placeholder instead.
 */
export function fmtCBM(n, placeholder = 'Enter Opening Balance') {
  if (n === null || n === undefined || n === '' || Number(n) === 0) return placeholder;
  return fmtINR(n);
}

const listEl = document.getElementById('list');
const msgEl = document.getElementById('message');
const fileInput = document.getElementById('fileInput');
const uploadBtn = document.getElementById('uploadBtn');
const busyEl = document.getElementById('busy');
let invoices = [];

const LABELS = {
    READY: 'Safe to approve',
    NEEDS_REVIEW: 'Needs human review',
    APPROVED: 'Approved',
    REJECTED: 'Rejected'
};

// Invoice text comes from the AI/outside world, so always escape it before putting it in HTML.
function esc(s) {
    return String(s ?? '').replace(/[&<>"']/g, c =>
        ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}
function money(v, cur) { return v == null ? '—' : (cur ? cur + ' ' : '') + Number(v).toFixed(2); }
function show(text) { msgEl.textContent = text || ''; msgEl.hidden = !text; }

function render() {
    if (invoices.length === 0) {
        listEl.innerHTML = '<p>No invoices yet. Upload one above.</p>';
        return;
    }
    listEl.innerHTML = invoices.map(inv => {
        const issues = inv.issues ? inv.issues.split('\n') : [];
        const rows = inv.lineItems.map(li => `
      <tr><td>${esc(li.description)}</td><td>${li.quantity ?? '—'}</td>
      <td>${money(li.unitPrice)}</td><td>${money(li.amount)}</td></tr>`).join('');
        const canAct = inv.status === 'READY' || inv.status === 'NEEDS_REVIEW';
        return `
    <div class="card">
      <div class="head">
        <strong>${esc(inv.vendorName) || 'Unknown vendor'} — #${esc(inv.invoiceNumber) || '?'}</strong>
        <span class="badge ${inv.status}">${LABELS[inv.status]}</span>
      </div>
      <div class="grid">
        <div><span>Invoice date</span>${esc(inv.invoiceDate) || '—'}</div>
        <div><span>Due date</span>${esc(inv.dueDate) || '—'}</div>
        <div><span>Subtotal</span>${money(inv.subtotal, inv.currency)}</div>
        <div><span>Tax</span>${money(inv.tax, inv.currency)}</div>
        <div><span>Total</span><strong>${money(inv.total, inv.currency)}</strong></div>
        <div><span>AI confidence</span>${esc(inv.confidence)}</div>
      </div>
      ${issues.length ? `<div class="issues"><strong>Please check:</strong><ul>${issues.map(i => `<li>${esc(i)}</li>`).join('')}</ul></div>` : ''}
      <table>
        <tr><th>Description</th><th>Qty</th><th>Unit price</th><th>Amount</th></tr>
        ${rows || '<tr><td colspan="4">No line items</td></tr>'}
      </table>
      <small>File: ${esc(inv.fileName)}</small>
      ${canAct ? `<div class="actions">
        <button class="green" onclick="act(${inv.id}, 'approve')">Approve</button>
        <button class="red" onclick="act(${inv.id}, 'reject')">Reject</button>
      </div>` : ''}
    </div>`;
    }).join('');
}

async function loadAll() {
    const res = await fetch('/api/invoices');
    invoices = await res.json();
    render();
}

document.getElementById('uploadForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    show('');
    const file = fileInput.files[0];
    if (!file) { show('Please choose a file first.'); return; }
    const fd = new FormData();
    fd.append('file', file);
    uploadBtn.disabled = true; busyEl.hidden = false;
    try {
        const res = await fetch('/api/invoices/upload', { method: 'POST', body: fd });
        const data = await res.json();
        if (!res.ok) throw new Error(data.error || 'Upload failed');
        invoices.unshift(data);
        render();
        fileInput.value = '';
    } catch (err) {
        show(err.message);
    } finally {
        uploadBtn.disabled = false; busyEl.hidden = true;
    }
});

async function act(id, action) {
    show('');
    const inv = invoices.find(i => i.id === id);
    let override = false;
    if (action === 'approve' && inv.status === 'NEEDS_REVIEW') {
        if (!confirm('This invoice has warnings:\n\n' + inv.issues + '\n\nApprove anyway?')) return;
        override = true;
    }
    const res = await fetch(`/api/invoices/${id}/${action}?override=${override}`, { method: 'POST' });
    const data = await res.json();
    if (!res.ok) { show(data.error || 'Action failed'); return; }
    invoices = invoices.map(i => i.id === id ? data : i);
    render();
}

loadAll();
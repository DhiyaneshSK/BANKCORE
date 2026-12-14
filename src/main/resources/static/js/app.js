const state = {
  token: localStorage.getItem('bankcore_token'),
  user: JSON.parse(localStorage.getItem('bankcore_user') || 'null'),
  accounts: [],
  chart: null
};

const SECTION_TITLES = {
  dashboard: 'Dashboard',
  accounts: 'Accounts',
  operations: 'Deposit, Withdraw & Transfer',
  transactions: 'Transaction History',
  beneficiaries: 'Beneficiaries',
  profile: 'Profile',
  adminDashboard: 'Admin Overview',
  adminCustomers: 'Customers & Accounts',
  adminTransactions: 'All Bank Transactions',
  adminAudit: 'Audit Logs'
};

document.addEventListener('DOMContentLoaded', () => {
  if (state.token && state.user) {
    enterApp();
  }
});

function showToast(message, type = 'success') {
  const id = 'toast-' + Date.now();
  const bg = type === 'error' ? 'text-bg-danger' : 'text-bg-success';
  const html = `
    <div id="${id}" class="toast align-items-center ${bg} border-0" role="alert">
      <div class="d-flex">
        <div class="toast-body">${escapeHtml(message)}</div>
        <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button>
      </div>
    </div>`;
  const container = document.getElementById('toastContainer');
  container.insertAdjacentHTML('beforeend', html);
  const el = document.getElementById(id);
  const toast = new bootstrap.Toast(el, { delay: 3500 });
  toast.show();
  el.addEventListener('hidden.bs.toast', () => el.remove());
}

async function api(path, options = {}) {
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
  if (state.token) {
    headers['Authorization'] = `Bearer ${state.token}`;
  }
  const res = await fetch(path, { ...options, headers });
  if (res.status === 204) return null;

  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    if (res.status === 401 && state.token) {
      logout();
    }
    const msg = data.details?.length ? data.details.join(', ') : (data.message || 'Request failed');
    throw new Error(msg);
  }
  return data;
}

function fillDemo(email, password) {
  switchAuthTab('login');
  document.getElementById('loginEmail').value = email;
  document.getElementById('loginPassword').value = password;
}

function switchAuthTab(tab) {
  const isLogin = tab === 'login';
  document.getElementById('loginForm').classList.toggle('d-none', !isLogin);
  document.getElementById('registerForm').classList.toggle('d-none', isLogin);
  document.getElementById('loginTabBtn').classList.toggle('active', isLogin);
  document.getElementById('registerTabBtn').classList.toggle('active', !isLogin);
}

async function handleLogin(e) {
  e.preventDefault();
  try {
    const res = await api('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({
        email: document.getElementById('loginEmail').value,
        password: document.getElementById('loginPassword').value
      })
    });
    saveAuth(res);
    enterApp();
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function handleRegister(e) {
  e.preventDefault();
  try {
    const res = await api('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify({
        fullName: document.getElementById('regName').value,
        email: document.getElementById('regEmail').value,
        phone: document.getElementById('regPhone').value,
        address: document.getElementById('regAddress').value,
        password: document.getElementById('regPassword').value
      })
    });
    saveAuth(res);
    showToast('Welcome to BankCore! Your savings account is ready.');
    enterApp();
  } catch (err) {
    showToast(err.message, 'error');
  }
}

function saveAuth(res) {
  state.token = res.token;
  state.user = { email: res.email, fullName: res.fullName, role: res.role };
  localStorage.setItem('bankcore_token', state.token);
  localStorage.setItem('bankcore_user', JSON.stringify(state.user));
}

function logout() {
  state.token = null;
  state.user = null;
  localStorage.removeItem('bankcore_token');
  localStorage.removeItem('bankcore_user');
  document.getElementById('appView').classList.add('d-none');
  document.getElementById('authView').classList.remove('d-none');
}

function enterApp() {
  document.getElementById('authView').classList.add('d-none');
  document.getElementById('appView').classList.remove('d-none');
  document.getElementById('sidebarUserName').textContent = state.user.fullName;
  document.getElementById('sidebarUserRole').textContent = state.user.role;

  const isAdmin = state.user.role === 'ADMIN';
  document.getElementById('customerNav').classList.toggle('d-none', isAdmin);
  document.getElementById('adminNav').classList.toggle('d-none', !isAdmin);

  showSection(isAdmin ? 'adminDashboard' : 'dashboard');
}

function toggleSidebar() {
  document.getElementById('sidebar').classList.toggle('open');
}

function showSection(sectionId, btnEl) {
  document.querySelectorAll('.app-section').forEach(s => s.classList.add('d-none'));
  document.getElementById(`sec-${sectionId}`).classList.remove('d-none');
  document.getElementById('pageTitle').textContent = SECTION_TITLES[sectionId] || 'BankCore';

  document.querySelectorAll('.sidebar .nav-link').forEach(b => b.classList.remove('active'));
  const targetBtn = btnEl || document.querySelector(`.sidebar .nav-link[data-section="${sectionId}"]`);
  if (targetBtn) targetBtn.classList.add('active');

  document.getElementById('sidebar').classList.remove('open');

  if (sectionId === 'dashboard') loadDashboard();
  if (sectionId === 'accounts') loadAccounts();
  if (sectionId === 'operations') loadAccounts();
  if (sectionId === 'transactions') loadTransactions();
  if (sectionId === 'beneficiaries') loadBeneficiaries();
  if (sectionId === 'profile') loadProfile();
  if (sectionId === 'adminDashboard') loadAdminDashboard();
  if (sectionId === 'adminCustomers') loadAdminCustomers();
  if (sectionId === 'adminTransactions') loadAdminTransactions();
  if (sectionId === 'adminAudit') loadAdminAudit();
}

async function loadDashboard() {
  try {
    const d = await api('/api/dashboard');
    state.accounts = d.accounts;
    populateAccountSelects();

    document.getElementById('dashWelcomeName').textContent = d.fullName;
    document.getElementById('dashTotalBalance').textContent = formatCurrency(d.totalBalance);
    document.getElementById('dashPrimaryAcc').textContent = d.accounts[0]?.accountNumber || 'None';
    document.getElementById('dashMonthlyIncome').textContent = formatCurrency(d.monthlyIncome);
    document.getElementById('dashMonthlyExpense').textContent = formatCurrency(d.monthlyExpense);

    const tbody = document.getElementById('dashRecentTxBody');
    tbody.innerHTML = d.recentTransactions.length
      ? d.recentTransactions.map(tx => `
          <tr>
            <td class="font-monospace">${escapeHtml(tx.referenceId)}</td>
            <td>${txBadge(tx.transactionType)}</td>
            <td class="fw-semibold">${formatCurrency(tx.amount)}</td>
            <td>${formatCurrency(tx.balanceAfter)}</td>
          </tr>`).join('')
      : '<tr><td colspan="4" class="text-center text-muted py-3">No transactions yet</td></tr>';

    renderChart(Number(d.monthlyIncome), Number(d.monthlyExpense));
  } catch (err) {
    showToast(err.message, 'error');
  }
}

function renderChart(income, expense) {
  const ctx = document.getElementById('incomeExpenseChart');
  if (state.chart) state.chart.destroy();
  state.chart = new Chart(ctx, {
    type: 'doughnut',
    data: {
      labels: ['Income (₹)', 'Expense (₹)'],
      datasets: [{
        data: [income || 0.01, expense || 0],
        backgroundColor: ['#198754', '#dc3545'],
        borderWidth: 0
      }]
    },
    options: {
      responsive: true,
      plugins: { legend: { position: 'bottom' } }
    }
  });
}

async function loadAccounts() {
  try {
    state.accounts = await api('/api/accounts');
    populateAccountSelects();
    const container = document.getElementById('accountsListContainer');
    container.innerHTML = state.accounts.length
      ? state.accounts.map(a => `
          <div class="d-flex justify-content-between align-items-center p-3 border rounded-3 mb-2">
            <div>
              <div class="fw-bold font-monospace text-navy">${escapeHtml(a.accountNumber)}</div>
              <div class="small text-muted">${a.accountType} · Created ${new Date(a.createdAt).toLocaleDateString()}</div>
            </div>
            <div class="text-end">
              <div class="fs-5 fw-bold text-navy">${formatCurrency(a.balance)}</div>
              <span class="badge ${a.status === 'ACTIVE' ? 'bg-success-subtle text-success' : 'bg-secondary'}">${a.status}</span>
            </div>
          </div>`).join('')
      : '<p class="text-muted mb-0">No accounts found.</p>';
  } catch (err) {
    showToast(err.message, 'error');
  }
}

function populateAccountSelects() {
  const options = state.accounts
    .filter(a => a.status === 'ACTIVE')
    .map(a => `<option value="${a.accountNumber}">${a.accountNumber} (${formatCurrency(a.balance)})</option>`)
    .join('');
  document.querySelectorAll('.account-select').forEach(sel => { sel.innerHTML = options; });
}

async function handleCreateAccount(e) {
  e.preventDefault();
  try {
    const initialDeposit = parseFloat(document.getElementById('newAccDeposit').value || '0');
    const acc = await api('/api/accounts', {
      method: 'POST',
      body: JSON.stringify({ initialDeposit })
    });
    showToast(`Created Savings Account ${acc.accountNumber}`);
    loadAccounts();
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function handleDeposit(e) {
  e.preventDefault();
  try {
    const tx = await api('/api/transactions/deposit', {
      method: 'POST',
      body: JSON.stringify({
        accountNumber: document.getElementById('depAccount').value,
        amount: parseFloat(document.getElementById('depAmount').value),
        description: document.getElementById('depDesc').value
      })
    });
    showToast(`Deposit successful! Ref: ${tx.referenceId}`);
    e.target.reset();
    loadAccounts();
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function handleWithdraw(e) {
  e.preventDefault();
  try {
    const tx = await api('/api/transactions/withdraw', {
      method: 'POST',
      body: JSON.stringify({
        accountNumber: document.getElementById('witAccount').value,
        amount: parseFloat(document.getElementById('witAmount').value),
        description: document.getElementById('witDesc').value
      })
    });
    showToast(`Withdrawal successful! Ref: ${tx.referenceId}`);
    e.target.reset();
    loadAccounts();
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function handleTransfer(e) {
  e.preventDefault();
  try {
    const res = await api('/api/transactions/transfer', {
      method: 'POST',
      body: JSON.stringify({
        fromAccountNumber: document.getElementById('trFromAccount').value,
        toAccountNumber: document.getElementById('trToAccount').value,
        amount: parseFloat(document.getElementById('trAmount').value),
        description: document.getElementById('trDesc').value
      })
    });
    showToast(`Transfer complete! Ref: ${res.debitTransaction.referenceId}`);
    e.target.reset();
    loadAccounts();
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function loadTransactions() {
  try {
    const params = new URLSearchParams();
    const ref = document.getElementById('txFilterRef').value.trim();
    const type = document.getElementById('txFilterType').value;
    const from = document.getElementById('txFilterFrom').value;
    const to = document.getElementById('txFilterTo').value;
    if (ref) params.set('referenceId', ref);
    if (type) params.set('type', type);
    if (from) params.set('fromDate', from);
    if (to) params.set('toDate', to);

    const list = await api(`/api/transactions?${params.toString()}`);
    document.getElementById('txHistoryBody').innerHTML = list.length
      ? list.map(tx => `
          <tr>
            <td class="font-monospace">${escapeHtml(tx.referenceId)}</td>
            <td class="font-monospace">${escapeHtml(tx.accountNumber)}</td>
            <td>${txBadge(tx.transactionType)}</td>
            <td class="font-monospace">${escapeHtml(tx.counterpartyAccountNumber || '—')}</td>
            <td class="fw-semibold">${formatCurrency(tx.amount)}</td>
            <td>${formatCurrency(tx.balanceAfter)}</td>
            <td><span class="badge bg-success-subtle text-success">${tx.status}</span></td>
            <td>${new Date(tx.createdAt).toLocaleString()}</td>
          </tr>`).join('')
      : '<tr><td colspan="8" class="text-center text-muted py-4">No matching transactions</td></tr>';
  } catch (err) {
    showToast(err.message, 'error');
  }
}

function resetTxFilters() {
  document.getElementById('txFilterRef').value = '';
  document.getElementById('txFilterType').value = '';
  document.getElementById('txFilterFrom').value = '';
  document.getElementById('txFilterTo').value = '';
  loadTransactions();
}

async function loadBeneficiaries() {
  try {
    const list = await api('/api/beneficiaries');
    document.getElementById('beneficiariesBody').innerHTML = list.length
      ? list.map(b => `
          <tr>
            <td class="fw-semibold">${escapeHtml(b.nickname)}</td>
            <td class="font-monospace">${escapeHtml(b.accountNumber)}</td>
            <td>${escapeHtml(b.bankName)}</td>
            <td class="text-end">
              <button class="btn btn-sm btn-outline-primary me-1" onclick="quickTransfer('${escapeHtml(b.accountNumber)}')">Send</button>
              <button class="btn btn-sm btn-outline-danger" onclick="deleteBeneficiary(${b.id})"><i class="bi bi-trash"></i></button>
            </td>
          </tr>`).join('')
      : '<tr><td colspan="4" class="text-center text-muted py-3">No saved beneficiaries</td></tr>';
  } catch (err) {
    showToast(err.message, 'error');
  }
}

function quickTransfer(accountNumber) {
  showSection('operations');
  document.getElementById('trToAccount').value = accountNumber;
}

async function handleAddBeneficiary(e) {
  e.preventDefault();
  try {
    await api('/api/beneficiaries', {
      method: 'POST',
      body: JSON.stringify({
        nickname: document.getElementById('benNickname').value,
        accountNumber: document.getElementById('benAccount').value
      })
    });
    showToast('Beneficiary saved');
    e.target.reset();
    loadBeneficiaries();
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function deleteBeneficiary(id) {
  try {
    await api(`/api/beneficiaries/${id}`, { method: 'DELETE' });
    showToast('Beneficiary removed');
    loadBeneficiaries();
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function loadProfile() {
  try {
    const p = await api('/api/customer/profile');
    document.getElementById('profEmail').value = p.email;
    document.getElementById('profName').value = p.fullName;
    document.getElementById('profPhone').value = p.phone;
    document.getElementById('profAddress').value = p.address || '';
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function handleUpdateProfile(e) {
  e.preventDefault();
  try {
    const p = await api('/api/customer/profile', {
      method: 'PUT',
      body: JSON.stringify({
        fullName: document.getElementById('profName').value,
        phone: document.getElementById('profPhone').value,
        address: document.getElementById('profAddress').value
      })
    });
    state.user.fullName = p.fullName;
    localStorage.setItem('bankcore_user', JSON.stringify(state.user));
    document.getElementById('sidebarUserName').textContent = p.fullName;
    showToast('Profile updated');
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function loadAdminDashboard() {
  try {
    const d = await api('/api/admin/dashboard');
    document.getElementById('admTotalCustomers').textContent = d.totalCustomers;
    document.getElementById('admTotalAccounts').textContent = d.totalAccounts;
    document.getElementById('admTotalDeposits').textContent = formatCurrency(d.totalBankDeposits);
    document.getElementById('admTotalVolume').textContent = formatCurrency(d.totalTransactionVolume);
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function loadAdminCustomers() {
  try {
    const q = document.getElementById('admCustomerSearch').value.trim();
    const list = await api(`/api/admin/customers${q ? `?query=${encodeURIComponent(q)}` : ''}`);
    document.getElementById('admCustomersContainer').innerHTML = list.length
      ? list.map(c => `
          <div class="border rounded-3 p-3 mb-3">
            <div class="d-flex justify-content-between flex-wrap mb-2">
              <div>
                <strong>${escapeHtml(c.fullName)}</strong> · <span class="text-muted small">${escapeHtml(c.email)}</span>
              </div>
              <div class="small text-muted">${escapeHtml(c.phone)}</div>
            </div>
            ${c.accounts.map(a => `
              <div class="d-flex justify-content-between align-items-center bg-light p-2 rounded-2 mb-1 small">
                <span class="font-monospace">${escapeHtml(a.accountNumber)} — <strong>${formatCurrency(a.balance)}</strong></span>
                <div class="d-flex align-items-center gap-2">
                  <span class="badge ${a.status === 'ACTIVE' ? 'bg-success' : 'bg-secondary'}">${a.status}</span>
                  <button class="btn btn-sm ${a.status === 'ACTIVE' ? 'btn-outline-danger' : 'btn-outline-success'}"
                          onclick="toggleAccountStatus(${a.id}, '${a.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'}')">
                    ${a.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                  </button>
                </div>
              </div>`).join('')}
          </div>`).join('')
      : '<p class="text-muted mb-0">No customers found.</p>';
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function toggleAccountStatus(accountId, status) {
  try {
    await api(`/api/admin/accounts/${accountId}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status })
    });
    showToast(`Account status updated to ${status}`);
    loadAdminCustomers();
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function loadAdminTransactions() {
  try {
    const list = await api('/api/admin/transactions');
    document.getElementById('admTxBody').innerHTML = list.map(tx => `
      <tr>
        <td class="font-monospace">${escapeHtml(tx.referenceId)}</td>
        <td class="font-monospace">${escapeHtml(tx.accountNumber)}</td>
        <td>${txBadge(tx.transactionType)}</td>
        <td class="font-monospace">${escapeHtml(tx.counterpartyAccountNumber || '—')}</td>
        <td class="fw-semibold">${formatCurrency(tx.amount)}</td>
        <td>${formatCurrency(tx.balanceAfter)}</td>
        <td>${new Date(tx.createdAt).toLocaleString()}</td>
      </tr>`).join('');
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function loadAdminAudit() {
  try {
    const list = await api('/api/admin/audit-logs');
    document.getElementById('admAuditBody').innerHTML = list.map(a => `
      <tr>
        <td>${new Date(a.createdAt).toLocaleString()}</td>
        <td>${escapeHtml(a.userEmail)}</td>
        <td><span class="badge bg-info-subtle text-info-emphasis">${escapeHtml(a.action)}</span></td>
        <td>${escapeHtml(a.entityType)} #${escapeHtml(a.entityId || '')}</td>
        <td>${escapeHtml(a.details || '')}</td>
      </tr>`).join('');
  } catch (err) {
    showToast(err.message, 'error');
  }
}

function txBadge(type) {
  const colors = {
    DEPOSIT: 'bg-success-subtle text-success',
    TRANSFER_IN: 'bg-info-subtle text-info-emphasis',
    WITHDRAWAL: 'bg-warning-subtle text-warning-emphasis',
    TRANSFER_OUT: 'bg-danger-subtle text-danger'
  };
  return `<span class="badge ${colors[type] || 'bg-secondary'}">${type}</span>`;
}

function formatCurrency(val) {
  return '₹' + Number(val || 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function escapeHtml(str) {
  return String(str ?? '').replace(/[&<>"']/g, s => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  }[s]));
}

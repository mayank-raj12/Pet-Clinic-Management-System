/* Pet Clinic Management System - interactive browser UI */

const state = {
  user: null,
  owners: [],
  pets: [],
  appointments: [],
  treatments: [],
  petTypeFilter: 'ALL',
  apptStatusFilter: 'ALL',
  logCount: 0,
  pendingDelete: null
};

const STORE_ACTIONS = {
  registerOwner: { title: 'Owner stored!', duration: 4000 },
  registerPet: { title: 'Pet stored!', duration: 4500 },
  bookAppointment: { title: 'Appointment stored!', duration: 4200 },
  updateAppointment: { title: 'Status updated & stored!', duration: 3800 },
  recordTreatment: { title: 'Treatment stored!', duration: 4200 },
  addVaccination: { title: 'Vaccination stored!', duration: 4000 }
};

const ICONS = {
  success: '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 9 17l-5-5"/></svg>',
  error: '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="m15 9-6 6M9 9l6 6"/></svg>',
  info: '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="M12 16v-4M12 8h.01"/></svg>'
};

const output = document.getElementById('output');
const toastContainer = document.getElementById('toast-container');
const serverBanner = document.getElementById('server-banner');
const authScreen = document.getElementById('auth-screen');
const appShell = document.getElementById('app-shell');
const authError = document.getElementById('auth-error');
const authServerNote = document.getElementById('auth-server-note');
const deleteModal = document.getElementById('delete-modal');
const deleteModalError = document.getElementById('delete-modal-error');
const deletePasswordInput = document.getElementById('delete-password-input');
const userMenuBtn = document.getElementById('user-menu-btn');
const userMenuDropdown = document.getElementById('user-menu-dropdown');
const nameModal = document.getElementById('name-modal');
const nameModalError = document.getElementById('name-modal-error');
const newDisplayNameInput = document.getElementById('new-display-name');

const THEME_LABELS = {
  ocean: 'Ocean Teal',
  plum: 'Royal Plum',
  forest: 'Forest Sage',
  dark: 'Midnight Dark'
};

// ------------------------------------------------------------------ Utilities
function escapeHtml(value) {
  return String(value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function localDateISO(date) {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return y + '-' + m + '-' + d;
}

function formatTimeNow() {
  return new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' });
}

// ---------------------------------------------------------------- Toast popup
function showToast(type, title, message, durationMs) {
  const ms = durationMs || (type === 'error' ? 5200 : 3800);
  const toast = document.createElement('div');
  toast.className = 'toast toast-' + type;
  toast.setAttribute('role', type === 'error' ? 'alert' : 'status');

  const iconEl = document.createElement('div');
  iconEl.className = 'toast-icon';
  iconEl.innerHTML = ICONS[type] || ICONS.info;

  const bodyEl = document.createElement('div');
  bodyEl.className = 'toast-body';
  const titleEl = document.createElement('p');
  titleEl.className = 'toast-title';
  titleEl.textContent = title;
  const msgEl = document.createElement('p');
  msgEl.className = 'toast-msg';
  msgEl.textContent = message;
  bodyEl.appendChild(titleEl);
  if (message) bodyEl.appendChild(msgEl);

  const closeBtn = document.createElement('button');
  closeBtn.type = 'button';
  closeBtn.className = 'toast-close';
  closeBtn.setAttribute('aria-label', 'Dismiss notification');
  closeBtn.textContent = '×';

  const progress = document.createElement('div');
  progress.className = 'toast-progress';
  progress.style.animationDuration = ms + 'ms';

  toast.appendChild(iconEl);
  toast.appendChild(bodyEl);
  toast.appendChild(closeBtn);
  toast.appendChild(progress);
  toastContainer.appendChild(toast);

  // Limit stacked toasts to 4 so screen stays uncluttered
  while (toastContainer.children.length > 4) {
    toastContainer.removeChild(toastContainer.firstChild);
  }

  let closed = false;
  function dismiss() {
    if (closed) return;
    closed = true;
    toast.classList.add('hiding');
    setTimeout(function () {
      if (toast.parentNode) toast.parentNode.removeChild(toast);
    }, 240);
  }

  closeBtn.addEventListener('click', dismiss);
  progress.addEventListener('animationend', dismiss);
}

document.addEventListener('keydown', function (event) {
  if (event.key === 'Escape') {
    if (!nameModal.hidden) {
      closeNameModal();
      return;
    }
    if (!deleteModal.hidden) {
      closeDeleteModal();
      return;
    }
    if (!userMenuDropdown.hidden) {
      closeUserMenu();
      return;
    }
    toastContainer.querySelectorAll('.toast').forEach(function (t) {
      t.classList.add('hiding');
      setTimeout(function () { if (t.parentNode) t.parentNode.removeChild(t); }, 200);
    });
  }
});

// ------------------------------------------------------ User dropdown & theme
function toggleUserMenu(forceOpen) {
  const open = typeof forceOpen === 'boolean' ? forceOpen : userMenuDropdown.hidden;
  userMenuDropdown.hidden = !open;
  userMenuBtn.setAttribute('aria-expanded', String(open));
}

function closeUserMenu() {
  toggleUserMenu(false);
}

userMenuBtn.addEventListener('click', function (event) {
  event.stopPropagation();
  toggleUserMenu();
});

document.addEventListener('click', function (event) {
  if (!userMenuDropdown.hidden && !event.target.closest('#user-menu')) {
    closeUserMenu();
  }
});

function applyUserIdentity(user) {
  state.user = user;
  const initials = user.displayName.split(/\s+/).map(function (w) { return w[0] || ''; }).join('').slice(0, 2).toUpperCase() || 'U';
  document.getElementById('user-avatar').textContent = initials;
  document.getElementById('user-display').textContent = user.displayName;
  document.getElementById('user-id-label').textContent = '@' + user.userId;
  document.getElementById('menu-user-display').textContent = user.displayName;
  document.getElementById('menu-user-id').textContent = '@' + user.userId;
  updateHeroGreeting();
}

function applyTheme(themeId, notify) {
  const valid = THEME_LABELS[themeId] ? themeId : 'ocean';
  if (valid === 'ocean') {
    document.documentElement.removeAttribute('data-theme');
  } else {
    document.documentElement.setAttribute('data-theme', valid);
  }
  document.querySelectorAll('[data-theme-choice]').forEach(function (btn) {
    btn.classList.toggle('active', btn.dataset.themeChoice === valid);
  });
  try {
    localStorage.setItem('petclinic-theme', valid);
  } catch (err) {
    // Ignore storage errors in private mode
  }
  if (notify) {
    showToast('info', 'Theme updated', 'Switched to ' + THEME_LABELS[valid] + ' theme.', 2600);
  }
}

document.querySelectorAll('[data-theme-choice]').forEach(function (btn) {
  btn.addEventListener('click', function () {
    applyTheme(btn.dataset.themeChoice, true);
  });
});

// -------------------------------------------------- Change display name modal
function openNameModal() {
  closeUserMenu();
  nameModalError.hidden = true;
  nameModalError.textContent = '';
  newDisplayNameInput.value = state.user ? state.user.displayName : '';
  nameModal.hidden = false;
  setTimeout(function () { newDisplayNameInput.focus(); newDisplayNameInput.select(); }, 20);
}

function closeNameModal() {
  nameModal.hidden = true;
  nameModalError.hidden = true;
}

document.getElementById('menu-edit-name').addEventListener('click', openNameModal);
document.getElementById('name-cancel-btn').addEventListener('click', closeNameModal);
nameModal.addEventListener('click', function (event) {
  if (event.target === nameModal) closeNameModal();
});

document.getElementById('name-change-form').addEventListener('submit', async function (event) {
  event.preventDefault();
  const desired = newDisplayNameInput.value.trim();
  if (!desired) {
    nameModalError.textContent = 'Display name cannot be empty.';
    nameModalError.hidden = false;
    newDisplayNameInput.focus();
    return;
  }
  const saveBtn = document.getElementById('name-save-btn');
  saveBtn.disabled = true;
  nameModalError.hidden = true;
  try {
    const res = await callApi('updateDisplayName', { displayName: desired });
    if (res.status === 401) {
      closeNameModal();
      leaveApp('Session expired. Please log in again.');
      return;
    }
    if (!res.ok) {
      nameModalError.textContent = res.text;
      nameModalError.hidden = false;
      return;
    }
    const updated = parseUserPayload(res.text);
    applyUserIdentity(updated);
    closeNameModal();
    showToast('success', 'Display name updated!', 'Now showing as ' + updated.displayName + '.', 3500);
    logEntry('Display name updated to: ' + updated.displayName, 'stored');
  } catch (err) {
    nameModalError.textContent = 'Cannot reach the Java server. Is PetClinicWeb running?';
    nameModalError.hidden = false;
  } finally {
    saveBtn.disabled = false;
  }
});

// ------------------------------------------------------------ Password toggles
document.addEventListener('click', function (event) {
  const btn = event.target.closest('.pw-toggle');
  if (!btn) return;
  const input = btn.parentElement.querySelector('input');
  if (!input) return;
  const show = input.type === 'password';
  input.type = show ? 'text' : 'password';
  btn.textContent = show ? 'Hide' : 'Show';
  btn.setAttribute('aria-label', show ? 'Hide password' : 'Show password');
});

// Prevent selecting, copying, cutting, dragging, or pasting in password fields
let lastPwPasteToastAt = 0;
function notifyPasswordPasteBlocked() {
  const now = Date.now();
  if (now - lastPwPasteToastAt < 1800) return;
  lastPwPasteToastAt = now;
  showToast('info', 'Paste disabled', 'Please type your password manually.', 2400);
}

document.querySelectorAll('.pw-wrap input').forEach(function (input) {
  input.addEventListener('paste', function (event) {
    event.preventDefault();
    notifyPasswordPasteBlocked();
  });
  ['copy', 'cut', 'drop', 'dragstart', 'contextmenu', 'selectstart'].forEach(function (evtName) {
    input.addEventListener(evtName, function (event) {
      event.preventDefault();
    });
  });
  input.addEventListener('select', function () {
    try {
      const end = input.value.length;
      input.setSelectionRange(end, end);
    } catch (err) {
      // Ignore if input type doesn't support selectionRange
    }
  });
  input.addEventListener('keydown', function (event) {
    const key = event.key.toLowerCase();
    const isMod = event.ctrlKey || event.metaKey;
    if (isMod && (key === 'v' || key === 'c' || key === 'x' || key === 'a')) {
      event.preventDefault();
      if (key === 'v') notifyPasswordPasteBlocked();
    } else if (event.shiftKey && event.key === 'Insert') {
      event.preventDefault();
      notifyPasswordPasteBlocked();
    }
  });
});

// -------------------------------------------------------- Auth screen helpers
function setAuthMode(mode) {
  const isLogin = mode === 'login';
  document.querySelectorAll('.auth-tab').forEach(function (t) {
    const active = t.dataset.authMode === mode;
    t.classList.toggle('active', active);
    t.setAttribute('aria-selected', String(active));
  });
  document.getElementById('login-form').hidden = !isLogin;
  document.getElementById('signup-form').hidden = isLogin;
  authError.hidden = true;
  authError.textContent = '';
}

function showAuthError(msg) {
  authError.textContent = msg;
  authError.hidden = false;
}

function parseUserPayload(text) {
  const idx = text.indexOf('|');
  if (idx === -1) return { userId: text.trim(), displayName: text.trim() };
  return { userId: text.slice(0, idx), displayName: text.slice(idx + 1) };
}

function resetWorkspaceState() {
  state.owners = [];
  state.pets = [];
  state.appointments = [];
  state.treatments = [];
  state.logCount = 0;
  document.getElementById('log-count').textContent = '0';
  output.innerHTML = '<div class="log-empty">Actions and server responses will be recorded here.</div>';
  document.getElementById('search-pet-result').hidden = true;
  document.getElementById('bill-receipt').hidden = true;
  document.getElementById('owner-total-result').hidden = true;
  document.getElementById('filter-owners').value = '';
  document.getElementById('filter-pets').value = '';
  document.querySelectorAll('#app-shell form[data-action]').forEach(function (f) { f.reset(); });
  const tomorrow = new Date();
  tomorrow.setDate(tomorrow.getDate() + 1);
  document.getElementById('date').value = localDateISO(tomorrow);
  updateFeePreview();
  renderAll();
}

function enterApp(user) {
  applyUserIdentity(user);
  closeUserMenu();

  authScreen.hidden = true;
  appShell.hidden = false;
  switchTab('dashboard');
  renderDoctorsSnapshot();
  refreshAllData();
}

function leaveApp(message) {
  state.user = null;
  closeUserMenu();
  closeNameModal();
  closeDeleteModal();
  resetWorkspaceState();
  appShell.hidden = true;
  authScreen.hidden = false;
  document.getElementById('login-form').reset();
  document.getElementById('signup-form').reset();
  setAuthMode('login');
  if (message) showToast('info', 'Signed out', message, 3000);
}

document.querySelectorAll('[data-auth-mode]').forEach(function (btn) {
  btn.addEventListener('click', function () {
    setAuthMode(btn.dataset.authMode);
  });
});

document.getElementById('login-form').addEventListener('submit', async function (event) {
  event.preventDefault();
  authError.hidden = true;
  const form = event.currentTarget;
  const submitBtn = form.querySelector('button[type="submit"]');
  submitBtn.disabled = true;
  try {
    const res = await fetch('/api/login', {
      method: 'POST',
      body: new URLSearchParams(new FormData(form))
    });
    const text = await res.text();
    authServerNote.hidden = true;
    if (!res.ok) {
      showAuthError(text);
      return;
    }
    const user = parseUserPayload(text);
    form.reset();
    resetWorkspaceState();
    enterApp(user);
    showToast('success', 'Welcome back, ' + user.displayName + '!', 'Your private clinic workspace is loaded.', 3600);
  } catch (err) {
    authServerNote.hidden = false;
    showAuthError('Cannot reach the Java server. Start java PetClinicWeb first.');
  } finally {
    submitBtn.disabled = false;
  }
});

document.getElementById('signup-form').addEventListener('submit', async function (event) {
  event.preventDefault();
  authError.hidden = true;
  const form = event.currentTarget;
  const submitBtn = form.querySelector('button[type="submit"]');
  submitBtn.disabled = true;
  try {
    const res = await fetch('/api/signup', {
      method: 'POST',
      body: new URLSearchParams(new FormData(form))
    });
    const text = await res.text();
    authServerNote.hidden = true;
    if (!res.ok) {
      showAuthError(text);
      return;
    }
    const user = parseUserPayload(text);
    form.reset();
    resetWorkspaceState();
    enterApp(user);
    showToast('success', 'Account created!', 'Welcome ' + user.displayName + '! Your password protects all deletions.', 4200);
  } catch (err) {
    authServerNote.hidden = false;
    showAuthError('Cannot reach the Java server. Start java PetClinicWeb first.');
  } finally {
    submitBtn.disabled = false;
  }
});

document.getElementById('logout-btn').addEventListener('click', async function () {
  try {
    await fetch('/api/logout', { method: 'POST' });
  } catch (err) {
    // Still return to login screen locally
  }
  leaveApp('You have been logged out safely.');
});

// ------------------------------------------------------ Delete confirm modal
function openDeleteModal(config) {
  state.pendingDelete = config;
  document.getElementById('delete-modal-title').textContent = config.title;
  document.getElementById('delete-modal-desc').textContent = config.description;
  document.getElementById('delete-submit-btn').textContent = config.confirmLabel || 'Delete Permanently';
  deleteModalError.hidden = true;
  deleteModalError.textContent = '';
  deletePasswordInput.value = '';
  deletePasswordInput.type = 'password';
  const toggle = deleteModal.querySelector('.pw-toggle');
  if (toggle) toggle.textContent = 'Show';
  deleteModal.hidden = false;
  setTimeout(function () { deletePasswordInput.focus(); }, 20);
}

function closeDeleteModal() {
  state.pendingDelete = null;
  deleteModal.hidden = true;
  deletePasswordInput.value = '';
  deleteModalError.hidden = true;
}

document.getElementById('delete-cancel-btn').addEventListener('click', closeDeleteModal);
deleteModal.addEventListener('click', function (event) {
  if (event.target === deleteModal) closeDeleteModal();
});

document.getElementById('delete-confirm-form').addEventListener('submit', async function (event) {
  event.preventDefault();
  if (!state.pendingDelete) return;
  const password = deletePasswordInput.value;
  if (!password) {
    deleteModalError.textContent = 'Please enter your account password to confirm deletion.';
    deleteModalError.hidden = false;
    deletePasswordInput.focus();
    return;
  }

  const submitBtn = document.getElementById('delete-submit-btn');
  submitBtn.disabled = true;
  deleteModalError.hidden = true;

  try {
    const payload = Object.assign({}, state.pendingDelete.params || {}, { password: password });
    const res = await callApi(state.pendingDelete.action, payload);
    if (res.status === 401) {
      closeDeleteModal();
      leaveApp('Session expired. Please log in again.');
      return;
    }
    if (!res.ok) {
      deleteModalError.textContent = res.text;
      deleteModalError.hidden = false;
      deletePasswordInput.select();
      return;
    }

    const doneMsg = res.text;
    const actionName = state.pendingDelete.action;
    closeDeleteModal();
    showToast('success', 'Deleted successfully!', doneMsg, 4200);
    logEntry(doneMsg, 'stored');
    if (actionName === 'clearBilling' || actionName === 'clearAll' || actionName === 'clearOwners') {
      document.getElementById('bill-receipt').hidden = true;
      document.getElementById('owner-total-result').hidden = true;
    }
    if (actionName === 'clearPets' || actionName === 'clearOwners' || actionName === 'clearAll') {
      document.getElementById('search-pet-result').hidden = true;
    }
    await refreshAllData();
  } catch (err) {
    deleteModalError.textContent = 'Cannot reach the Java server. Is PetClinicWeb running?';
    deleteModalError.hidden = false;
  } finally {
    submitBtn.disabled = false;
  }
});

// --------------------------------------------------------------- Activity log
function logEntry(text, kind) {
  const empty = output.querySelector('.log-empty');
  if (empty) empty.remove();

  state.logCount += 1;
  document.getElementById('log-count').textContent = state.logCount;

  const row = document.createElement('div');
  row.className = 'log-entry ' + kind;

  const time = document.createElement('span');
  time.className = 'log-time';
  time.textContent = formatTimeNow();

  const tag = document.createElement('span');
  tag.className = 'log-tag log-tag-' + kind;
  tag.textContent = kind === 'stored' ? 'STORED' : kind === 'error' ? 'ERROR' : 'INFO';

  const msg = document.createElement('span');
  msg.className = 'log-text';
  msg.textContent = text;

  row.appendChild(time);
  row.appendChild(tag);
  row.appendChild(msg);
  output.appendChild(row);
  output.scrollTop = output.scrollHeight;
}

// --------------------------------------------------------------- Navigation
function switchTab(tabId) {
  document.querySelectorAll('.tab-btn').forEach(function (b) {
    b.classList.toggle('active', b.dataset.tab === tabId);
  });
  document.querySelectorAll('.tab').forEach(function (t) {
    t.classList.toggle('active', t.id === tabId);
  });
}

document.querySelectorAll('.tab-btn').forEach(function (btn) {
  btn.addEventListener('click', function () {
    switchTab(btn.dataset.tab);
  });
});

document.querySelectorAll('[data-jump]').forEach(function (btn) {
  btn.addEventListener('click', function () {
    switchTab(btn.dataset.jump);
  });
});

function prefillAndFocus(formId, fieldName, value, tabId) {
  switchTab(tabId);
  const form = document.getElementById(formId);
  if (!form) return;
  const input = form.querySelector('[name="' + fieldName + '"]');
  if (input) {
    input.value = value;
    input.focus();
  }
  flashCard(form, 'success');
}

// --------------------------------------------------------------- Visual cues
function flashCard(el, kind) {
  if (!el) return;
  const cls = kind === 'error' ? 'flash-error' : 'flash-success';
  el.classList.remove('flash-success', 'flash-error');
  void el.offsetWidth;
  el.classList.add(cls);
  setTimeout(function () { el.classList.remove(cls); }, 950);
}

function setStatValue(id, value) {
  const el = document.getElementById(id);
  if (!el) return;
  if (el.textContent !== String(value)) {
    el.textContent = value;
    el.classList.remove('bump');
    void el.offsetWidth;
    el.classList.add('bump');
  }
}

// --------------------------------------------------------------- API helper
async function callApi(action, params) {
  const body = params ? new URLSearchParams(params) : new URLSearchParams();
  const response = await fetch('/api/' + action, {
    method: 'POST',
    body: body
  });
  const text = await response.text();
  serverBanner.hidden = true;
  return { ok: response.ok, status: response.status, text: text };
}

// ------------------------------------------------------------ Data parsing
function parseOwners(text) {
  if (!text || text.startsWith('No owners')) return [];
  const items = [];
  text.split(/\r?\n/).forEach(function (line) {
    const m = line.match(/^Owner\[ID=(\d+), Name=(.*?), Phone=(\d+), Address=(.*), Pets=(\d+)\]$/);
    if (m) {
      items.push({ id: m[1], name: m[2], phone: m[3], address: m[4], petsCount: Number(m[5]) });
    }
  });
  return items;
}

function parsePets(text) {
  if (!text || text.startsWith('No pets')) return [];
  const items = [];
  text.split(/\r?\n/).forEach(function (line) {
    const m = line.match(/^Pet\[ID=(\d+), Name=(.*), Type=(\w+), Age=([\d.]+), Owner=(.*?), Base Fee=Rs\.([\d.]+)\]$/);
    if (m) {
      items.push({ id: m[1], name: m[2], type: m[3], age: m[4], owner: m[5], baseFee: m[6] });
    }
  });
  return items;
}

function parseAppointments(text) {
  if (!text || text.startsWith('No appointments')) return [];
  const items = [];
  text.split(/\r?\n/).forEach(function (line) {
    const m = line.match(/^Appointment\[ID=(\d+), Pet=(.*?) \(ID (\d+)\), Doctor=(.*?), Date=([\d-]+), Time=([\d:]+), Status=(\w+)\]$/);
    if (m) {
      items.push({
        id: m[1], petName: m[2], petId: m[3],
        doctor: m[4], date: m[5], time: m[6], status: m[7]
      });
    }
  });
  return items;
}

function parseTreatments(text) {
  if (!text || text.startsWith('No treatments')) return [];
  const items = [];
  text.split(/\r?\n/).forEach(function (line) {
    const m = line.match(/^Treatment\[ID=(\d+), Appointment=(\d+), Pet=(.*?), Diagnosis=(.*?), Medicines=(.*), Cost=Rs\.([\d.]+)\]$/);
    if (m) {
      items.push({
        id: m[1], appointmentId: m[2], petName: m[3],
        diagnosis: m[4], medicines: m[5], cost: m[6]
      });
    }
  });
  return items;
}

// -------------------------------------------------------------- Renderers
function updateStatsAndLists() {
  const scheduled = state.appointments.filter(function (a) { return a.status === 'SCHEDULED'; }).length;
  const completed = state.appointments.filter(function (a) { return a.status === 'COMPLETED'; }).length;

  setStatValue('stat-owners', state.owners.length);
  setStatValue('stat-pets', state.pets.length);
  setStatValue('stat-scheduled', scheduled);
  setStatValue('stat-completed', completed);

  document.getElementById('badge-owners').textContent = state.owners.length;
  document.getElementById('badge-pets').textContent = state.pets.length;
  document.getElementById('badge-appointments').textContent = state.appointments.length;

  // Autocomplete datalists
  const ownerList = document.getElementById('owner-id-list');
  ownerList.innerHTML = state.owners.map(function (o) {
    return '<option value="' + escapeHtml(o.id) + '">' + escapeHtml(o.name + ' (' + o.phone + ')') + '</option>';
  }).join('');

  const petList = document.getElementById('pet-id-list');
  petList.innerHTML = state.pets.map(function (p) {
    return '<option value="' + escapeHtml(p.id) + '">' + escapeHtml(p.name + ' · ' + p.type + ' · Owner: ' + p.owner) + '</option>';
  }).join('');

  const apptList = document.getElementById('appointment-id-list');
  apptList.innerHTML = state.appointments.map(function (a) {
    return '<option value="' + escapeHtml(a.id) + '">' + escapeHtml(a.petName + ' · ' + a.date + ' ' + a.time + ' · ' + a.status) + '</option>';
  }).join('');
}

function renderOwners() {
  const wrap = document.getElementById('owners-list');
  const q = document.getElementById('filter-owners').value.trim().toLowerCase();
  const rows = state.owners.filter(function (o) {
    if (!q) return true;
    return o.id.includes(q) || o.name.toLowerCase().includes(q) || o.phone.includes(q) || o.address.toLowerCase().includes(q);
  });

  if (state.owners.length === 0) {
    wrap.innerHTML = '<div class="empty-state">No owners registered yet. Add an owner on the left to get started.</div>';
    return;
  }
  if (rows.length === 0) {
    wrap.innerHTML = '<div class="empty-state">No owners match your filter.</div>';
    return;
  }

  wrap.innerHTML =
    '<table><thead><tr><th>ID</th><th>Name</th><th>Phone</th><th>Address</th><th>Pets</th><th>Actions</th></tr></thead><tbody>' +
    rows.map(function (o) {
      return '<tr>' +
        '<td class="id-cell">#' + escapeHtml(o.id) + '</td>' +
        '<td><strong>' + escapeHtml(o.name) + '</strong></td>' +
        '<td>' + escapeHtml(o.phone) + '</td>' +
        '<td>' + escapeHtml(o.address) + '</td>' +
        '<td>' + o.petsCount + '</td>' +
        '<td><div class="row-actions">' +
          '<button type="button" class="act-btn" data-act="add-pet" data-id="' + escapeHtml(o.id) + '">+ Pet</button>' +
          '<button type="button" class="act-btn" data-act="owner-bill" data-id="' + escapeHtml(o.id) + '">Total</button>' +
          '<button type="button" class="act-btn danger" data-act="delete-owner" data-id="' + escapeHtml(o.id) + '" data-label="' + escapeHtml(o.name) + '">Delete</button>' +
        '</div></td>' +
      '</tr>';
    }).join('') +
    '</tbody></table>';
}

function renderPets() {
  const wrap = document.getElementById('pets-list');
  const q = document.getElementById('filter-pets').value.trim().toLowerCase();
  const rows = state.pets.filter(function (p) {
    if (state.petTypeFilter !== 'ALL' && p.type !== state.petTypeFilter) return false;
    if (!q) return true;
    return p.id.includes(q) || p.name.toLowerCase().includes(q) || p.owner.toLowerCase().includes(q);
  });

  if (state.pets.length === 0) {
    wrap.innerHTML = '<div class="empty-state">No pets registered yet. Register an owner first, then add a pet.</div>';
    return;
  }
  if (rows.length === 0) {
    wrap.innerHTML = '<div class="empty-state">No pets match the selected filter.</div>';
    return;
  }

  wrap.innerHTML =
    '<table><thead><tr><th>ID</th><th>Name</th><th>Type</th><th>Age</th><th>Owner</th><th>Base Fee</th><th>Actions</th></tr></thead><tbody>' +
    rows.map(function (p) {
      const typeCls = 'pill-' + p.type.toLowerCase();
      return '<tr>' +
        '<td class="id-cell">#' + escapeHtml(p.id) + '</td>' +
        '<td><strong>' + escapeHtml(p.name) + '</strong></td>' +
        '<td><span class="pill ' + typeCls + '">' + escapeHtml(p.type) + '</span></td>' +
        '<td>' + escapeHtml(p.age) + ' yrs</td>' +
        '<td>' + escapeHtml(p.owner) + '</td>' +
        '<td>Rs.' + escapeHtml(p.baseFee) + '</td>' +
        '<td><div class="row-actions">' +
          '<button type="button" class="act-btn" data-act="book-pet" data-id="' + escapeHtml(p.id) + '">Book</button>' +
          '<button type="button" class="act-btn" data-act="vaccinate-pet" data-id="' + escapeHtml(p.id) + '">Vaccine</button>' +
          '<button type="button" class="act-btn danger" data-act="delete-pet" data-id="' + escapeHtml(p.id) + '" data-label="' + escapeHtml(p.name) + '">Delete</button>' +
        '</div></td>' +
      '</tr>';
    }).join('') +
    '</tbody></table>';
}

function renderAppointments() {
  const wrap = document.getElementById('appointments-list');
  const rows = state.appointments.filter(function (a) {
    return state.apptStatusFilter === 'ALL' || a.status === state.apptStatusFilter;
  });

  if (state.appointments.length === 0) {
    wrap.innerHTML = '<div class="empty-state">No appointments booked yet. Schedule one using the form on the left.</div>';
    return;
  }
  if (rows.length === 0) {
    wrap.innerHTML = '<div class="empty-state">No appointments match this status filter.</div>';
    return;
  }

  wrap.innerHTML =
    '<table><thead><tr><th>ID</th><th>Pet</th><th>Doctor</th><th>Date &amp; Time</th><th>Status</th><th>Actions</th></tr></thead><tbody>' +
    rows.map(function (a) {
      const statusCls = 'pill-' + a.status.toLowerCase();
      let actions = '';
      if (a.status === 'SCHEDULED') {
        actions += '<button type="button" class="act-btn ok" data-act="complete-appt" data-id="' + escapeHtml(a.id) + '">Complete</button>';
        actions += '<button type="button" class="act-btn" data-act="treat-appt" data-id="' + escapeHtml(a.id) + '">Treatment</button>';
        actions += '<button type="button" class="act-btn danger" data-act="cancel-appt" data-id="' + escapeHtml(a.id) + '">Cancel</button>';
      } else if (a.status === 'COMPLETED') {
        actions += '<button type="button" class="act-btn" data-act="bill-appt" data-id="' + escapeHtml(a.id) + '">Bill</button>';
        actions += '<button type="button" class="act-btn" data-act="treat-appt" data-id="' + escapeHtml(a.id) + '">Treatment</button>';
      }
      actions += '<button type="button" class="act-btn danger" data-act="delete-appt" data-id="' + escapeHtml(a.id) + '" data-label="' + escapeHtml(a.petName) + '">Delete</button>';
      return '<tr>' +
        '<td class="id-cell">#' + escapeHtml(a.id) + '</td>' +
        '<td><strong>' + escapeHtml(a.petName) + '</strong> <span style="color:#64748b;font-size:12px;">(#' + escapeHtml(a.petId) + ')</span></td>' +
        '<td>' + escapeHtml(a.doctor) + '</td>' +
        '<td style="white-space:nowrap;">' + escapeHtml(a.date) + ' · ' + escapeHtml(a.time) + '</td>' +
        '<td><span class="pill ' + statusCls + '">' + escapeHtml(a.status) + '</span></td>' +
        '<td><div class="row-actions">' + actions + '</div></td>' +
      '</tr>';
    }).join('') +
    '</tbody></table>';
}

function renderDashboard() {
  const scheduled = state.appointments.filter(function (a) { return a.status === 'SCHEDULED'; });
  const completed = state.appointments.filter(function (a) { return a.status === 'COMPLETED'; });
  const dogs = state.pets.filter(function (p) { return p.type === 'DOG'; }).length;
  const cats = state.pets.filter(function (p) { return p.type === 'CAT'; }).length;
  const birds = state.pets.filter(function (p) { return p.type === 'BIRD'; }).length;
  const totalPets = state.pets.length;
  const totalRecords = state.owners.length + totalPets + state.appointments.length;

  // Hero stats
  document.getElementById('hero-total-records').textContent =
    totalRecords === 1 ? '1 record' : totalRecords + ' records';

  // KPI cards
  document.getElementById('dash-owners').textContent = state.owners.length;
  document.getElementById('dash-pets').textContent = totalPets;
  document.getElementById('dash-scheduled').textContent = scheduled.length;
  document.getElementById('dash-completed').textContent = completed.length;

  document.getElementById('dash-pet-mix').textContent =
    dogs + (dogs === 1 ? ' dog' : ' dogs') + ' · ' +
    cats + (cats === 1 ? ' cat' : ' cats') + ' · ' +
    birds + (birds === 1 ? ' bird' : ' birds');
  document.getElementById('dash-appts-total').textContent =
    state.appointments.length + ' total appointment' + (state.appointments.length === 1 ? '' : 's');

  // Module card pills
  document.getElementById('mod-owners-pill').textContent =
    state.owners.length + (state.owners.length === 1 ? ' owner' : ' owners');
  document.getElementById('mod-pets-pill').textContent =
    totalPets + (totalPets === 1 ? ' pet' : ' pets');
  document.getElementById('mod-appts-pill').textContent = scheduled.length + ' scheduled';
  document.getElementById('mod-billing-pill').textContent = completed.length + ' completed';

  // Patient mix bar
  document.getElementById('mix-count-dog').textContent = dogs;
  document.getElementById('mix-count-cat').textContent = cats;
  document.getElementById('mix-count-bird').textContent = birds;
  document.getElementById('dash-mix-label').textContent =
    totalPets === 0 ? 'No pets yet' : totalPets + ' registered';
  document.getElementById('mix-bar-dog').style.width = (totalPets ? (dogs / totalPets) * 100 : 0) + '%';
  document.getElementById('mix-bar-cat').style.width = (totalPets ? (cats / totalPets) * 100 : 0) + '%';
  document.getElementById('mix-bar-bird').style.width = (totalPets ? (birds / totalPets) * 100 : 0) + '%';

  // Upcoming scheduled appointments preview (sorted by date + time)
  const upWrap = document.getElementById('dash-upcoming-list');
  const nextUp = scheduled.slice().sort(function (a, b) {
    return (a.date + ' ' + a.time).localeCompare(b.date + ' ' + b.time);
  }).slice(0, 5);

  if (nextUp.length === 0) {
    upWrap.innerHTML = '<div class="empty-state compact">No upcoming appointments yet. Click <strong>Book Appointment</strong> to schedule a visit.</div>';
  } else {
    upWrap.innerHTML = nextUp.map(function (a) {
      return '<div class="upcoming-item">' +
        '<div class="upcoming-main">' +
          '<strong>' + escapeHtml(a.petName) + ' <span style="color:#64748b;font-weight:500;">(#' + escapeHtml(a.petId) + ')</span></strong>' +
          '<span>' + escapeHtml(a.doctor) + ' · Appt #' + escapeHtml(a.id) + '</span>' +
        '</div>' +
        '<div class="upcoming-meta">' +
          '<span>' + escapeHtml(a.date) + ' · ' + escapeHtml(a.time) + '</span>' +
          '<span class="pill pill-scheduled">SCHEDULED</span>' +
        '</div>' +
      '</div>';
    }).join('');
  }
}

function renderDoctorsSnapshot() {
  const wrap = document.getElementById('dash-doctors-list');
  const select = document.getElementById('doctor');
  const opts = Array.from(select.options).filter(function (o) { return o.value !== ''; });
  if (opts.length === 0) {
    wrap.innerHTML = '<div class="empty-state compact">Start <code>java PetClinicWeb</code> to load clinic doctors.</div>';
    return;
  }
  wrap.innerHTML = opts.map(function (o) {
    const clean = o.textContent.replace(/^\d+\s*-\s*/, '').trim();
    const parts = clean.replace(/^Dr\.\s*/i, '').trim().split(/\s+/);
    const initials = parts.map(function (w) { return w[0] || ''; }).join('').slice(0, 2).toUpperCase();
    return '<div class="doctor-row">' +
      '<div class="doc-avatar">' + escapeHtml(initials || 'DR') + '</div>' +
      '<div class="doc-info">' +
        '<strong>' + escapeHtml(clean) + '</strong>' +
        '<span>Doctor ID #' + escapeHtml(o.value) + '</span>' +
      '</div>' +
    '</div>';
  }).join('');
}

function renderTreatments() {
  const wrap = document.getElementById('treatments-list');
  if (state.treatments.length === 0) {
    wrap.innerHTML = '<div class="empty-state compact">No treatments recorded yet. Record one above to see it here.</div>';
    return;
  }
  wrap.innerHTML =
    '<table><thead><tr><th>ID</th><th>Appt</th><th>Pet</th><th>Diagnosis</th><th>Medicines</th><th>Cost</th><th>Actions</th></tr></thead><tbody>' +
    state.treatments.map(function (t) {
      return '<tr>' +
        '<td class="id-cell">#' + escapeHtml(t.id) + '</td>' +
        '<td class="id-cell">#' + escapeHtml(t.appointmentId) + '</td>' +
        '<td><strong>' + escapeHtml(t.petName) + '</strong></td>' +
        '<td>' + escapeHtml(t.diagnosis) + '</td>' +
        '<td>' + escapeHtml(t.medicines) + '</td>' +
        '<td>Rs.' + escapeHtml(t.cost) + '</td>' +
        '<td><div class="row-actions">' +
          '<button type="button" class="act-btn" data-act="bill-appt" data-id="' + escapeHtml(t.appointmentId) + '">Bill</button>' +
          '<button type="button" class="act-btn danger" data-act="delete-treatment" data-id="' + escapeHtml(t.id) + '" data-label="Appt #' + escapeHtml(t.appointmentId) + '">Delete</button>' +
        '</div></td>' +
      '</tr>';
    }).join('') +
    '</tbody></table>';
}

function updateHeroGreeting() {
  const now = new Date();
  const hr = now.getHours();
  const greet = hr < 12 ? 'Good morning' : hr < 17 ? 'Good afternoon' : 'Good evening';
  const nameSuffix = state.user ? ', ' + state.user.displayName + '!' : '!';
  document.getElementById('hero-greeting').textContent = greet + nameSuffix;
  document.getElementById('hero-date').textContent = now.toLocaleDateString(undefined, {
    weekday: 'long', year: 'numeric', month: 'long', day: 'numeric'
  });
}

function renderAll() {
  updateStatsAndLists();
  renderDashboard();
  renderOwners();
  renderPets();
  renderAppointments();
  renderTreatments();
}

async function refreshAllData() {
  if (!state.user) return;
  try {
    const results = await Promise.all([
      callApi('viewOwners'),
      callApi('viewPets'),
      callApi('viewAppointments'),
      callApi('viewTreatments')
    ]);
    if (results.some(function (r) { return r.status === 401; })) {
      leaveApp('Session expired. Please log in again.');
      return;
    }
    if (results[0].ok) state.owners = parseOwners(results[0].text);
    if (results[1].ok) state.pets = parsePets(results[1].text);
    if (results[2].ok) state.appointments = parseAppointments(results[2].text);
    if (results[3].ok) state.treatments = parseTreatments(results[3].text);
    renderAll();
  } catch (err) {
    serverBanner.hidden = false;
  }
}

function renderBillReceipt(text) {
  const el = document.getElementById('bill-receipt');
  const lines = text.split(/\r?\n/).filter(function (l) { return !l.startsWith('---') && l.includes(':'); });
  let html = '<div class="receipt-title">Clinic Bill Receipt</div>';
  let totalLine = null;
  lines.forEach(function (line) {
    const idx = line.indexOf(':');
    const key = line.slice(0, idx).trim();
    const val = line.slice(idx + 1).trim();
    if (key.toUpperCase() === 'TOTAL') {
      totalLine = { key: key, val: val };
    } else {
      html += '<div class="receipt-row"><span>' + escapeHtml(key) + '</span><span>' + escapeHtml(val) + '</span></div>';
    }
  });
  if (totalLine) {
    html += '<div class="receipt-total"><span>' + escapeHtml(totalLine.key) + '</span><span>' + escapeHtml(totalLine.val) + '</span></div>';
  }
  el.innerHTML = html;
  el.hidden = false;
}

function renderOwnerTotal(text) {
  const el = document.getElementById('owner-total-result');
  const m = text.match(/^(.*?):\s*(Rs\.[\d.,]+)$/);
  if (m) {
    el.innerHTML = escapeHtml(m[1]) + '<span class="total-amount">' + escapeHtml(m[2]) + '</span>';
  } else {
    el.textContent = text;
  }
  el.hidden = false;
}

// ------------------------------------------------------------ Form handlers
document.querySelectorAll('form[data-action]').forEach(function (form) {
  form.addEventListener('submit', async function (event) {
    event.preventDefault();
    const action = form.dataset.action;
    const submitBtn = form.querySelector('button[type="submit"]');
    if (submitBtn && !submitBtn.dataset.origLabel) {
      submitBtn.dataset.origLabel = submitBtn.textContent;
    }
    const card = form.closest('.card');

    if (submitBtn) {
      submitBtn.disabled = true;
    }

    try {
      const formData = new FormData(form);
      const res = await callApi(action, formData);

      if (res.status === 401) {
        leaveApp('Session expired. Please log in again.');
        return;
      }

      if (!res.ok) {
        showToast('error', 'Input not stored', res.text, 5200);
        logEntry(res.text, 'error');
        flashCard(card, 'error');
        return;
      }

      const storeCfg = STORE_ACTIONS[action];
      if (storeCfg) {
        showToast('success', storeCfg.title, res.text, storeCfg.duration);
        logEntry(res.text, 'stored');
        flashCard(card, 'success');

        if (submitBtn) {
          clearTimeout(submitBtn._savedTimer);
          submitBtn.textContent = '✓ Stored';
          submitBtn.classList.add('saved');
          submitBtn._savedTimer = setTimeout(function () {
            submitBtn.textContent = submitBtn.dataset.origLabel;
            submitBtn.classList.remove('saved');
          }, 1600);
        }

        if (form.hasAttribute('data-reset')) {
          form.reset();
          if (action === 'registerPet') updateFeePreview();
        }
        await refreshAllData();
      } else {
        // Read / query actions
        logEntry(res.text, 'info');
        if (action === 'viewOwners') {
          state.owners = parseOwners(res.text);
          renderAll();
          showToast('info', 'Owners refreshed', state.owners.length + ' owner(s) loaded.', 2600);
        } else if (action === 'viewPets') {
          state.pets = parsePets(res.text);
          renderAll();
          showToast('info', 'Pets refreshed', state.pets.length + ' pet(s) loaded.', 2600);
        } else if (action === 'viewAppointments') {
          state.appointments = parseAppointments(res.text);
          renderAll();
          showToast('info', 'Appointments refreshed', state.appointments.length + ' appointment(s) loaded.', 2600);
        } else if (action === 'viewTreatments') {
          state.treatments = parseTreatments(res.text);
          renderAll();
          showToast('info', 'Treatments refreshed', state.treatments.length + ' treatment(s) loaded.', 2600);
        } else if (action === 'searchPet') {
          const box = document.getElementById('search-pet-result');
          box.textContent = res.text;
          box.hidden = false;
          showToast('info', 'Pet found', 'Matching record displayed below the search box.', 3000);
        } else if (action === 'calculateBill') {
          renderBillReceipt(res.text);
          showToast('info', 'Bill calculated', 'Receipt displayed inside the Billing card.', 3200);
        } else if (action === 'ownerTotal') {
          renderOwnerTotal(res.text);
          showToast('info', 'Summary ready', res.text, 3600);
        }
      }
    } catch (err) {
      serverBanner.hidden = false;
      const msg = 'Cannot reach the Java server. Is PetClinicWeb running?';
      showToast('error', 'Server unreachable', msg, 5500);
      logEntry(msg, 'error');
    } finally {
      if (submitBtn) {
        submitBtn.disabled = false;
      }
    }
  });
});

// ------------------------------------------------------------ Table actions
document.addEventListener('click', async function (event) {
  const btn = event.target.closest('button[data-act]');
  if (!btn) return;
  const act = btn.dataset.act;
  const id = btn.dataset.id;

  if (act === 'add-pet') {
    prefillAndFocus('form-register-pet', 'ownerId', id, 'pets');
  } else if (act === 'owner-bill') {
    prefillAndFocus('form-owner-total', 'ownerId', id, 'billing');
    document.getElementById('form-owner-total').requestSubmit();
  } else if (act === 'book-pet') {
    prefillAndFocus('form-book-appointment', 'petId', id, 'appointments');
  } else if (act === 'vaccinate-pet') {
    prefillAndFocus('form-add-vaccination', 'petId', id, 'billing');
  } else if (act === 'treat-appt') {
    prefillAndFocus('form-record-treatment', 'appointmentId', id, 'billing');
  } else if (act === 'bill-appt') {
    prefillAndFocus('form-calculate-bill', 'appointmentId', id, 'billing');
    document.getElementById('form-calculate-bill').requestSubmit();
  } else if (act === 'delete-owner') {
    openDeleteModal({
      action: 'deleteOwner',
      params: { ownerId: id },
      title: 'Delete Owner #' + id + '?',
      description: 'Deleting "' + (btn.dataset.label || '') + '" will also remove their pets, appointments, and treatments. Enter your account password to confirm.',
      confirmLabel: 'Delete Owner'
    });
  } else if (act === 'delete-pet') {
    openDeleteModal({
      action: 'deletePet',
      params: { petId: id },
      title: 'Delete Pet #' + id + '?',
      description: 'Deleting "' + (btn.dataset.label || '') + '" will also remove its appointments and treatments. Enter your account password to confirm.',
      confirmLabel: 'Delete Pet'
    });
  } else if (act === 'delete-appt') {
    openDeleteModal({
      action: 'deleteAppointment',
      params: { appointmentId: id },
      title: 'Delete Appointment #' + id + '?',
      description: 'Deleting this appointment for "' + (btn.dataset.label || '') + '" will also remove any linked treatment. Enter your account password to confirm.',
      confirmLabel: 'Delete Appointment'
    });
  } else if (act === 'delete-treatment') {
    openDeleteModal({
      action: 'deleteTreatment',
      params: { treatmentId: id },
      title: 'Delete Treatment #' + id + '?',
      description: 'This removes the recorded treatment for ' + (btn.dataset.label || '') + '. Enter your account password to confirm.',
      confirmLabel: 'Delete Treatment'
    });
  } else if (act === 'complete-appt') {
    try {
      const res = await callApi('updateAppointment', { appointmentId: id, status: 'COMPLETED' });
      if (res.ok) {
        showToast('success', 'Status updated & stored!', 'Appointment #' + id + ' marked as COMPLETED.', 3800);
        logEntry('Appointment #' + id + ': ' + res.text, 'stored');
        await refreshAllData();
      } else {
        showToast('error', 'Update failed', res.text, 5000);
        logEntry(res.text, 'error');
      }
    } catch (err) {
      serverBanner.hidden = false;
      showToast('error', 'Server unreachable', 'Cannot reach the Java server.', 5200);
    }
  } else if (act === 'cancel-appt') {
    if (!btn.classList.contains('confirming')) {
      btn.classList.add('confirming');
      const prev = btn.textContent;
      btn.textContent = 'Confirm?';
      setTimeout(function () {
        if (btn.isConnected && btn.classList.contains('confirming')) {
          btn.classList.remove('confirming');
          btn.textContent = prev;
        }
      }, 3000);
      return;
    }
    try {
      const res = await callApi('updateAppointment', { appointmentId: id, status: 'CANCELLED' });
      if (res.ok) {
        showToast('success', 'Status updated & stored!', 'Appointment #' + id + ' marked as CANCELLED.', 3800);
        logEntry('Appointment #' + id + ': ' + res.text, 'stored');
        await refreshAllData();
      } else {
        showToast('error', 'Update failed', res.text, 5000);
        logEntry(res.text, 'error');
      }
    } catch (err) {
      serverBanner.hidden = false;
      showToast('error', 'Server unreachable', 'Cannot reach the Java server.', 5200);
    }
  }
});

// ------------------------------------------------------------ Filters & chips
document.getElementById('filter-owners').addEventListener('input', renderOwners);
document.getElementById('filter-pets').addEventListener('input', renderPets);

document.querySelectorAll('#pet-type-chips .chip').forEach(function (chip) {
  chip.addEventListener('click', function () {
    document.querySelectorAll('#pet-type-chips .chip').forEach(function (c) { c.classList.remove('active'); });
    chip.classList.add('active');
    state.petTypeFilter = chip.dataset.filter;
    renderPets();
  });
});

document.querySelectorAll('#appt-status-chips .chip').forEach(function (chip) {
  chip.addEventListener('click', function () {
    document.querySelectorAll('#appt-status-chips .chip').forEach(function (c) { c.classList.remove('active'); });
    chip.classList.add('active');
    state.apptStatusFilter = chip.dataset.filter;
    renderAppointments();
  });
});

// ------------------------------------------------------------ Live fee preview
function updateFeePreview() {
  const type = document.getElementById('pet-type-select').value;
  const ageVal = parseFloat(document.getElementById('pet-age-input').value);
  const base = type === 'DOG' ? 500 : type === 'CAT' ? 400 : 300;
  const isSenior = !Number.isNaN(ageVal) && ageVal > 8 && ageVal <= 40;
  const total = base + (isSenior ? 100 : 0);
  const preview = document.getElementById('fee-preview');
  if (isSenior) {
    preview.innerHTML = 'Estimated fee: <strong>Rs.' + total.toFixed(2) + '</strong> (Rs.' + base + ' + Rs.100 senior surcharge)';
  } else {
    preview.innerHTML = 'Estimated consultation fee: <strong>Rs.' + total.toFixed(2) + '</strong>';
  }
}

document.getElementById('pet-type-select').addEventListener('change', updateFeePreview);
document.getElementById('pet-age-input').addEventListener('input', updateFeePreview);

// ------------------------------------------------------------ Log controls
document.getElementById('toggle-log').addEventListener('click', function () {
  const expanded = this.getAttribute('aria-expanded') === 'true';
  this.setAttribute('aria-expanded', String(!expanded));
  output.classList.toggle('collapsed', expanded);
});

document.getElementById('copy-log').addEventListener('click', async function () {
  const text = Array.from(output.querySelectorAll('.log-entry')).map(function (el) {
    return el.textContent;
  }).join('\n');
  if (!text) {
    showToast('info', 'Nothing to copy', 'The activity log is empty.', 2400);
    return;
  }
  try {
    await navigator.clipboard.writeText(text);
    showToast('info', 'Copied', 'Activity log copied to clipboard.', 2400);
  } catch (err) {
    showToast('error', 'Copy failed', 'Clipboard access is unavailable.', 3000);
  }
});

document.getElementById('clear').addEventListener('click', function () {
  state.logCount = 0;
  document.getElementById('log-count').textContent = '0';
  output.innerHTML = '<div class="log-empty">Actions and server responses will be recorded here.</div>';
  showToast('info', 'Log cleared', 'Activity log has been cleared.', 2200);
});

// ------------------------------------------------------------ Hero shortcuts
document.getElementById('hero-add-owner').addEventListener('click', function () {
  switchTab('owners');
  const input = document.querySelector('#owners form[data-action="registerOwner"] input[name="name"]');
  if (input) input.focus();
});

document.getElementById('hero-book-appt').addEventListener('click', function () {
  switchTab('appointments');
  const input = document.querySelector('#form-book-appointment input[name="petId"]');
  if (input) input.focus();
});

// -------------------------------------------------------- Bulk clear history
const CLEAR_CONFIG = {
  clearOwners: {
    title: 'Delete All Owners History?',
    description: 'This permanently deletes every owner along with all pets, appointments, and treatments in your account. Enter your password to confirm.',
    confirmLabel: 'Delete All Owners'
  },
  clearPets: {
    title: 'Delete All Pets History?',
    description: 'This permanently deletes every pet along with all appointments and treatments in your account. Enter your password to confirm.',
    confirmLabel: 'Delete All Pets'
  },
  clearAppointments: {
    title: 'Delete All Appointments History?',
    description: 'This permanently deletes all appointments and linked treatments in your account. Enter your password to confirm.',
    confirmLabel: 'Delete All Appointments'
  },
  clearTreatments: {
    title: 'Delete All Treatments History?',
    description: 'This permanently deletes all recorded diagnoses, medicines, and treatment costs. Enter your password to confirm.',
    confirmLabel: 'Delete All Treatments'
  },
  clearBilling: {
    title: 'Delete Billing History?',
    description: 'This permanently deletes all treatments and all completed/cancelled billed appointments (upcoming scheduled visits stay safe). Enter your password to confirm.',
    confirmLabel: 'Delete Billing History'
  },
  clearAll: {
    title: 'Delete ALL Clinic History?',
    description: 'This wipes every owner, pet, appointment, treatment, and billing record in your account. Enter your password to confirm.',
    confirmLabel: 'Delete Everything'
  }
};

document.addEventListener('click', function (event) {
  const btn = event.target.closest('button[data-clear]');
  if (!btn) return;
  const action = btn.dataset.clear;
  const cfg = CLEAR_CONFIG[action];
  if (!cfg) return;
  openDeleteModal({
    action: action,
    params: {},
    title: cfg.title,
    description: cfg.description,
    confirmLabel: cfg.confirmLabel
  });
});

// ------------------------------------------------------------ Initialization
try {
  const savedTheme = localStorage.getItem('petclinic-theme');
  if (savedTheme) applyTheme(savedTheme, false);
} catch (err) {
  // Ignore storage errors
}
updateHeroGreeting();

const tomorrow = new Date();
tomorrow.setDate(tomorrow.getDate() + 1);
document.getElementById('date').value = localDateISO(tomorrow);

const doctorSelect = document.getElementById('doctor');
if (doctorSelect.options.length === 0) {
  const option = document.createElement('option');
  option.textContent = 'Open http://localhost:8080 (run java PetClinicWeb)';
  option.value = '';
  doctorSelect.appendChild(option);
  serverBanner.hidden = false;
  authServerNote.hidden = false;
  renderDoctorsSnapshot();
  renderDashboard();
} else {
  renderDoctorsSnapshot();
  renderDashboard();
  fetch('/api/me').then(async function (res) {
    if (res.ok) {
      const text = await res.text();
      enterApp(parseUserPayload(text));
    } else {
      authScreen.hidden = false;
      appShell.hidden = true;
    }
  }).catch(function () {
    authServerNote.hidden = false;
    authScreen.hidden = false;
    appShell.hidden = true;
  });
}
updateFeePreview();

const fmtRp = (n) => 'Rp ' + Number(n || 0).toLocaleString('id-ID');
const escapeHtml = (v) => String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

let state = {
  cat: [],
  pelanggan: [],
  supplier: [],
  penjualan: [],
  pembelian: [],
  retur: [],
  years: [],
  reportRows: [],
  reportExportRows: [],
  activeReport: 'keuntungan',
};

const BULAN_NAMES = [
  '', 'Januari', 'Februari', 'Maret', 'April', 'Mei', 'Juni',
  'Juli', 'Agustus', 'September', 'Oktober', 'November', 'Desember'
];

const COLOR_IMAGE_MAP = {
  '#e23e2b': '/assets/images/cat-merah.jpg',
  '#e8562f': '/assets/images/cat-oranye.jpg',
  '#f7a41d': '/assets/images/cat-amber.jpg',
  '#f4d23c': '/assets/images/cat-kuning.jpg',
  '#4da852': '/assets/images/cat-hijau.jpg',
  '#1f9d8b': '/assets/images/cat-tosca.jpg',
  '#3855c7': '/assets/images/cat-biru.jpg',
  '#1e2d6b': '/assets/images/cat-navy.jpg',
  '#7c4dff': '/assets/images/cat-ungu.jpg',
  '#f07c8e': '/assets/images/cat-pink.jpg',
  '#7a4b2a': '/assets/images/cat-coklat.jpg',
  '#e8d5b5': '/assets/images/cat-krem.jpg',
  '#646b75': '/assets/images/cat-abu.jpg',
  '#fbf5ea': '/assets/images/cat-putih.jpg',
  '#1d1a16': '/assets/images/cat-hitam.jpg',
};

function getColorHex(colorName = '') {
  const c = colorName.toLowerCase();
  if (c.includes('merah')) return '#e23e2b';
  if (c.includes('oranye') || c.includes('terakota')) return '#e8562f';
  if (c.includes('emas') || c.includes('amber')) return '#f7a41d';
  if (c.includes('kuning')) return '#f4d23c';
  if (c.includes('hijau')) return '#4da852';
  if (c.includes('tosca') || c.includes('teal')) return '#1f9d8b';
  if (c.includes('navy')) return '#1e2d6b';
  if (c.includes('biru')) return '#3855c7';
  if (c.includes('ungu')) return '#7c4dff';
  if (c.includes('pink')) return '#f07c8e';
  if (c.includes('coklat')) return '#7a4b2a';
  if (c.includes('krem')) return '#e8d5b5';
  if (c.includes('abu')) return '#646b75';
  if (c.includes('putih')) return '#fbf5ea';
  if (c.includes('hitam')) return '#1d1a16';
  return '#e23e2b';
}

function getPaintImage(paint) {
  if (paint && paint.foto_url) return paint.foto_url;
  const bg = ((paint && paint.bg_color) || '').toLowerCase();
  if (COLOR_IMAGE_MAP[bg]) return COLOR_IMAGE_MAP[bg];
  const hex = getColorHex((paint && paint.warna) || '');
  return COLOR_IMAGE_MAP[hex] || '/assets/images/cat-merah.jpg';
}

function uploadImageFile(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = async () => {
      try {
        const res = await fetchJson('/api/upload', {
          method: 'POST',
          body: JSON.stringify({ filename: file.name, dataUrl: reader.result }),
        });
        resolve(res.url);
      } catch (err) {
        reject(err);
      }
    };
    reader.onerror = () => reject(new Error('Gagal membaca file gambar'));
    reader.readAsDataURL(file);
  });
}

function showToast(msg) {
  const el = document.getElementById('toast');
  el.textContent = msg;
  el.classList.add('show');
  setTimeout(() => el.classList.remove('show'), 3200);
}

window.openModal = (id) => document.getElementById(id).classList.add('open');
window.closeModal = (id) => document.getElementById(id).classList.remove('open');

const ADMIN_TOKEN_KEY = 'tokocat_admin_token';
let adminSyncTimer = null;
let isAdminSyncing = false;
let lastAdminSyncSig = '';

function getAdminToken() {
  return sessionStorage.getItem(ADMIN_TOKEN_KEY) || '';
}

function stopAdminAutoSync() {
  if (adminSyncTimer) {
    clearInterval(adminSyncTimer);
    adminSyncTimer = null;
  }
  lastAdminSyncSig = '';
}

function startAdminAutoSync() {
  if (adminSyncTimer) return;
  adminSyncTimer = setInterval(() => {
    if (getAdminToken() && document.visibilityState === 'visible') {
      loadAll({ silent: true }).catch(() => {});
    }
  }, 3000);
}

function showLoginScreen(errorMsg = '') {
  stopAdminAutoSync();
  document.getElementById('adminLoginScreen').style.display = 'flex';
  document.getElementById('adminMainContent').style.display = 'none';
  document.getElementById('logoutBtn').style.display = 'none';
  const errBox = document.getElementById('loginErrorBox');
  if (errorMsg) {
    errBox.textContent = errorMsg;
    errBox.classList.add('show');
  } else {
    errBox.classList.remove('show');
  }
}

function showAdminWorkspace() {
  document.getElementById('adminLoginScreen').style.display = 'none';
  document.getElementById('adminMainContent').style.display = 'block';
  document.getElementById('logoutBtn').style.display = 'inline-flex';
  startAdminAutoSync();
}

async function fetchJson(url, opts = {}) {
  const token = getAdminToken();
  const headers = {
    'Content-Type': 'application/json',
    ...(token ? { 'X-Admin-Token': token } : {}),
    ...(opts.headers || {}),
  };
  const res = await fetch(url, { ...opts, headers });
  const data = await res.json();
  if (res.status === 401 && !url.startsWith('/api/admin/login')) {
    sessionStorage.removeItem(ADMIN_TOKEN_KEY);
    showLoginScreen(data.error || 'Sesi berakhir. Silakan login kembali.');
    throw new Error(data.error || 'Unauthorized');
  }
  if (!res.ok) {
    const err = new Error(data.error || 'Terjadi kesalahan server');
    err.data = data;
    throw err;
  }
  return data;
}

async function deleteWithCascadeConfirm(url, confirmMsg, successMsg) {
  if (!confirm(confirmMsg)) return;
  try {
    await fetchJson(url, { method: 'DELETE' });
    showToast(successMsg);
    loadAll();
  } catch (err) {
    if (err.data && err.data.requiresForce) {
      if (confirm(err.message)) {
        try {
          const sep = url.includes('?') ? '&' : '?';
          await fetchJson(`${url}${sep}force=true`, { method: 'DELETE' });
          showToast(`${successMsg} beserta riwayat transaksinya`);
          loadAll();
        } catch (err2) {
          showToast(err2.message);
        }
      }
    } else {
      showToast(err.message);
    }
  }
}

// =========================================================================
// LOAD ALL DATA
// =========================================================================
async function loadAll(opts = {}) {
  const silent = Boolean(opts && opts.silent);
  if (isAdminSyncing) return;
  isAdminSyncing = true;
  try {
    const [dash, cat, plg, sup, pj, pb, rtr, thnRows] = await Promise.all([
      fetchJson('/api/laporan/dashboard'),
      fetchJson('/api/cat'),
      fetchJson('/api/pelanggan'),
      fetchJson('/api/supplier'),
      fetchJson('/api/penjualan'),
      fetchJson('/api/pembelian'),
      fetchJson('/api/retur'),
      fetchJson('/api/laporan/tahun'),
    ]);
    const nextSig = JSON.stringify({ dash, cat, plg, sup, pj, pb, rtr });
    if (silent && nextSig === lastAdminSyncSig) return;
    lastAdminSyncSig = nextSig;

    state.cat = cat;
    state.pelanggan = plg;
    state.supplier = sup;
    state.penjualan = pj;
    state.pembelian = pb;
    state.retur = rtr;
    state.years = (thnRows || []).map(r => Number(r.thn)).filter(Boolean);
    populateReportYears();

    // Update sidebar counts
    document.getElementById('cntCat').textContent = cat.length;
    document.getElementById('cntPelanggan').textContent = plg.length;
    document.getElementById('cntSupplier').textContent = sup.length;
    document.getElementById('cntPenjualan').textContent = pj.length;
    document.getElementById('cntPembelian').textContent = pb.length;
    const pendingRetur = rtr.filter(r => r.status_retur === 'Diproses').length;
    const cntReturEl = document.getElementById('cntRetur');
    cntReturEl.textContent = pendingRetur > 0 ? `${pendingRetur} baru` : rtr.length;
    cntReturEl.classList.toggle('alert', pendingRetur > 0);

    renderDashboard(dash);
    renderCat();
    renderPelanggan();
    renderSupplier();
    renderPenjualan();
    renderPembelian();
    renderRetur();
    await loadReport(state.activeReport);
  } finally {
    isAdminSyncing = false;
  }
}

// =========================================================================
// DASHBOARD
// =========================================================================
function renderDashboard(dash) {
  document.getElementById('kpiGrid').innerHTML = `
    <div class="kpi-card kpi-yellow">
      <div class="eyebrow">Total Pendapatan</div>
      <div class="kpi-value">${fmtRp(dash.total_pendapatan)}</div>
      <div class="kpi-hint">${dash.total_transaksi} transaksi tercatat</div>
    </div>
    <div class="kpi-card kpi-green">
      <div class="eyebrow">Keuntungan Bersih</div>
      <div class="kpi-value" style="color:var(--success);">${fmtRp(dash.total_keuntungan)}</div>
      <div class="kpi-hint">Pendapatan dikurangi modal</div>
    </div>
    <div class="kpi-card kpi-blue">
      <div class="eyebrow">Produk &amp; Total Stok</div>
      <div class="kpi-value">${dash.total_produk} <span style="font-size:16px;font-weight:600;color:var(--ink-muted);">(${dash.total_stok} unit)</span></div>
      <div class="kpi-hint">${dash.total_pelanggan} pelanggan terdaftar</div>
    </div>
    <div class="kpi-card kpi-red">
      <div class="eyebrow">Perlu Perhatian</div>
      <div class="kpi-value" style="color:var(--paint-merah);">${dash.stok_menipis} / ${dash.retur_aktif}</div>
      <div class="kpi-hint">Stok menipis / Retur diproses</div>
    </div>
  `;

  const low = dash.daftar_stok_menipis || [];
  document.getElementById('dashLowStock').innerHTML = low.length
    ? low.map(r => {
      const catItem = state.cat.find(c => c.kode_cat === r.kode_cat);
      const idCat = catItem ? catItem.id_cat : '';
      return `
        <tr>
          <td><strong>${r.nama_cat}</strong><br><small style="color:var(--ink-muted);">${r.kode_cat} · ${r.warna}</small></td>
          <td><span class="status-badge status-bad">${r.stok} ${r.satuan}</span></td>
          <td>
            <button class="pill-btn pill-btn-dark" style="padding:6px 12px;font-size:12px;" onclick="openPembelianModal(${idCat})">
              + Restock
            </button>
          </td>
        </tr>
      `;
    }).join('')
    : `<tr><td colspan="3" style="color:var(--ink-muted);">Semua stok cat dalam kondisi aman.</td></tr>`;

  const recent = dash.penjualan_terbaru || [];
  document.getElementById('dashRecentSales').innerHTML = recent.length
    ? recent.map(r => `
      <tr>
        <td><strong>#${r.id_penjualan}</strong><br><small style="color:var(--ink-muted);">${r.nama_cat}</small></td>
        <td>${r.nama_pelanggan}</td>
        <td><strong>${fmtRp(r.total_bayar)}</strong></td>
        <td><span class="status-badge ${r.status_pembayaran === 'Lunas' ? 'status-ok' : 'status-warn'}">${r.status_pembayaran}</span></td>
      </tr>
    `).join('')
    : `<tr><td colspan="4" style="color:var(--ink-muted);">Belum ada transaksi penjualan.</td></tr>`;
}

function renderSummaryCards(gridId, cards) {
  const el = document.getElementById(gridId);
  if (!el) return;
  el.innerHTML = cards.map(c => `
    <div class="report-stat-card">
      <div class="report-stat-label">${c.label}</div>
      <div class="report-stat-value" style="${c.color ? `color:${c.color};` : ''}">${c.value}</div>
    </div>
  `).join('');
}

function renderReportFooterBar(footerId, leftHtml, rightHtml) {
  const el = document.getElementById(footerId);
  if (!el) return;
  el.innerHTML = `<span>${leftHtml}</span><span>${rightHtml}</span>`;
}

// =========================================================================
// MASTER CAT
// =========================================================================
function renderCat() {
  const totalUnit = state.cat.reduce((s, c) => s + Number(c.stok || 0), 0);
  const menipis = state.cat.filter(c => Number(c.stok) <= 5).length;
  const aman = state.cat.length - menipis;
  renderSummaryCards('catSummaryGrid', [
    { label: 'Total Varian Cat', value: `${state.cat.length} produk` },
    { label: 'Total Stok Gudang', value: `${totalUnit} unit`, color: 'var(--paint-biru)' },
    { label: 'Stok Kondisi Aman', value: `${aman} produk`, color: 'var(--success)' },
    { label: 'Stok Menipis (≤ 5)', value: `${menipis} produk`, color: 'var(--paint-merah)' },
  ]);

  const q = (document.getElementById('adminCatSearch').value || '').toLowerCase();
  const jenisFilter = document.getElementById('adminCatJenisFilter').value;
  const rows = state.cat.filter(c => {
    const matchJenis = jenisFilter === 'Semua' || c.jenis_cat === jenisFilter;
    const matchQ = !q || c.nama_cat.toLowerCase().includes(q) || c.merek.toLowerCase().includes(q) || c.kode_cat.toLowerCase().includes(q) || c.warna.toLowerCase().includes(q);
    return matchJenis && matchQ;
  });

  document.getElementById('adminCatBody').innerHTML = rows.length ? rows.map(c => {
    const laba = Number(c.harga_jual) - Number(c.harga_beli);
    const isLow = Number(c.stok) <= 5;
    return `
      <tr>
        <td><img src="${getPaintImage(c)}" alt="" style="width:44px;height:52px;object-fit:cover;border-radius:10px;border:1px solid var(--hairline);"></td>
        <td><strong>${c.kode_cat}</strong></td>
        <td><strong>${c.nama_cat}</strong><br><small style="color:var(--ink-muted);">${c.merek} · ${c.jenis_cat}</small></td>
        <td>
          <span style="display:inline-flex;align-items:center;gap:6px;">
            <span style="width:12px;height:12px;border-radius:50%;background:${c.bg_color || getColorHex(c.warna)};border:1px solid rgba(29,26,22,0.25);"></span>
            ${c.warna}
          </span>
        </td>
        <td>${c.ukuran_kemasan}</td>
        <td>${fmtRp(c.harga_beli)}</td>
        <td><strong>${fmtRp(c.harga_jual)}</strong></td>
        <td style="color:var(--success);font-weight:700;">+${fmtRp(laba)}</td>
        <td><span class="status-badge ${isLow ? 'status-bad' : 'status-ok'}">${c.stok} ${c.satuan}</span></td>
        <td style="white-space:nowrap;">
          <button class="pill-btn pill-btn-outline" style="padding:5px 10px;font-size:12px;" onclick="editCat(${c.id_cat})">Ubah</button>
          <button class="pill-btn pill-btn-outline" style="padding:5px 10px;font-size:12px;color:var(--danger);" onclick="deleteCat(${c.id_cat})">Hapus</button>
        </td>
      </tr>
    `;
  }).join('') : `<tr><td colspan="10" style="color:var(--ink-muted);">Tidak ada produk cat yang cocok.</td></tr>`;

  const shownUnits = rows.reduce((s, c) => s + Number(c.stok || 0), 0);
  renderReportFooterBar('catFooter',
    `Menampilkan <strong>${rows.length}</strong> dari ${state.cat.length} produk cat`,
    `Total Unit Ditampilkan: <strong style="font-family:var(--font-display);font-size:18px;color:var(--paint-kuning);">${shownUnits} unit</strong>`
  );
}

const PRESET_LABELS = new Set([
  'Merah', 'Oranye', 'Amber', 'Kuning', 'Hijau', 'Tosca',
  'Biru', 'Navy', 'Ungu', 'Pink', 'Coklat', 'Krem', 'Abu-Abu', 'Putih', 'Hitam'
]);

function syncPresetChips(activeUrl) {
  document.querySelectorAll('#catPresetChips .preset-chip').forEach(btn => {
    btn.classList.toggle('active', (btn.dataset.url || '') === (activeUrl || ''));
  });
}

function setCatBgColor(hex) {
  if (!/^#[0-9a-fA-F]{6}$/.test(hex || '')) return;
  const lower = hex.toLowerCase();
  document.getElementById('catBgColor').value = lower;
  document.getElementById('catBgColorHex').value = lower.toUpperCase();
  document.getElementById('catPhotoPreview').style.background = lower;
  document.querySelectorAll('#catBgSwatches .color-swatch-btn').forEach(btn => {
    btn.classList.toggle('active', (btn.dataset.color || '').toLowerCase() === lower);
  });
}

window.setCatPhotoPreset = (url, presetHex = '', presetLabel = '') => {
  document.getElementById('catFotoUrl').value = url || '';
  if (url) {
    document.getElementById('catPhotoPreview').src = url;
    const matchedHex = presetHex || Object.keys(COLOR_IMAGE_MAP).find(k => COLOR_IMAGE_MAP[k] === url) || '';
    if (matchedHex) setCatBgColor(matchedHex);
    const warnaInput = document.getElementById('catWarna');
    if (presetLabel && (!warnaInput.value.trim() || PRESET_LABELS.has(warnaInput.value.trim()))) {
      warnaInput.value = presetLabel;
    }
    syncPresetChips(url);
  } else {
    const warnaVal = document.getElementById('catWarna').value;
    const bgHex = warnaVal.trim() ? getColorHex(warnaVal) : document.getElementById('catBgColor').value;
    setCatBgColor(bgHex);
    const resolvedImg = COLOR_IMAGE_MAP[bgHex.toLowerCase()] || getPaintImage({
      warna: warnaVal,
      bg_color: bgHex,
      jenis_cat: document.getElementById('catJenis').value,
    });
    document.getElementById('catPhotoPreview').src = resolvedImg;
    syncPresetChips('');
  }
};

window.openCatModal = () => {
  document.getElementById('catForm').reset();
  document.getElementById('catId').value = '';
  document.getElementById('catModalTitle').textContent = 'Tambah Produk Cat';
  setCatPhotoPreset('/assets/images/cat-merah.jpg', '#e23e2b', '');
  openModal('catModal');
};

window.editCat = (id) => {
  const c = state.cat.find(x => Number(x.id_cat) === Number(id));
  if (!c) return;
  const resolvedHex = c.bg_color || getColorHex(c.warna);
  const resolvedImg = getPaintImage(c);
  document.getElementById('catId').value = c.id_cat;
  document.getElementById('catFotoUrl').value = c.foto_url || resolvedImg;
  document.getElementById('catPhotoPreview').src = resolvedImg;
  setCatBgColor(resolvedHex);
  syncPresetChips(c.foto_url || resolvedImg);
  document.getElementById('catKode').value = c.kode_cat;
  document.getElementById('catNama').value = c.nama_cat;
  document.getElementById('catMerek').value = c.merek;
  document.getElementById('catJenis').value = c.jenis_cat;
  document.getElementById('catWarna').value = c.warna;
  document.getElementById('catUkuran').value = c.ukuran_kemasan;
  document.getElementById('catSatuan').value = c.satuan;
  document.getElementById('catHrgBeli').value = c.harga_beli;
  document.getElementById('catHrgJual').value = c.harga_jual;
  document.getElementById('catStok').value = c.stok;
  document.getElementById('catModalTitle').textContent = 'Ubah Produk Cat';
  openModal('catModal');
};

window.deleteCat = (id) => deleteWithCascadeConfirm(`/api/cat/${id}`, 'Hapus produk cat ini?', 'Produk cat dihapus');

// =========================================================================
// MASTER PELANGGAN
// =========================================================================
function renderPelanggan() {
  const umum = state.pelanggan.filter(p => p.jenis_pelanggan === 'Umum').length;
  const kontraktor = state.pelanggan.filter(p => p.jenis_pelanggan === 'Kontraktor').length;
  const toko = state.pelanggan.filter(p => p.jenis_pelanggan === 'Toko Bangunan').length;
  renderSummaryCards('pelangganSummaryGrid', [
    { label: 'Total Pelanggan', value: `${state.pelanggan.length} akun` },
    { label: 'Pelanggan Umum', value: `${umum} orang`, color: 'var(--success)' },
    { label: 'Kontraktor', value: `${kontraktor} mitra`, color: 'var(--paint-biru)' },
    { label: 'Toko Bangunan', value: `${toko} toko`, color: 'var(--paint-merah)' },
  ]);

  const q = (document.getElementById('adminPelangganSearch').value || '').toLowerCase();
  const rows = state.pelanggan.filter(p =>
    !q || String(p.id_pelanggan).includes(q) || p.nama_pelanggan.toLowerCase().includes(q) || p.no_telepon.toLowerCase().includes(q) || p.alamat.toLowerCase().includes(q)
  );

  document.getElementById('adminPelangganBody').innerHTML = rows.length ? rows.map(p => `
    <tr>
      <td><strong>#${p.id_pelanggan}</strong></td>
      <td><strong>${p.nama_pelanggan}</strong></td>
      <td><span class="status-badge ${p.jenis_pelanggan === 'Umum' ? 'status-ok' : 'status-warn'}">${p.jenis_pelanggan}</span></td>
      <td>${p.no_telepon}</td>
      <td>${p.alamat}</td>
      <td style="white-space:nowrap;">
        <button class="pill-btn pill-btn-outline" style="padding:5px 10px;font-size:12px;" onclick="editPelanggan(${p.id_pelanggan})">Ubah</button>
        <button class="pill-btn pill-btn-outline" style="padding:5px 10px;font-size:12px;color:var(--danger);" onclick="deletePelanggan(${p.id_pelanggan})">Hapus</button>
      </td>
    </tr>
  `).join('') : `<tr><td colspan="6" style="color:var(--ink-muted);">Tidak ada pelanggan yang cocok.</td></tr>`;

  renderReportFooterBar('pelangganFooter',
    `Menampilkan <strong>${rows.length}</strong> dari ${state.pelanggan.length} pelanggan`,
    `Siap dipilih di kasir &amp; checkout pembeli`
  );
}

window.openPelangganModal = () => {
  document.getElementById('pelangganForm').reset();
  document.getElementById('plgId').value = '';
  document.getElementById('pelangganModalTitle').textContent = 'Tambah Pelanggan';
  openModal('pelangganModal');
};

window.editPelanggan = (id) => {
  const p = state.pelanggan.find(x => Number(x.id_pelanggan) === Number(id));
  if (!p) return;
  document.getElementById('plgId').value = p.id_pelanggan;
  document.getElementById('plgNama').value = p.nama_pelanggan;
  document.getElementById('plgJenis').value = p.jenis_pelanggan;
  document.getElementById('plgTelp').value = p.no_telepon;
  document.getElementById('plgAlamat').value = p.alamat;
  document.getElementById('pelangganModalTitle').textContent = 'Ubah Pelanggan';
  openModal('pelangganModal');
};

window.deletePelanggan = (id) => deleteWithCascadeConfirm(`/api/pelanggan/${id}`, 'Hapus pelanggan ini?', 'Pelanggan dihapus');

// =========================================================================
// MASTER SUPPLIER
// =========================================================================
function renderSupplier() {
  const poDiterima = state.pembelian.filter(b => b.status_penerimaan === 'Diterima').length;
  const totalBelanja = state.pembelian
    .filter(b => b.status_penerimaan !== 'Batal')
    .reduce((s, b) => s + Number(b.total_harga || 0), 0);
  renderSummaryCards('supplierSummaryGrid', [
    { label: 'Total Distributor', value: `${state.supplier.length} supplier` },
    { label: 'Total Pembelian', value: `${state.pembelian.length} transaksi`, color: 'var(--paint-biru)' },
    { label: 'Sudah Diterima', value: `${poDiterima} transaksi`, color: 'var(--success)' },
    { label: 'Total Nilai Belanja', value: fmtRp(totalBelanja) },
  ]);

  const q = (document.getElementById('adminSupplierSearch').value || '').toLowerCase();
  const rows = state.supplier.filter(s =>
    !q || String(s.id_supplier).includes(q) || s.nama_supplier.toLowerCase().includes(q) || s.kontak_person.toLowerCase().includes(q) || s.alamat.toLowerCase().includes(q)
  );

  document.getElementById('adminSupplierBody').innerHTML = rows.length ? rows.map(s => `
    <tr>
      <td><strong>#${s.id_supplier}</strong></td>
      <td><strong>${s.nama_supplier}</strong></td>
      <td>${s.kontak_person}</td>
      <td>${s.no_telepon}</td>
      <td>${s.alamat}</td>
      <td style="white-space:nowrap;">
        <button class="pill-btn pill-btn-outline" style="padding:5px 10px;font-size:12px;" onclick="editSupplier(${s.id_supplier})">Ubah</button>
        <button class="pill-btn pill-btn-outline" style="padding:5px 10px;font-size:12px;color:var(--danger);" onclick="deleteSupplier(${s.id_supplier})">Hapus</button>
      </td>
    </tr>
  `).join('') : `<tr><td colspan="6" style="color:var(--ink-muted);">Tidak ada supplier yang cocok.</td></tr>`;

  renderReportFooterBar('supplierFooter',
    `Menampilkan <strong>${rows.length}</strong> dari ${state.supplier.length} supplier resmi`,
    `Total Belanja Restock: <strong style="font-family:var(--font-display);font-size:18px;color:var(--paint-kuning);">${fmtRp(totalBelanja)}</strong>`
  );
}

window.openSupplierModal = () => {
  document.getElementById('supplierForm').reset();
  document.getElementById('supId').value = '';
  document.getElementById('supplierModalTitle').textContent = 'Tambah Supplier';
  openModal('supplierModal');
};

window.editSupplier = (id) => {
  const s = state.supplier.find(x => Number(x.id_supplier) === Number(id));
  if (!s) return;
  document.getElementById('supId').value = s.id_supplier;
  document.getElementById('supNama').value = s.nama_supplier;
  document.getElementById('supKontak').value = s.kontak_person;
  document.getElementById('supTelp').value = s.no_telepon;
  document.getElementById('supAlamat').value = s.alamat;
  document.getElementById('supplierModalTitle').textContent = 'Ubah Supplier';
  openModal('supplierModal');
};

window.deleteSupplier = (id) => deleteWithCascadeConfirm(`/api/supplier/${id}`, 'Hapus supplier ini?', 'Supplier dihapus');

// =========================================================================
// PENJUALAN, PEMBELIAN, RETUR + ESTIMASI LIVE
// =========================================================================
function extractOrderRefTag(ket = '') {
  const m = String(ket || '').match(/\[((?:TRX|ORD)-[^\]]+)\]/i);
  return m ? m[1] : '';
}

function groupAdminSales(rows) {
  const groups = [];
  const map = new Map();
  rows.forEach(p => {
    const tag = extractOrderRefTag(p.keterangan);
    const key = tag ? `${p.id_pelanggan}|${tag}` : `single|${p.id_penjualan}`;
    if (!map.has(key)) {
      const g = {
        ...p,
        ids: [p.id_penjualan],
        items: [p],
        total_qty: Number(p.jumlah || 0),
        total_bayar_sum: Number(p.total_bayar || 0),
        any_unpaid: p.status_pembayaran !== 'Lunas',
      };
      map.set(key, g);
      groups.push(g);
    } else {
      const g = map.get(key);
      g.ids.push(p.id_penjualan);
      g.items.push(p);
      g.total_qty += Number(p.jumlah || 0);
      g.total_bayar_sum += Number(p.total_bayar || 0);
      if (p.status_pembayaran !== 'Lunas') g.any_unpaid = true;
    }
  });
  groups.forEach(g => {
    g.ids.sort((a, b) => Number(a) - Number(b));
    g.items.sort((a, b) => Number(a.id_penjualan) - Number(b.id_penjualan));
  });
  return groups;
}

function formatPenjualanItemsHtml(g) {
  const items = Array.isArray(g.items) ? g.items : [g];
  if (items.length > 1) {
    return items.map(it =>
      `<div style="font-size:12.5px; margin-bottom:2px;">• <strong>${it.nama_cat}</strong> (${it.warna}) × ${it.jumlah} <small style="color:var(--ink-muted);">· ${fmtRp(it.total_bayar)}</small></div>`
    ).join('');
  }
  return `<strong>${g.nama_cat}</strong><br><small style="color:var(--ink-muted);">${g.keterangan || g.warna}</small>`;
}

let posRows = [];

function renderPosItems() {
  const wrap = document.getElementById('pjItemsContainer');
  if (!wrap) return;
  const catOptions = (selectedId) => state.cat.map(c =>
    `<option value="${c.id_cat}" ${String(c.id_cat) === String(selectedId) ? 'selected' : ''}>${c.nama_cat} (${c.warna} · Stok: ${c.stok} · ${fmtRp(c.harga_jual)})</option>`
  ).join('');

  wrap.innerHTML = posRows.map((row, idx) => {
    const cat = state.cat.find(c => String(c.id_cat) === String(row.id_cat));
    const sub = cat ? Number(cat.harga_jual || 0) * Math.max(0, Number(row.jumlah) || 0) : 0;
    return `
      <div class="pos-item-row" data-idx="${idx}">
        <select class="form-control pj-row-cat" data-idx="${idx}">${catOptions(row.id_cat)}</select>
        <input type="number" class="form-control pj-row-qty" data-idx="${idx}" min="1" value="${row.jumlah}" required>
        <div class="pos-item-sub">${fmtRp(sub)}</div>
        <button type="button" class="arrow-btn pj-row-del" data-idx="${idx}" ${posRows.length <= 1 ? 'disabled style="opacity:0.35;cursor:not-allowed;border-color:var(--hairline);color:var(--ink);"' : 'style="border-color:var(--hairline);color:var(--danger);"'}>✕</button>
      </div>
    `;
  }).join('');

  wrap.querySelectorAll('.pj-row-cat').forEach(sel => {
    sel.addEventListener('change', (e) => {
      const i = Number(e.target.dataset.idx);
      posRows[i].id_cat = e.target.value;
      renderPosItems();
    });
  });
  wrap.querySelectorAll('.pj-row-qty').forEach(inp => {
    inp.addEventListener('input', (e) => {
      const i = Number(e.target.dataset.idx);
      posRows[i].jumlah = Math.max(1, Number(e.target.value) || 0);
      const cat = state.cat.find(c => String(c.id_cat) === String(posRows[i].id_cat));
      const sub = cat ? Number(cat.harga_jual || 0) * posRows[i].jumlah : 0;
      const rowEl = e.target.closest('.pos-item-row');
      if (rowEl) rowEl.querySelector('.pos-item-sub').textContent = fmtRp(sub);
      updatePenjualanEstimate();
    });
  });
  wrap.querySelectorAll('.pj-row-del').forEach(btn => {
    btn.addEventListener('click', () => {
      if (posRows.length <= 1) return;
      posRows.splice(Number(btn.dataset.idx), 1);
      renderPosItems();
    });
  });

  updatePenjualanEstimate();
}

function updatePenjualanEstimate() {
  let total = 0;
  let totalQty = 0;
  posRows.forEach(row => {
    const qty = Math.max(0, Number(row.jumlah) || 0);
    const cat = state.cat.find(c => String(c.id_cat) === String(row.id_cat));
    const harga = cat ? Number(cat.harga_jual || 0) : 0;
    total += harga * qty;
    totalQty += qty;
  });
  document.getElementById('pjEstTotal').textContent = fmtRp(total);
  const cntEl = document.getElementById('pjItemCount');
  if (cntEl) cntEl.textContent = totalQty;
}

function updatePembelianEstimate() {
  const qty = Math.max(0, Number(document.getElementById('pbQty').value) || 0);
  const harga = Math.max(0, Number(document.getElementById('pbHarga').value) || 0);
  document.getElementById('pbEstTotal').textContent = fmtRp(qty * harga);
}

function renderPenjualan() {
  const groupedAll = groupAdminSales(state.penjualan);
  const totalOmzet = state.penjualan.reduce((s, p) => s + Number(p.total_bayar || 0), 0);
  const totalLunas = state.penjualan.filter(p => p.status_pembayaran === 'Lunas').reduce((s, p) => s + Number(p.total_bayar || 0), 0);
  const belumLunas = state.penjualan.filter(p => p.status_pembayaran !== 'Lunas');
  const totalPiutang = belumLunas.reduce((s, p) => s + Number(p.total_bayar || 0), 0);
  renderSummaryCards('penjualanSummaryGrid', [
    { label: 'Total Pesanan', value: `${groupedAll.length} pesanan (${state.penjualan.length} item)` },
    { label: 'Total Pemasukan', value: fmtRp(totalOmzet), color: 'var(--paint-biru)' },
    { label: 'Sudah Lunas', value: fmtRp(totalLunas), color: 'var(--success)' },
    { label: `Belum Lunas (${belumLunas.length})`, value: fmtRp(totalPiutang), color: 'var(--paint-merah)' },
  ]);

  const filter = document.getElementById('penjualanStatusFilter').value;
  const q = (document.getElementById('adminPenjualanSearch').value || '').toLowerCase();
  const rows = groupedAll.filter(g => {
    const statusText = g.any_unpaid ? 'Belum Lunas' : 'Lunas';
    const matchStatus = filter === 'Semua' || statusText === filter;
    const idStr = g.ids.map(id => `#${id}`).join(' ');
    const itemsText = g.items.map(it => `${it.nama_cat} ${it.warna} ${it.keterangan || ''}`).join(' ').toLowerCase();
    const matchQ = !q || idStr.includes(q) || g.nama_pelanggan.toLowerCase().includes(q) || itemsText.includes(q);
    return matchStatus && matchQ;
  });

  document.getElementById('adminPenjualanBody').innerHTML = rows.length ? rows.map(g => {
    const statusText = g.any_unpaid ? 'Belum Lunas' : 'Lunas';
    const idLabel = g.ids.map(id => `#${id}`).join(', ');
    const idsCsv = g.ids.join(',');
    const qtyLabel = g.items.length > 1 ? `${g.total_qty} item (${g.items.length} cat)` : `${g.total_qty} ${g.satuan}`;
    return `
      <tr>
        <td><strong>${idLabel}</strong></td>
        <td>${fmtDate(g.tanggal_penjualan)}</td>
        <td><strong>${g.nama_pelanggan}</strong><br><small style="color:var(--ink-muted);">${g.jenis_pelanggan}</small></td>
        <td>${formatPenjualanItemsHtml(g)}</td>
        <td>${qtyLabel}</td>
        <td><strong>${fmtRp(g.total_bayar_sum)}</strong></td>
        <td>${g.metode_pembayaran}</td>
        <td><span class="status-badge ${statusText === 'Lunas' ? 'status-ok' : 'status-warn'}">${statusText}</span></td>
        <td style="white-space:nowrap;">
          ${g.any_unpaid
            ? `<button class="pill-btn pill-btn-dark" style="padding:5px 10px;font-size:12px;" onclick="markLunas('${idsCsv}')">Lunaskan</button>`
            : ''}
          <button class="pill-btn pill-btn-outline" style="padding:5px 10px;font-size:12px;color:var(--danger);" onclick="deletePenjualan('${idsCsv}')">Hapus</button>
        </td>
      </tr>
    `;
  }).join('') : `<tr><td colspan="9" style="color:var(--ink-muted);">Tidak ada transaksi penjualan.</td></tr>`;

  const shownTotal = rows.reduce((s, g) => s + Number(g.total_bayar_sum || 0), 0);
  renderReportFooterBar('penjualanFooter',
    `Menampilkan <strong>${rows.length}</strong> dari ${groupedAll.length} pesanan penjualan`,
    `Total Nilai Ditampilkan: <strong style="font-family:var(--font-display);font-size:18px;color:var(--paint-kuning);">${fmtRp(shownTotal)}</strong>`
  );
}

window.openPenjualanModal = () => {
  document.getElementById('penjualanForm').reset();
  document.getElementById('pjPelanggan').innerHTML = state.pelanggan.map(p => `<option value="${p.id_pelanggan}">${p.nama_pelanggan} (${p.jenis_pelanggan})</option>`).join('');
  const firstCatId = state.cat[0] ? state.cat[0].id_cat : '';
  posRows = firstCatId ? [{ id_cat: firstCatId, jumlah: 1 }] : [];
  renderPosItems();
  openModal('penjualanModal');
};

window.markLunas = async (idsCsv) => {
  await fetchJson(`/api/penjualan/batch/status?ids=${encodeURIComponent(idsCsv)}`, { method: 'PUT', body: JSON.stringify({ status_pembayaran: 'Lunas' }) });
  showToast('Status pembayaran diperbarui menjadi Lunas');
  loadAll();
};

window.deletePenjualan = (idsCsv) => {
  deleteWithCascadeConfirm(
    `/api/penjualan/batch?ids=${encodeURIComponent(idsCsv)}`,
    'Hapus transaksi penjualan ini? Stok produk cat akan dikembalikan otomatis.',
    'Transaksi penjualan dihapus & stok dikembalikan'
  );
};

function renderPembelian() {
  const validRows = state.pembelian.filter(p => p.status_penerimaan !== 'Batal');
  const totalBelanja = validRows.reduce((s, p) => s + Number(p.total_harga || 0), 0);
  const diterima = state.pembelian.filter(p => p.status_penerimaan === 'Diterima').length;
  const proses = state.pembelian.filter(p => p.status_penerimaan === 'Proses').length;
  const totalUnit = validRows.reduce((s, p) => s + Number(p.jumlah_masuk || 0), 0);
  renderSummaryCards('pembelianSummaryGrid', [
    { label: 'Total Transaksi Beli', value: `${state.pembelian.length} transaksi` },
    { label: 'Total Belanja Stok', value: fmtRp(totalBelanja), color: 'var(--paint-biru)' },
    { label: 'Sudah Diterima', value: `${diterima} transaksi (${totalUnit} unit)`, color: 'var(--success)' },
    { label: 'Menunggu Pengiriman', value: `${proses} transaksi`, color: 'var(--paint-merah)' },
  ]);

  const filter = document.getElementById('pembelianStatusFilter').value;
  const rows = state.pembelian.filter(p => filter === 'Semua' || p.status_penerimaan === filter);

  document.getElementById('adminPembelianBody').innerHTML = rows.length ? rows.map(p => `
    <tr>
      <td><strong>#${p.id_pembelian}</strong></td>
      <td>${fmtDate(p.tanggal_pembelian)}</td>
      <td><strong>${p.nama_supplier}</strong><br><small style="color:var(--ink-muted);">PIC: ${p.kontak_person}</small></td>
      <td>${p.nama_cat}</td>
      <td><strong>${p.jumlah_masuk} ${p.satuan}</strong></td>
      <td>${fmtRp(p.harga_beli_satuan)}</td>
      <td><strong>${fmtRp(p.total_harga)}</strong></td>
      <td><span class="status-badge ${p.status_penerimaan === 'Diterima' ? 'status-ok' : (p.status_penerimaan === 'Proses' ? 'status-warn' : 'status-bad')}">${p.status_penerimaan}</span></td>
      <td>
        ${p.status_penerimaan === 'Proses'
          ? `<button class="pill-btn pill-btn-dark" style="padding:5px 12px;font-size:12px;" onclick="terimaPO(${p.id_pembelian})">Terima Stok</button>`
          : '—'}
      </td>
    </tr>
  `).join('') : `<tr><td colspan="9" style="color:var(--ink-muted);">Tidak ada data transaksi pembelian.</td></tr>`;

  const shownTotal = rows.filter(p => p.status_penerimaan !== 'Batal').reduce((s, p) => s + Number(p.total_harga || 0), 0);
  renderReportFooterBar('pembelianFooter',
    `Menampilkan <strong>${rows.length}</strong> dari ${state.pembelian.length} transaksi pembelian`,
    `Total Harga Ditampilkan: <strong style="font-family:var(--font-display);font-size:18px;color:var(--paint-kuning);">${fmtRp(shownTotal)}</strong>`
  );
}

window.openPembelianModal = (preselectedCatId = null) => {
  document.getElementById('pembelianForm').reset();
  document.getElementById('pbQty').value = 10;
  document.getElementById('pbSupplier').innerHTML = state.supplier.map(s => `<option value="${s.id_supplier}">${s.nama_supplier}</option>`).join('');
  document.getElementById('pbCat').innerHTML = state.cat.map(c => `<option value="${c.id_cat}" data-hb="${c.harga_beli}">${c.nama_cat} (Stok: ${c.stok})</option>`).join('');
  if (preselectedCatId) {
    document.getElementById('pbCat').value = String(preselectedCatId);
  }
  const selectedOpt = document.getElementById('pbCat').selectedOptions[0];
  if (selectedOpt && selectedOpt.dataset.hb) {
    document.getElementById('pbHarga').value = selectedOpt.dataset.hb;
  }
  updatePembelianEstimate();
  openModal('pembelianModal');
};

window.terimaPO = async (id) => {
  await fetchJson(`/api/pembelian/${id}/status`, { method: 'PUT', body: JSON.stringify({ status_penerimaan: 'Diterima' }) });
  showToast('Pembelian diterima & stok cat bertambah!');
  loadAll();
};

function renderRetur() {
  const diproses = state.retur.filter(r => r.status_retur === 'Diproses').length;
  const tukar = state.retur.filter(r => r.status_retur === 'Tukar Barang').length;
  const refund = state.retur.filter(r => r.status_retur === 'Refund Dana').length;
  const totalNilaiRetur = state.retur.reduce((s, r) => s + Number(r.total_harga || 0), 0);
  renderSummaryCards('returSummaryGrid', [
    { label: 'Total Pengajuan Retur', value: `${state.retur.length} retur` },
    { label: 'Total Nilai Retur', value: fmtRp(totalNilaiRetur), color: 'var(--paint-biru)' },
    { label: 'Perlu Diproses', value: `${diproses} baru`, color: 'var(--paint-merah)' },
    { label: 'Selesai (Tukar / Refund)', value: `${tukar + refund} retur`, color: 'var(--success)' },
  ]);

  const filter = document.getElementById('returStatusFilter').value;
  const rows = state.retur.filter(r => filter === 'Semua' || r.status_retur === filter);
  const shownNilai = rows.reduce((s, r) => s + Number(r.total_harga || 0), 0);

  document.getElementById('adminReturBody').innerHTML = rows.length ? rows.map(r => `
    <tr>
      <td><strong>#${r.id_retur}</strong></td>
      <td>${fmtDate(r.tanggal_retur)}</td>
      <td><strong>#${r.id_penjualan}</strong></td>
      <td><strong>${r.nama_pelanggan}</strong><br><small style="color:var(--ink-muted);">${r.jenis_pelanggan || 'Umum'}</small></td>
      <td>${r.nama_cat} <small style="color:var(--ink-muted);">(${r.warna})</small></td>
      <td><strong>${r.jumlah_retur}</strong></td>
      <td><strong>${fmtRp(r.total_harga)}</strong></td>
      <td><span class="status-badge status-warn">${r.alasan_retur}</span></td>
      <td>
        <select class="form-control" style="padding:6px 10px;font-size:12px;font-weight:600;" onchange="updateReturStatus(${r.id_retur}, this.value)">
          <option value="Diproses" ${r.status_retur === 'Diproses' ? 'selected' : ''}>⏳ Diproses</option>
          <option value="Tukar Barang" ${r.status_retur === 'Tukar Barang' ? 'selected' : ''}>🔄 Tukar Barang</option>
          <option value="Refund Dana" ${r.status_retur === 'Refund Dana' ? 'selected' : ''}>💸 Refund Dana</option>
        </select>
      </td>
    </tr>
  `).join('') : `<tr><td colspan="9" style="color:var(--ink-muted);">Tidak ada data pengajuan retur.</td></tr>`;

  renderReportFooterBar('returFooter',
    `Menampilkan <strong>${rows.length}</strong> dari ${state.retur.length} pengajuan retur`,
    `Total Harga Retur: <strong style="font-family:var(--font-display);font-size:18px;color:var(--paint-kuning);">${fmtRp(shownNilai)}</strong>`
  );
}

window.updateReturStatus = async (id, status) => {
  await fetchJson(`/api/retur/${id}/status`, { method: 'PUT', body: JSON.stringify({ status_retur: status }) });
  showToast('Status retur diperbarui');
  loadAll();
};

// =========================================================================
// LAPORAN KEUANGAN & STOK (DENGAN FILTER HARIAN / BULANAN / TAHUNAN + REKAP)
// =========================================================================
const fmtDate = (val) => {
  if (!val) return '-';
  const d = new Date(String(val).replace(' ', 'T'));
  if (isNaN(d.getTime())) return String(val).slice(0, 16);
  return d.toLocaleDateString('id-ID', { day: '2-digit', month: 'short', year: 'numeric' }) +
    ', ' + d.toLocaleTimeString('id-ID', { hour: '2-digit', minute: '2-digit' });
};

function renderReportCards(cards) {
  renderSummaryCards('reportSummaryGrid', cards);
}

function populateReportYears() {
  // Tahun kini diisi manual pada #reportYearInput
}

function syncReportFilterControls() {
  const isStok = state.activeReport === 'stok';
  document.getElementById('reportFilterBar').style.display = isStok ? 'none' : 'flex';
}

function getActivePeriodFilter() {
  const bulan = document.getElementById('reportMonthSelect').value;
  const rawTahun = (document.getElementById('reportYearInput').value || '').trim();
  const tahun = /^\d{4}$/.test(rawTahun) ? rawTahun : '';

  const params = new URLSearchParams();
  if (tahun) params.set('tahun', tahun);
  if (bulan) params.set('bulan', bulan);

  let label = 'Semua Periode';
  let fileTag = 'semua';
  if (bulan && tahun) {
    label = `${BULAN_NAMES[Number(bulan)]} ${tahun}`;
    fileTag = `${tahun}-${String(bulan).padStart(2, '0')}`;
  } else if (bulan) {
    label = `Bulan ${BULAN_NAMES[Number(bulan)]} (Semua Tahun)`;
    fileTag = `all-${String(bulan).padStart(2, '0')}`;
  } else if (tahun) {
    label = `Tahun ${tahun} (Semua Bulan)`;
    fileTag = tahun;
  }

  return { qs: params.toString(), label, fileTag };
}

async function loadReport(type) {
  state.activeReport = type;
  syncReportFilterControls();

  const { qs, label, fileTag } = getActivePeriodFilter();
  const url = (type !== 'stok' && qs) ? `/api/laporan/${type}?${qs}` : `/api/laporan/${type}`;
  const rows = await fetchJson(url);
  state.reportRows = rows;
  state.reportPeriodLabel = label;
  state.reportFileTag = type === 'stok' ? 'live' : fileTag;
  renderReportTable();
}

function renderReportTable() {
  const type = state.activeReport;
  const label = state.reportPeriodLabel || 'Semua Periode';
  const rows = state.reportRows || [];
  state.reportExportRows = rows;

  const infoEl = document.getElementById('reportInfoBar');
  const head = document.getElementById('reportHead');
  const body = document.getElementById('reportBody');
  const footerEl = document.getElementById('reportFooter');

  if (!rows.length) {
    infoEl.innerHTML = `Belum ada data pada periode <strong>${label}</strong>.`;
    document.getElementById('reportSummaryGrid').innerHTML = '';
    head.innerHTML = '';
    body.innerHTML = `<tr><td style="color:var(--ink-muted);">Tidak ada data laporan untuk filter yang dipilih.</td></tr>`;
    footerEl.style.display = 'none';
    state.reportExportRows = [];
    return;
  }
  footerEl.style.display = 'flex';

  if (type === 'keuntungan') {
    const totalModal = rows.reduce((s, r) => s + Number(r.total_modal || 0), 0);
    const totalPendapatan = rows.reduce((s, r) => s + Number(r.total_pendapatan || 0), 0);
    const totalLaba = rows.reduce((s, r) => s + Number(r.keuntungan_bersih || 0), 0);
    const marginPct = totalPendapatan > 0 ? ((totalLaba / totalPendapatan) * 100).toFixed(1) : '0.0';

    infoEl.innerHTML = `<strong>Periode: ${label}</strong> · Perbandingan modal dan hasil penjualan untuk melihat laba bersih.`;
    renderReportCards([
      { label: 'Total Uang Masuk', value: fmtRp(totalPendapatan) },
      { label: 'Total Modal Barang', value: fmtRp(totalModal) },
      { label: 'Keuntungan Bersih', value: fmtRp(totalLaba), color: 'var(--success)' },
      { label: 'Rata-rata Margin', value: `${marginPct}%`, color: 'var(--paint-biru)' },
    ]);

    head.innerHTML = `<tr>
      <th>ID Jual</th><th>Tanggal</th><th>Produk Cat</th><th>Qty</th>
      <th>Modal Terpakai</th><th>Total Penjualan</th><th>Laba Bersih</th><th>Margin</th><th>Status</th>
    </tr>`;
    body.innerHTML = rows.map(r => {
      const m = Number(r.total_pendapatan) > 0 ? ((Number(r.keuntungan_bersih) / Number(r.total_pendapatan)) * 100).toFixed(1) : '0.0';
      return `
        <tr>
          <td><strong>#${r.id_penjualan}</strong></td>
          <td>${fmtDate(r.tanggal_penjualan)}</td>
          <td><strong>${escapeHtml(r.nama_cat)}</strong><br><small style="color:var(--ink-muted);">${escapeHtml(r.merek)} (${escapeHtml(r.kode_cat)})</small></td>
          <td>${r.jumlah}</td>
          <td>${fmtRp(r.total_modal)}</td>
          <td><strong>${fmtRp(r.total_pendapatan)}</strong></td>
          <td style="color:var(--success);font-weight:700;">+${fmtRp(r.keuntungan_bersih)}</td>
          <td><span class="status-badge status-ok">${m}%</span></td>
          <td><span class="status-badge ${r.status_pembayaran === 'Lunas' ? 'status-ok' : 'status-warn'}">${escapeHtml(r.status_pembayaran)}</span></td>
        </tr>
      `;
    }).join('');
    footerEl.innerHTML = `
      <span>Total dari <strong>${rows.length}</strong> transaksi penjualan</span>
      <span>Total Laba Bersih: <strong style="font-family:var(--font-display);font-size:20px;color:var(--paint-kuning);">${fmtRp(totalLaba)}</strong></span>
    `;
  } else if (type === 'penjualan') {
    const totalBayar = rows.reduce((s, r) => s + Number(r.total_bayar || 0), 0);
    const totalUntung = rows.reduce((s, r) => s + Number(r.keuntungan || 0), 0);
    const totalUnit = rows.reduce((s, r) => s + Number(r.jumlah || 0), 0);
    const lunasCount = rows.filter(r => r.status_pembayaran === 'Lunas').length;

    infoEl.innerHTML = `<strong>Periode: ${label}</strong> · Catatan penjualan lengkap dengan nama pembeli, metode pembayaran, serta laba.`;
    renderReportCards([
      { label: 'Total Omzet Penjualan', value: fmtRp(totalBayar) },
      { label: 'Total Laba Kotor', value: fmtRp(totalUntung), color: 'var(--success)' },
      { label: 'Total Barang Keluar', value: `${totalUnit} unit` },
      { label: 'Transaksi Lunas', value: `${lunasCount} / ${rows.length}` },
    ]);

    head.innerHTML = `<tr>
      <th>ID Jual</th><th>Tanggal</th><th>Pembeli</th><th>Produk Cat</th><th>Qty</th>
      <th>Harga Jual</th><th>Total Bayar</th><th>Laba</th><th>Pembayaran</th>
    </tr>`;
    body.innerHTML = rows.map(r => `
      <tr>
        <td><strong>#${r.id_penjualan}</strong></td>
        <td>${fmtDate(r.tanggal_penjualan)}</td>
        <td><strong>${escapeHtml(r.nama_pelanggan)}</strong><br><small style="color:var(--ink-muted);">${escapeHtml(r.jenis_pelanggan)}</small></td>
        <td>${escapeHtml(r.nama_cat)}<br><small style="color:var(--ink-muted);">${escapeHtml(r.warna)} · ${escapeHtml(r.ukuran_kemasan)}</small></td>
        <td>${r.jumlah}</td>
        <td>${fmtRp(r.harga_jual)}</td>
        <td><strong>${fmtRp(r.total_bayar)}</strong></td>
        <td style="color:var(--success);font-weight:700;">+${fmtRp(r.keuntungan)}</td>
        <td>
          ${escapeHtml(r.metode_pembayaran)}<br>
          <span class="status-badge ${r.status_pembayaran === 'Lunas' ? 'status-ok' : 'status-warn'}" style="margin-top:4px;">${escapeHtml(r.status_pembayaran)}</span>
        </td>
      </tr>
    `).join('');
    footerEl.innerHTML = `
      <span>Menampilkan <strong>${rows.length}</strong> transaksi penjualan</span>
      <span>Total Omzet: <strong style="font-family:var(--font-display);font-size:20px;color:var(--paint-kuning);">${fmtRp(totalBayar)}</strong></span>
    `;
  } else if (type === 'stok') {
    const totalAset = rows.reduce((s, r) => s + Number(r.nilai_aset_stok || 0), 0);
    const totalStok = rows.reduce((s, r) => s + Number(r.stok || 0), 0);
    const menipis = rows.filter(r => Number(r.stok) <= 5).length;
    const aman = rows.length - menipis;

    infoEl.innerHTML = `Menghitung total nilai uang barang yang tersimpan di gudang serta memberi tanda produk mana yang harus segera di-restock.`;
    renderReportCards([
      { label: 'Total Nilai Aset Gudang', value: fmtRp(totalAset), color: 'var(--paint-biru)' },
      { label: 'Total Sisa Stok', value: `${totalStok} unit` },
      { label: 'Stok Kondisi Aman', value: `${aman} produk`, color: 'var(--success)' },
      { label: 'Perlu Segera Restock', value: `${menipis} produk`, color: 'var(--paint-merah)' },
    ]);

    head.innerHTML = `<tr>
      <th>Kode</th><th>Produk Cat</th><th>Warna &amp; Kemasan</th><th>Sisa Stok</th>
      <th>Harga Beli</th><th>Harga Jual</th><th>Nilai Aset Stok</th><th>Kondisi</th>
    </tr>`;
    body.innerHTML = rows.map(r => {
      const isLow = Number(r.stok) <= 5;
      return `
        <tr>
          <td><strong>${escapeHtml(r.kode_cat)}</strong></td>
          <td><strong>${escapeHtml(r.nama_cat)}</strong><br><small style="color:var(--ink-muted);">${escapeHtml(r.merek)} · ${escapeHtml(r.jenis_cat)}</small></td>
          <td>${escapeHtml(r.warna)} (${escapeHtml(r.ukuran_kemasan)})</td>
          <td><strong>${r.stok} ${escapeHtml(r.satuan)}</strong></td>
          <td>${fmtRp(r.harga_beli)}</td>
          <td>${fmtRp(r.harga_jual)}</td>
          <td><strong>${fmtRp(r.nilai_aset_stok)}</strong></td>
          <td><span class="status-badge ${isLow ? 'status-bad' : 'status-ok'}">${isLow ? 'Stok Menipis' : 'Stok Aman'}</span></td>
        </tr>
      `;
    }).join('');
    footerEl.innerHTML = `
      <span>Total <strong>${rows.length}</strong> varian cat di gudang</span>
      <span>Total Nilai Aset: <strong style="font-family:var(--font-display);font-size:20px;color:var(--paint-kuning);">${fmtRp(totalAset)}</strong></span>
    `;
  } else if (type === 'pembelian') {
    const validRows = rows.filter(r => r.status_penerimaan !== 'Batal');
    const totalBelanja = validRows.reduce((s, r) => s + Number(r.total_harga || 0), 0);
    const totalMasuk = validRows.reduce((s, r) => s + Number(r.jumlah_masuk || 0), 0);
    const diterima = rows.filter(r => r.status_penerimaan === 'Diterima').length;
    const proses = rows.filter(r => r.status_penerimaan === 'Proses').length;

    infoEl.innerHTML = `<strong>Periode: ${label}</strong> · Riwayat pengeluaran belanja stok dari supplier resmi (tidak termasuk status Batal).`;
    renderReportCards([
      { label: 'Total Belanja Restock', value: fmtRp(totalBelanja) },
      { label: 'Total Barang Masuk', value: `${totalMasuk} unit` },
      { label: 'Sudah Diterima', value: `${diterima} transaksi`, color: 'var(--success)' },
      { label: 'Dalam Pengiriman', value: `${proses} transaksi`, color: 'var(--paint-merah)' },
    ]);

    head.innerHTML = `<tr>
      <th>ID Beli</th><th>Tanggal</th><th>Supplier</th><th>Produk Cat</th>
      <th>Qty Masuk</th><th>Harga Beli / Unit</th><th>Total Harga</th><th>Status</th>
    </tr>`;
    body.innerHTML = rows.map(r => `
      <tr>
        <td><strong>#${r.id_pembelian}</strong></td>
        <td>${fmtDate(r.tanggal_pembelian)}</td>
        <td><strong>${escapeHtml(r.nama_supplier)}</strong><br><small style="color:var(--ink-muted);">PIC: ${escapeHtml(r.kontak_person)}</small></td>
        <td>${escapeHtml(r.nama_cat)}<br><small style="color:var(--ink-muted);">${escapeHtml(r.merek)} (${escapeHtml(r.kode_cat)})</small></td>
        <td>${r.jumlah_masuk}</td>
        <td>${fmtRp(r.harga_beli_satuan)}</td>
        <td><strong>${fmtRp(r.total_harga)}</strong></td>
        <td><span class="status-badge ${r.status_penerimaan === 'Diterima' ? 'status-ok' : (r.status_penerimaan === 'Proses' ? 'status-warn' : 'status-bad')}">${escapeHtml(r.status_penerimaan)}</span></td>
      </tr>
    `).join('');
    footerEl.innerHTML = `
      <span>Total <strong>${rows.length}</strong> transaksi pembelian</span>
      <span>Total Belanja Supplier: <strong style="font-family:var(--font-display);font-size:20px;color:var(--paint-kuning);">${fmtRp(totalBelanja)}</strong></span>
    `;
  }
}

function exportReportCsv() {
  const rows = state.reportExportRows;
  if (!rows || !rows.length) {
    showToast('Tidak ada data laporan untuk diunduh');
    return;
  }
  const cols = Object.keys(rows[0]);
  const csv = [
    cols.join(','),
    ...rows.map(r => cols.map(c => `"${String(r[c] ?? '').replace(/"/g, '""')}"`).join(','))
  ].join('\n');
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = `laporan_${state.activeReport}_${state.reportFileTag || 'all'}.csv`;
  a.click();
}

// =========================================================================
// INIT & FORM HANDLERS
// =========================================================================
document.addEventListener('DOMContentLoaded', async () => {
  const togglePwBtn = document.getElementById('togglePwBtn');
  const loginPwInput = document.getElementById('loginPw');
  togglePwBtn.addEventListener('click', () => {
    const isPw = loginPwInput.type === 'password';
    loginPwInput.type = isPw ? 'text' : 'password';
    togglePwBtn.textContent = isPw ? 'Tutup' : 'Lihat';
  });

  document.getElementById('adminLoginForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const errBox = document.getElementById('loginErrorBox');
    errBox.classList.remove('show');
    const submitBtn = document.getElementById('loginSubmitBtn');
    submitBtn.disabled = true;
    submitBtn.textContent = 'Memeriksa...';
    try {
      const res = await fetchJson('/api/admin/login', {
        method: 'POST',
        body: JSON.stringify({
          id: document.getElementById('loginId').value.trim(),
          password: loginPwInput.value,
        }),
      });
      sessionStorage.setItem(ADMIN_TOKEN_KEY, res.token);
      e.target.reset();
      showAdminWorkspace();
      await loadAll();
      showToast('Selamat datang, Admin!');
    } catch (err) {
      errBox.textContent = err.message;
      errBox.classList.add('show');
    } finally {
      submitBtn.disabled = false;
      submitBtn.textContent = 'Masuk ke Dashboard →';
    }
  });

  document.getElementById('logoutBtn').addEventListener('click', async () => {
    try {
      await fetchJson('/api/admin/logout', { method: 'POST' });
    } catch (_) {}
    sessionStorage.removeItem(ADMIN_TOKEN_KEY);
    showLoginScreen();
    showToast('Anda telah keluar dari Portal Admin');
  });

  if (getAdminToken()) {
    try {
      await fetchJson('/api/admin/session');
      showAdminWorkspace();
      await loadAll();
    } catch (_) {
      showLoginScreen();
    }
  } else {
    showLoginScreen();
  }

  window.addEventListener('focus', () => {
    if (getAdminToken()) loadAll({ silent: true }).catch(() => {});
  });
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible' && getAdminToken()) {
      loadAll({ silent: true }).catch(() => {});
    }
  });

  document.getElementById('adminCatSearch').addEventListener('input', renderCat);
  document.getElementById('adminCatJenisFilter').addEventListener('change', renderCat);
  document.getElementById('adminPelangganSearch').addEventListener('input', renderPelanggan);
  document.getElementById('adminSupplierSearch').addEventListener('input', renderSupplier);
  document.getElementById('adminPenjualanSearch').addEventListener('input', renderPenjualan);
  document.getElementById('penjualanStatusFilter').addEventListener('change', renderPenjualan);
  document.getElementById('pembelianStatusFilter').addEventListener('change', renderPembelian);
  document.getElementById('returStatusFilter').addEventListener('change', renderRetur);
  document.getElementById('exportCsvBtn').addEventListener('click', exportReportCsv);
  document.getElementById('printReportBtn').addEventListener('click', () => window.print());

  document.querySelectorAll('#adminSidebar .admin-nav-btn').forEach(btn => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('#adminSidebar .admin-nav-btn').forEach(b => b.classList.remove('active'));
      btn.classList.add('active');
      document.querySelectorAll('.tab-view').forEach(v => v.style.display = 'none');
      document.getElementById(`tab-${btn.dataset.tab}`).style.display = 'block';
    });
  });

  document.querySelectorAll('#reportSubTabs .switcher-pill').forEach(btn => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('#reportSubTabs .switcher-pill').forEach(b => b.classList.remove('active'));
      btn.classList.add('active');
      loadReport(btn.dataset.rep);
    });
  });

  const monthSel = document.getElementById('reportMonthSelect');
  if (monthSel) monthSel.addEventListener('change', () => loadReport(state.activeReport));

  const yearInp = document.getElementById('reportYearInput');
  if (yearInp) {
    yearInp.addEventListener('input', () => {
      const v = yearInp.value.trim();
      if (v === '' || /^\d{4}$/.test(v)) {
        loadReport(state.activeReport);
      }
    });
    yearInp.addEventListener('change', () => loadReport(state.activeReport));
  }

  document.getElementById('resetReportFilterBtn').addEventListener('click', () => {
    document.getElementById('reportMonthSelect').value = '';
    document.getElementById('reportYearInput').value = '';
    loadReport(state.activeReport);
  });

  document.getElementById('pjAddItemBtn').addEventListener('click', () => {
    const nextCat = state.cat.find(c => !posRows.some(r => String(r.id_cat) === String(c.id_cat))) || state.cat[0];
    if (!nextCat) return;
    posRows.push({ id_cat: nextCat.id_cat, jumlah: 1 });
    renderPosItems();
  });
  document.getElementById('pbQty').addEventListener('input', updatePembelianEstimate);
  document.getElementById('pbHarga').addEventListener('input', updatePembelianEstimate);

  document.getElementById('catPhotoFile').addEventListener('change', async (e) => {
    const file = e.target.files[0];
    if (!file) return;
    try {
      showToast('Mengunggah foto cat...');
      const url = await uploadImageFile(file);
      document.getElementById('catFotoUrl').value = url;
      document.getElementById('catPhotoPreview').src = url;
      syncPresetChips('');
      showToast('Foto cat berhasil diunggah');
    } catch (err) {
      showToast(err.message);
    }
  });

  function syncPreviewWithHex(hex) {
    setCatBgColor(hex);
    const curFoto = document.getElementById('catFotoUrl').value;
    if (!curFoto || !curFoto.startsWith('/assets/uploads/')) {
      const img = COLOR_IMAGE_MAP[hex.toLowerCase()];
      if (img) {
        document.getElementById('catFotoUrl').value = img;
        document.getElementById('catPhotoPreview').src = img;
        syncPresetChips(img);
      }
    }
  }

  document.getElementById('catBgColor').addEventListener('input', (e) => syncPreviewWithHex(e.target.value));
  document.getElementById('catBgColorHex').addEventListener('input', (e) => {
    if (/^#[0-9a-fA-F]{6}$/.test(e.target.value)) {
      syncPreviewWithHex(e.target.value);
    }
  });
  document.querySelectorAll('#catBgSwatches .color-swatch-btn').forEach(btn => {
    btn.addEventListener('click', () => syncPreviewWithHex(btn.dataset.color.toLowerCase()));
  });
  document.getElementById('catWarna').addEventListener('input', (e) => {
    const hex = getColorHex(e.target.value);
    setCatBgColor(hex);
    const curFoto = document.getElementById('catFotoUrl').value;
    if (!curFoto || !curFoto.startsWith('/assets/uploads/')) {
      const img = COLOR_IMAGE_MAP[hex];
      if (img) {
        document.getElementById('catFotoUrl').value = img;
        document.getElementById('catPhotoPreview').src = img;
        syncPresetChips(img);
      }
    }
  });

  document.getElementById('catForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('catId').value;
    const payload = {
      kode_cat: document.getElementById('catKode').value,
      nama_cat: document.getElementById('catNama').value,
      merek: document.getElementById('catMerek').value,
      jenis_cat: document.getElementById('catJenis').value,
      warna: document.getElementById('catWarna').value,
      ukuran_kemasan: document.getElementById('catUkuran').value,
      satuan: document.getElementById('catSatuan').value,
      harga_beli: document.getElementById('catHrgBeli').value,
      harga_jual: document.getElementById('catHrgJual').value,
      stok: document.getElementById('catStok').value,
      foto_url: document.getElementById('catFotoUrl').value,
      bg_color: document.getElementById('catBgColor').value,
    };
    try {
      await fetchJson(id ? `/api/cat/${id}` : '/api/cat', { method: id ? 'PUT' : 'POST', body: JSON.stringify(payload) });
      closeModal('catModal');
      showToast('Data cat tersimpan');
      loadAll();
    } catch (err) { showToast(err.message); }
  });

  document.getElementById('pelangganForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('plgId').value;
    const payload = {
      nama_pelanggan: document.getElementById('plgNama').value,
      jenis_pelanggan: document.getElementById('plgJenis').value,
      no_telepon: document.getElementById('plgTelp').value,
      alamat: document.getElementById('plgAlamat').value,
    };
    try {
      await fetchJson(id ? `/api/pelanggan/${id}` : '/api/pelanggan', { method: id ? 'PUT' : 'POST', body: JSON.stringify(payload) });
      closeModal('pelangganModal');
      showToast('Data pelanggan tersimpan');
      loadAll();
    } catch (err) { showToast(err.message); }
  });

  document.getElementById('supplierForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('supId').value;
    const payload = {
      nama_supplier: document.getElementById('supNama').value,
      kontak_person: document.getElementById('supKontak').value,
      no_telepon: document.getElementById('supTelp').value,
      alamat: document.getElementById('supAlamat').value,
    };
    try {
      await fetchJson(id ? `/api/supplier/${id}` : '/api/supplier', { method: id ? 'PUT' : 'POST', body: JSON.stringify(payload) });
      closeModal('supplierModal');
      showToast('Data supplier tersimpan');
      loadAll();
    } catch (err) { showToast(err.message); }
  });

  document.getElementById('penjualanForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    if (!posRows.length) { showToast('Tambahkan minimal 1 produk cat'); return; }
    try {
      const items = posRows.map(r => ({
        id_cat: String(r.id_cat),
        jumlah: String(Math.max(1, Number(r.jumlah) || 1)),
      }));
      const res = await fetchJson('/api/penjualan', {
        method: 'POST',
        body: JSON.stringify({
          id_pelanggan: document.getElementById('pjPelanggan').value,
          metode_pembayaran: document.getElementById('pjMetode').value,
          keterangan: document.getElementById('pjKet').value || 'Penjualan Admin POS',
          order_ref: 'ORD-' + String(Date.now()).slice(-6),
          items,
        }),
      });
      closeModal('penjualanModal');
      const idText = Array.isArray(res.ids) && res.ids.length ? res.ids.map(x => `#${x}`).join(', ') : `#${res.id_penjualan}`;
      showToast(`Penjualan ${idText} (${fmtRp(res.total_bayar)}) berhasil disimpan`);
      loadAll();
    } catch (err) { showToast(err.message); }
  });

  document.getElementById('pbCat').addEventListener('change', (e) => {
    const opt = e.target.selectedOptions[0];
    if (opt && opt.dataset.hb) document.getElementById('pbHarga').value = opt.dataset.hb;
    updatePembelianEstimate();
  });

  document.getElementById('pembelianForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      const res = await fetchJson('/api/pembelian', {
        method: 'POST',
        body: JSON.stringify({
          id_supplier: document.getElementById('pbSupplier').value,
          id_cat: document.getElementById('pbCat').value,
          jumlah_masuk: document.getElementById('pbQty').value,
          harga_beli_satuan: document.getElementById('pbHarga').value,
          status_penerimaan: document.getElementById('pbStatus').value,
        }),
      });
      closeModal('pembelianModal');
      showToast(`Pembelian #${res.id_pembelian} (${fmtRp(res.total_harga)}) berhasil dibuat`);
      loadAll();
    } catch (err) { showToast(err.message); }
  });
});

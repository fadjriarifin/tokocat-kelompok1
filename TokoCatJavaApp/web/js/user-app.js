const DEFAULT_PALETTE = ['#e23e2b', '#3855c7', '#f4d23c', '#4da852', '#fbf5ea', '#1d1a16', '#7c4dff', '#1f9d8b'];

const WHY_SLIDES = [
  {
    metric: '100%',
    sub: 'tahan cuaca tropis',
    color: '#f4d23c',
    heading: 'Siap hadapi panas terik & hujan deras.',
    body: 'Diformulasikan khusus untuk iklim Indonesia agar dinding luar tidak mudah pudar, berjamur, atau mengelupas.',
    closing: 'Pigmen murni, daya tutup rapat, dan ketahanan warna. Itu saja yang Anda butuhkan.',
  },
  {
    metric: '0 Bau',
    sub: 'rendah VOC & cepat kering',
    color: '#5db35a',
    heading: 'Ruangan langsung nyaman ditempati.',
    body: 'Kadar VOC sangat rendah sehingga aman untuk kamar anak maupun ruang keluarga tanpa bau menyengat berkepanjangan.',
    closing: 'Dinding segar dalam hitungan jam, bukan berhari-hari.',
  },
  {
    metric: '2x',
    sub: 'daya tutup lebih rapat',
    color: '#e23e2b',
    heading: 'Hemat cat, hemat tenaga tukang.',
    body: 'Konsentrasi pigmen tinggi membuat warna menutup sempurna hanya dalam dua lapis kuas atau roll.',
    closing: 'Lebih sedikit lapisan berarti lebih cepat selesai dan lebih hemat biaya.',
  },
  {
    metric: 'Live',
    sub: 'terhubung ke gudang',
    color: '#4f5fc4',
    heading: 'Stok & harga selalu akurat.',
    body: 'Setiap pesanan langsung terhubung ke database MySQL toko kami melalui server Java secara real-time.',
    closing: 'Apa yang Anda lihat di layar adalah stok nyata yang siap dikirim hari ini.',
  },
];

let allPaints = [];
let stageItems = [];
let lastDisplayedOrders = [];
let activeOrderSearchName = '';
let activeOrderSearchJenis = '';
let heroIdx = 0;
let currentScrollStep = -1;
let activeCategory = 'Semua';
let searchQuery = '';
let cart = [];

const fmtRp = (n) => 'Rp ' + Number(n || 0).toLocaleString('id-ID');
const fmtDate = (val) => {
  if (!val) return '-';
  const d = new Date(String(val).replace(' ', 'T'));
  if (isNaN(d.getTime())) return String(val).slice(0, 16);
  return d.toLocaleDateString('id-ID', { day: '2-digit', month: 'short', year: 'numeric' }) +
    ', ' + d.toLocaleTimeString('id-ID', { hour: '2-digit', minute: '2-digit' });
};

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
  if (c.includes('navy')) return '#1e2d6b';
  if (c.includes('biru')) return '#3855c7';
  if (c.includes('emas') || c.includes('amber')) return '#f7a41d';
  if (c.includes('kuning')) return '#f4d23c';
  if (c.includes('hijau')) return '#4da852';
  if (c.includes('tosca') || c.includes('teal')) return '#1f9d8b';
  if (c.includes('ungu')) return '#7c4dff';
  if (c.includes('pink')) return '#f07c8e';
  if (c.includes('coklat')) return '#7a4b2a';
  if (c.includes('krem')) return '#e8d5b5';
  if (c.includes('abu')) return '#646b75';
  if (c.includes('putih')) return '#fbf5ea';
  if (c.includes('hitam')) return '#1d1a16';
  return '#e23e2b';
}

function isLightHex(hex = '#e23e2b') {
  const clean = hex.replace('#', '');
  if (clean.length !== 6) return false;
  const r = parseInt(clean.slice(0, 2), 16);
  const g = parseInt(clean.slice(2, 4), 16);
  const b = parseInt(clean.slice(4, 6), 16);
  return (0.299 * r + 0.587 * g + 0.114 * b) > 175;
}

function adjustHex(hex, delta) {
  const clean = hex.replace('#', '');
  if (clean.length !== 6) return hex;
  const clamp = (n) => Math.max(0, Math.min(255, n));
  const r = clamp(parseInt(clean.slice(0, 2), 16) + delta);
  const g = clamp(parseInt(clean.slice(2, 4), 16) + delta);
  const b = clamp(parseInt(clean.slice(4, 6), 16) + delta);
  return '#' + [r, g, b].map(v => v.toString(16).padStart(2, '0')).join('');
}

function buildShadeGradient(hex) {
  return `linear-gradient(155deg, ${adjustHex(hex, 22)} 0%, ${adjustHex(hex, -28)} 100%)`;
}

function getPaintImage(paint) {
  if (paint && paint.foto_url) {
    return paint.foto_url;
  }
  const bg = ((paint && paint.bg_color) || '').toLowerCase();
  if (COLOR_IMAGE_MAP[bg]) return COLOR_IMAGE_MAP[bg];
  const hex = getColorHex((paint && (paint.displayColor || paint.warna)) || '');
  return COLOR_IMAGE_MAP[hex] || '/assets/images/cat-merah.jpg';
}

function buildStageItems() {
  stageItems = allPaints.map((paint, idx) => {
    const rawBg = (paint.bg_color && /^#[0-9a-fA-F]{6}$/.test(paint.bg_color))
      ? paint.bg_color
      : (paint.warna ? getColorHex(paint.warna) : DEFAULT_PALETTE[idx % DEFAULT_PALETTE.length]);
    return {
      key: (paint.warna || paint.nama_cat || 'cat').toLowerCase(),
      label: paint.warna || paint.nama_cat,
      hex: rawBg,
      hexUpper: rawBg.toUpperCase(),
      lightBg: isLightHex(rawBg),
      cardGradient: buildShadeGradient(rawBg),
      img: getPaintImage(paint),
      product: paint,
      desc: `${paint.merek} · ${paint.jenis_cat} (${paint.ukuran_kemasan}) — hasil akhir halus merata dengan daya tutup maksimal.`,
      finish: `${paint.jenis_cat} · ${paint.ukuran_kemasan}`,
    };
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

async function fetchJson(url, opts = {}) {
  const res = await fetch(url, {
    headers: { 'Content-Type': 'application/json' },
    ...opts,
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || 'Terjadi kesalahan server');
  return data;
}

// =========================================================================
// FRAMER STICKY SCROLL STAGE (HERO + WARNA CAT DINAMIS DARI DATABASE)
// =========================================================================
let canElements = [];

function initStageCans() {
  const track = document.getElementById('koleksi');
  const stage = document.getElementById('heroStage');
  const dotsWrap = document.getElementById('heroDots');
  const vDotsWrap = document.getElementById('verticalColorDots');

  if (!stageItems.length) {
    stage.innerHTML = '';
    dotsWrap.innerHTML = '';
    vDotsWrap.innerHTML = '';
    return;
  }

  if (heroIdx >= stageItems.length) heroIdx = 0;
  track.style.height = `${Math.max(360, (stageItems.length + 1) * 75)}vh`;

  stage.innerHTML = '';
  canElements = stageItems.map((item, i) => {
    const product = item.product;
    const card = document.createElement('div');
    card.className = 'hero-can-card';
    card.style.backgroundColor = item.hex;
    card.innerHTML = `
      <img src="${item.img}" alt="${product.nama_cat} - ${item.label}">
      <div class="hero-can-label">
        <span class="hero-can-name">${item.label}</span>
        <strong class="hero-can-price">${fmtRp(product.harga_jual)}</strong>
      </div>
    `;
    card.addEventListener('click', () => {
      if (heroIdx === i && window.scrollY < track.offsetTop + 40) {
        scrollToColorStop(i);
      } else {
        heroIdx = i;
        updateScrollStage();
      }
    });
    stage.appendChild(card);
    return card;
  });

  dotsWrap.innerHTML = stageItems.map((c, i) =>
    `<button class="hero-dot ${i === heroIdx ? 'active' : ''}" data-idx="${i}" aria-label="${c.label}"></button>`
  ).join('');
  dotsWrap.querySelectorAll('.hero-dot').forEach(btn => {
    btn.addEventListener('click', () => {
      heroIdx = Number(btn.dataset.idx);
      updateScrollStage();
    });
  });

  vDotsWrap.innerHTML = stageItems.map((c, i) =>
    `<button class="v-dot ${i === 0 ? 'active' : ''}" style="background:${c.hex};" data-idx="${i}" title="${c.label}" aria-label="Loncat ke ${c.label}"></button>`
  ).join('');
  vDotsWrap.querySelectorAll('.v-dot').forEach(btn => {
    btn.addEventListener('click', () => scrollToColorStop(Number(btn.dataset.idx)));
  });
}

function scrollToColorStop(idx) {
  const track = document.getElementById('koleksi');
  const maxScroll = track.offsetHeight - window.innerHeight;
  const count = Math.max(1, stageItems.length);
  const targetProgress = 0.18 + ((idx + 0.35) / count) * 0.80;
  window.scrollTo({
    top: track.offsetTop + maxScroll * Math.min(0.98, targetProgress),
    behavior: 'smooth',
  });
}

function updateSpotlightContent(idx) {
  if (!stageItems.length) return;
  const col = stageItems[idx];
  const product = col.product;
  const numStr = String(idx + 1).padStart(2, '0');

  document.getElementById('stageMarquee').textContent = col.key;
  document.getElementById('pinIndex').textContent = `${numStr} — ${product.merek.toUpperCase()} · ${col.label.toUpperCase()}`;
  document.getElementById('pinTitle').textContent = col.key;
  document.getElementById('pinDesc').textContent = col.desc;

  document.getElementById('pinSpecs').innerHTML = `
    <span class="pin-spec-pill">${product.nama_cat}</span>
    <span class="pin-spec-pill">${col.finish}</span>
    <span class="pin-spec-pill">Stok: ${product.stok} ${product.satuan}</span>
  `;
  document.getElementById('pinPrice').textContent = fmtRp(product.harga_jual);
  document.getElementById('pinAddBtn').onclick = () => addToCart(product.id_cat, col.label);

  const card = document.getElementById('pureColorCard');
  card.style.background = col.cardGradient;
  document.getElementById('pureColorChip').textContent = `PALET WARNA MURNI · ${numStr}`;
  document.getElementById('pureColorName').textContent = col.label;
  document.getElementById('pureColorHex').textContent = col.hexUpper;

  document.querySelectorAll('#verticalColorDots .v-dot').forEach((d, i) => {
    d.classList.toggle('active', i === idx);
  });
}

function updateScrollStage() {
  if (!stageItems.length) return;
  const track = document.getElementById('koleksi');
  const pin = document.getElementById('stagePin');
  const heroUi = document.getElementById('heroUiLayer');
  const spotlightLayer = document.getElementById('spotlightPinLayer');
  const stageCansLayer = document.getElementById('heroStage');
  const marquee = document.getElementById('stageMarquee');
  const vDots = document.getElementById('verticalColorDots');
  const progWrap = document.getElementById('scrollProgressWrap');
  const progFill = document.getElementById('scrollProgressFill');
  const stepLabel = document.getElementById('scrollStepLabel');

  const count = stageItems.length;
  const maxScroll = Math.max(1, track.offsetHeight - window.innerHeight);
  const rawY = window.scrollY - track.offsetTop;
  const progress = Math.max(0, Math.min(1, rawY / maxScroll));

  const inSpotlight = progress >= 0.14;
  const blend = Math.max(0, Math.min(1, (progress - 0.04) / 0.12));

  let activeIdx = heroIdx;
  if (inSpotlight) {
    const spotProgress = Math.max(0, Math.min(0.999, (progress - 0.14) / 0.86));
    activeIdx = Math.min(count - 1, Math.floor(spotProgress * count));
  }
  if (activeIdx !== currentScrollStep) {
    currentScrollStep = activeIdx;
    updateSpotlightContent(activeIdx);
  }

  const col = stageItems[activeIdx];
  const product = col.product;
  const totalStr = String(count).padStart(2, '0');
  const curStr = String(activeIdx + 1).padStart(2, '0');

  pin.style.backgroundImage = 'none';
  pin.style.backgroundColor = col.hex;
  pin.classList.toggle('is-light-bg', col.lightBg);
  document.getElementById('brandDot').style.backgroundColor = col.hex === '#fbf5ea' ? '#1d1a16' : col.hex;

  heroUi.style.opacity = String(1 - blend);
  heroUi.style.pointerEvents = blend > 0.6 ? 'none' : 'auto';
  document.getElementById('heroActiveName').textContent = col.key;
  document.getElementById('heroActiveMeta').textContent = `${curStr} / ${totalStr} · ${product.nama_cat}`;
  document.querySelectorAll('#heroDots .hero-dot').forEach((d, i) => {
    d.classList.toggle('active', i === activeIdx);
  });

  spotlightLayer.classList.toggle('active', inSpotlight);
  stageCansLayer.classList.toggle('in-spotlight', blend >= 0.5);
  vDots.classList.toggle('visible', inSpotlight);
  progWrap.classList.toggle('visible', inSpotlight);

  if (inSpotlight) {
    const spotNorm = Math.max(0, Math.min(1, (progress - 0.14) / 0.86));
    progFill.style.width = `${spotNorm * 100}%`;
    stepLabel.textContent = `${curStr} / ${totalStr} · ${col.label}`;
    const marqueeX = 12 - (spotNorm * 40);
    marquee.style.opacity = col.lightBg ? '0.07' : '0.14';
    marquee.style.transform = `translateY(-54%) translateX(${marqueeX}%)`;
    document.getElementById('pureColorGloss').style.transform = `translateY(${(spotNorm - 0.5) * 28}px)`;
  } else {
    marquee.style.opacity = '0';
  }

  const vw = window.innerWidth;
  const vh = window.innerHeight;
  const canSpread = vw >= 1200 ? 170 : (vw >= 960 ? 142 : (vw >= 680 ? 116 : 74));
  const heroOffsetY = vw > 640 ? Math.round(Math.max(18, Math.min(40, vh * 0.05))) : 16;
  const spotX = vw > 1080 ? Math.round(Math.min(140, Math.max(58, vw * 0.08))) : (vw <= 640 ? 96 : 110);
  const spotYBase = vw > 1080 ? 0 : Math.round(-vh * 0.16);
  const spotScale = vw > 1080 ? Math.min(1.08, Math.max(0.84, vh / 720)) : (vw > 640 ? 0.8 : 0.56);

  canElements.forEach((card, i) => {
    let offset = i - activeIdx;
    if (offset > count / 2) offset -= count;
    if (offset < -count / 2) offset += count;
    const abs = Math.abs(offset);
    card.classList.toggle('is-active-can', i === activeIdx);

    if (blend < 0.5) {
      if (abs > 2) {
        card.style.zIndex = 1;
        card.style.opacity = '0';
        card.style.pointerEvents = 'none';
        card.style.transform = `translateX(${offset > 0 ? 400 : -400}px) translateY(${heroOffsetY}px) scale(0.5)`;
      } else {
        const tx = offset * canSpread * (1 - blend);
        const ty = (heroOffsetY + abs * 10) * (1 - blend);
        const rot = offset * (vw < 640 ? 5 : 6.5) * (1 - blend);
        const scale = (1 - abs * 0.14) * (1 - blend * 0.1);
        card.style.zIndex = 20 - abs;
        card.style.opacity = String(1 - blend * (abs === 0 ? 0 : 1));
        card.style.pointerEvents = 'auto';
        card.style.transform = `translateX(${tx}px) translateY(${ty}px) rotate(${rot}deg) scale(${scale})`;
      }
    } else {
      if (i === activeIdx) {
        const subProgress = ((progress - 0.14) / 0.86) * count - activeIdx;
        const bob = Math.sin(subProgress * Math.PI) * -10;
        const rot = -5 + (subProgress - 0.5) * 4;
        card.style.zIndex = 7;
        card.style.opacity = '1';
        card.style.pointerEvents = 'auto';
        card.style.transform = `translateX(${spotX}px) translateY(${spotYBase + bob}px) rotate(${rot}deg) scale(${spotScale})`;
      } else {
        card.style.zIndex = 1;
        card.style.opacity = '0';
        card.style.pointerEvents = 'none';
        card.style.transform = `translateX(0px) scale(0.75)`;
      }
    }
  });
}

// =========================================================================
// COLOR RANGE GRID (SEMUA WARNA & PRODUK TERBARU)
// =========================================================================
function renderColorRange() {
  const grid = document.getElementById('colorRangeGrid');
  grid.innerHTML = stageItems.map((col, idx) => {
    const product = col.product;
    const textColor = col.lightBg ? '#1d1a16' : '#fbf5ea';
    const subOpacity = col.lightBg ? '0.72' : '0.82';
    return `
      <div class="color-range-card" style="background:${col.hex}; color:${textColor};" data-stage-idx="${idx}">
        <div>
          <div style="font-size:11px; font-weight:700; text-transform:uppercase; letter-spacing:0.08em; opacity:${subOpacity};">
            ${String(idx + 1).padStart(2, '0')} · ${col.finish}
          </div>
          <h3 style="font-size:28px; font-weight:800; text-transform:lowercase; margin:6px 0 4px;">${col.key}</h3>
          <div style="font-size:12.5px; opacity:${subOpacity}; margin-bottom:10px;">${product.nama_cat}</div>
        </div>
        <img src="${col.img}" alt="${product.nama_cat} - ${col.label}">
        <div style="display:flex; justify-content:space-between; align-items:center; gap:10px; margin-top:14px;">
          <strong style="font-family:var(--font-display); font-size:20px; white-space:nowrap;">
            ${fmtRp(product.harga_jual)}
          </strong>
          <button class="pill-btn ${col.lightBg ? 'pill-btn-dark' : 'pill-btn-cream'}"
            style="padding:7px 14px; font-size:12px; white-space:nowrap;"
            onclick="event.stopPropagation(); addToCart(${product.id_cat})">
            + Pilih
          </button>
        </div>
      </div>
    `;
  }).join('');

  grid.querySelectorAll('.color-range-card').forEach(card => {
    card.addEventListener('click', () => {
      scrollToColorStop(Number(card.dataset.stageIdx));
    });
  });
}

// =========================================================================
// WHY SLIDES
// =========================================================================
let whyIdx = 0;
function triggerSwapAnim(el) {
  if (!el) return;
  el.classList.remove('animate-swap');
  void el.offsetWidth;
  el.classList.add('animate-swap');
}

function renderWhy() {
  const s = WHY_SLIDES[whyIdx];
  document.getElementById('whyCounter').textContent = `${String(whyIdx + 1).padStart(2, '0')} / 04`;
  const metricEl = document.getElementById('whyMetric');
  metricEl.textContent = s.metric;
  metricEl.style.color = s.color;
  document.getElementById('whyMetricSub').textContent = s.sub;
  document.getElementById('whyHeading').textContent = s.heading;
  document.getElementById('whyBody').textContent = s.body;
  document.getElementById('whyClosing').textContent = s.closing;
  triggerSwapAnim(document.getElementById('whyCard'));
  document.querySelectorAll('.why-tab').forEach((tab, i) => {
    tab.classList.toggle('active', i === whyIdx);
  });
}

// =========================================================================
// CATALOG GRID
// =========================================================================
function renderCatalog() {
  const grid = document.getElementById('productGrid');
  const filtered = allPaints.filter(p => {
    const matchCat = activeCategory === 'Semua' || p.jenis_cat === activeCategory;
    const q = searchQuery.toLowerCase();
    const matchQ = !q ||
      p.nama_cat.toLowerCase().includes(q) ||
      p.merek.toLowerCase().includes(q) ||
      p.warna.toLowerCase().includes(q) ||
      p.kode_cat.toLowerCase().includes(q);
    return matchCat && matchQ;
  });

  if (!filtered.length) {
    grid.innerHTML = `<div style="grid-column:1/-1; padding:40px; text-align:center; color:var(--ink-muted);">Tidak ada produk cat yang cocok dengan pencarian Anda.</div>`;
    return;
  }

  grid.innerHTML = filtered.map(p => {
    const lowStock = Number(p.stok) <= 5;
    const outOfStock = Number(p.stok) <= 0;
    const cardBg = (p.bg_color && /^#[0-9a-fA-F]{6}$/.test(p.bg_color)) ? p.bg_color : getColorHex(p.warna);
    return `
      <article class="product-card">
        <div class="product-card-media" style="background:${cardBg};">
          <img src="${getPaintImage(p)}" alt="${p.nama_cat}">
          <span class="product-stock-pill ${lowStock ? 'low' : ''}">
            ${outOfStock ? 'Stok Habis' : `Stok: ${p.stok} ${p.satuan}`}
          </span>
        </div>
        <div class="product-card-body">
          <div class="product-brand">${p.merek} · ${p.jenis_cat}</div>
          <h3 class="product-name">${p.nama_cat}</h3>
          <div class="product-meta">
            <span class="product-color-dot" style="background:${cardBg};"></span>
            <span>Warna: <strong>${p.warna}</strong> · ${p.ukuran_kemasan}</span>
          </div>
          <div class="product-footer">
            <div class="product-price">${fmtRp(p.harga_jual)}</div>
            <button class="pill-btn pill-btn-dark" ${outOfStock ? 'disabled style="opacity:0.4;cursor:not-allowed;"' : ''} onclick="addToCart(${p.id_cat})">
              + Keranjang
            </button>
          </div>
        </div>
      </article>
    `;
  }).join('');
}

// =========================================================================
// CART & CHECKOUT
// =========================================================================
function getCartQtyForCat(idCat) {
  return cart
    .filter(c => Number(c.id_cat) === Number(idCat))
    .reduce((sum, c) => sum + Number(c.qty || 0), 0);
}

window.addToCart = (idCat, chosenColor = null) => {
  const paint = allPaints.find(p => Number(p.id_cat) === Number(idCat));
  if (!paint || Number(paint.stok) <= 0) {
    showToast('Stok produk ini sedang habis.');
    return;
  }
  if (getCartQtyForCat(paint.id_cat) >= Number(paint.stok)) {
    showToast(`Maksimal stok tersedia (${paint.stok} ${paint.satuan}).`);
    return;
  }
  const fromColorRange = Boolean(chosenColor);
  const displayColor = chosenColor || paint.warna;
  const existing = cart.find(c => c.id_cat === paint.id_cat && c.displayColor === displayColor && c.fromColorRange === fromColorRange);
  if (existing) {
    existing.qty += 1;
  } else {
    cart.push({ ...paint, displayColor, fromColorRange, qty: 1 });
  }
  renderCart();
  showToast(`${paint.nama_cat} (${displayColor}) ditambahkan ke keranjang`);
};

window.updateCartQty = (idx, delta) => {
  const item = cart[idx];
  if (!item) return;
  const nextQty = item.qty + delta;
  if (nextQty <= 0) {
    cart.splice(idx, 1);
  } else if (delta > 0 && getCartQtyForCat(item.id_cat) >= Number(item.stok)) {
    showToast(`Maksimal stok tersedia (${item.stok} ${item.satuan}).`);
  } else {
    item.qty = nextQty;
  }
  renderCart();
};

function renderCart() {
  const totalCount = cart.reduce((sum, i) => sum + i.qty, 0);
  const totalPrice = cart.reduce((sum, i) => sum + i.qty * Number(i.harga_jual), 0);
  document.getElementById('cartCount').textContent = totalCount;
  document.getElementById('cartTotal').textContent = fmtRp(totalPrice);

  const wrap = document.getElementById('cartItems');
  renderPaymentPreview();
  if (!cart.length) {
    paymentState.cashPaid = 0;
    wrap.innerHTML = `<p style="color:var(--ink-muted); padding:24px 0;">Keranjang masih kosong. Pilih warna cat untuk mulai memesan.</p>`;
    return;
  }

  wrap.innerHTML = cart.map((item, idx) => {
    const swatchHex = getColorHex(item.displayColor);
    const imgSrc = getPaintImage(item);
    const unitHarga = Number(item.harga_jual || 0);
    const lineTotal = item.qty * unitHarga;
    return `
      <div style="display:flex; gap:12px; align-items:center; padding:12px; border:1px solid var(--hairline); border-radius:16px; background:var(--cream-soft);">
        <img src="${imgSrc}" alt="${item.nama_cat} ${item.displayColor}" style="width:58px; height:68px; object-fit:cover; border-radius:12px; border:1px solid var(--hairline);">
        <div style="flex:1; min-width:0;">
          <div style="font-weight:700; font-size:14px; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${item.nama_cat}</div>
          <div style="display:flex; align-items:center; gap:6px; font-size:12px; color:var(--ink-muted); margin-top:3px; flex-wrap:wrap;">
            <span style="width:11px; height:11px; border-radius:50%; background:${swatchHex}; border:1px solid rgba(29,26,22,0.25); display:inline-block; flex-shrink:0;"></span>
            <span>Warna: <strong style="color:var(--ink);">${item.displayColor}</strong> · ${fmtRp(unitHarga)}</span>
          </div>
          <div style="font-size:12px; color:var(--ink); margin-top:3px; font-weight:700;">
            Subtotal: ${fmtRp(lineTotal)}
          </div>
        </div>
        <div style="display:flex; align-items:center; gap:8px;">
          <button class="arrow-btn" style="width:28px;height:28px;font-size:14px;border-color:var(--hairline);" onclick="updateCartQty(${idx}, -1)">-</button>
          <strong style="min-width:18px; text-align:center;">${item.qty}</strong>
          <button class="arrow-btn" style="width:28px;height:28px;font-size:14px;border-color:var(--hairline);" onclick="updateCartQty(${idx}, 1)">+</button>
        </div>
      </div>
    `;
  }).join('');
}

const BANK_ACCOUNTS = {
  BCA: { label: 'BCA', full: 'Bank Central Asia (BCA)', va: '8801 0812 3456 7890', rek: '5420 8891 23', holder: 'PT TOKOCAT JAYA NUSANTARA' },
  Mandiri: { label: 'Mandiri', full: 'Bank Mandiri', va: '8950 0812 3456 7890', rek: '1240 0098 7651 2', holder: 'PT TOKOCAT JAYA NUSANTARA' },
  BRI: { label: 'BRI', full: 'Bank Rakyat Indonesia (BRI)', va: '8881 0812 3456 7890', rek: '0341 0100 2291 508', holder: 'PT TOKOCAT JAYA NUSANTARA' },
  BNI: { label: 'BNI', full: 'Bank Negara Indonesia (BNI)', va: '8277 0812 3456 7890', rek: '0845 1122 9901', holder: 'PT TOKOCAT JAYA NUSANTARA' },
};

const paymentState = {
  method: 'QRIS',
  bank: 'BCA',
  cashMode: 'Bayar di Kasir Toko',
  cashPaid: 0,
};

let qrisTimerInterval = null;

function getCartTotal() {
  return cart.reduce((sum, i) => sum + i.qty * Number(i.harga_jual), 0);
}

function copyText(text, label) {
  if (navigator.clipboard && navigator.clipboard.writeText) {
    navigator.clipboard.writeText(text).then(() => showToast(`${label} berhasil disalin`));
  } else {
    showToast(`${label}: ${text}`);
  }
}

function buildQrisSvg(seedText) {
  const size = 25;
  const grid = Array.from({ length: size }, () => Array(size).fill(null));
  const placeFinder = (r0, c0) => {
    for (let r = -1; r <= 7; r++) {
      for (let c = -1; c <= 7; c++) {
        const rr = r0 + r;
        const cc = c0 + c;
        if (rr < 0 || cc < 0 || rr >= size || cc >= size) continue;
        if (r === -1 || r === 7 || c === -1 || c === 7) {
          grid[rr][cc] = 0;
        } else if (r === 0 || r === 6 || c === 0 || c === 6 || (r >= 2 && r <= 4 && c >= 2 && c <= 4)) {
          grid[rr][cc] = 1;
        } else {
          grid[rr][cc] = 0;
        }
      }
    }
  };
  placeFinder(0, 0);
  placeFinder(0, size - 7);
  placeFinder(size - 7, 0);

  for (let r = -2; r <= 2; r++) {
    for (let c = -2; c <= 2; c++) {
      const rr = 18 + r;
      const cc = 18 + c;
      grid[rr][cc] = (Math.abs(r) === 2 || Math.abs(c) === 2 || (r === 0 && c === 0)) ? 1 : 0;
    }
  }
  for (let i = 8; i < size - 8; i++) {
    if (grid[6][i] === null) grid[6][i] = i % 2 === 0 ? 1 : 0;
    if (grid[i][6] === null) grid[i][6] = i % 2 === 0 ? 1 : 0;
  }

  let h = 2166136261;
  for (let i = 0; i < seedText.length; i++) {
    h ^= seedText.charCodeAt(i);
    h = Math.imul(h, 16777619) >>> 0;
  }
  const nextBit = () => {
    h ^= h << 13; h >>>= 0;
    h ^= h >>> 17; h >>>= 0;
    h ^= h << 5; h >>>= 0;
    return (h & 1);
  };

  const rects = [];
  const cell = 7;
  const pad = 10;
  for (let r = 0; r < size; r++) {
    for (let c = 0; c < size; c++) {
      const inCenterBadge = r >= 10 && r <= 14 && c >= 10 && c <= 14;
      if (inCenterBadge) continue;
      const val = grid[r][c] !== null ? grid[r][c] : nextBit();
      if (val === 1) {
        rects.push(`<rect x="${pad + c * cell}" y="${pad + r * cell}" width="${cell}" height="${cell}" rx="1.2" fill="#1d1a16"/>`);
      }
    }
  }
  const totalPx = size * cell + pad * 2;
  return `
    <svg width="195" height="195" viewBox="0 0 ${totalPx} ${totalPx}" xmlns="http://www.w3.org/2000/svg" role="img" aria-label="Kode QRIS Pembayaran">
      <rect width="${totalPx}" height="${totalPx}" fill="#ffffff"/>
      ${rects.join('')}
      <rect x="${pad + 10 * cell}" y="${pad + 10 * cell}" width="${5 * cell}" height="${5 * cell}" rx="6" fill="#ffffff" stroke="#e23e2b" stroke-width="2"/>
      <text x="${totalPx / 2}" y="${totalPx / 2 + 4}" text-anchor="middle" font-family="sans-serif" font-size="10" font-weight="800" fill="#e23e2b">QRIS</text>
    </svg>
  `;
}

function renderPaymentPreview() {
  const el = document.getElementById('paymentDetailPreview');
  if (!el) return;
  const total = getCartTotal();
  const method = paymentState.method;

  if (method === 'QRIS') {
    el.innerHTML = `
      <div style="display:flex; justify-content:space-between; align-items:center;">
        <strong>QRIS Instan · TOKOCAT JAYA</strong>
        <span style="font-size:11px; color:var(--success); font-weight:700;">Verifikasi Otomatis</span>
      </div>
      <div style="color:var(--ink-muted);">Kode QRIS dinamis sesuai nominal <strong>${fmtRp(total)}</strong> akan dibuat pada langkah berikutnya.</div>
      <div class="ewallet-strip">
        <span class="ewallet-chip">GoPay</span><span class="ewallet-chip">OVO</span><span class="ewallet-chip">DANA</span>
        <span class="ewallet-chip">ShopeePay</span><span class="ewallet-chip">BCA Mobile</span><span class="ewallet-chip">Livin'</span>
      </div>
    `;
  } else if (method === 'Transfer Bank') {
    const b = BANK_ACCOUNTS[paymentState.bank];
    el.innerHTML = `
      <div style="display:flex; justify-content:space-between; align-items:center;">
        <strong>Pilih Bank Tujuan</strong>
        <span style="font-size:11px; color:var(--ink-muted);">Dicek 24 jam</span>
      </div>
      <div class="bank-pill-row">
        ${Object.keys(BANK_ACCOUNTS).map(k => `
          <button type="button" class="bank-pill ${paymentState.bank === k ? 'active' : ''}" data-bank="${k}">${k}</button>
        `).join('')}
      </div>
      <div style="font-size:12px; color:var(--ink-muted);">
        VA ${b.label}: <strong style="color:var(--ink); font-family:monospace;">${b.va}</strong> · a.n. ${b.holder}
      </div>
    `;
    el.querySelectorAll('[data-bank]').forEach(btn => {
      btn.addEventListener('click', () => {
        paymentState.bank = btn.dataset.bank;
        renderPaymentPreview();
      });
    });
  } else {
    const paid = paymentState.cashPaid > 0 ? paymentState.cashPaid : total;
    const change = Math.max(0, paid - total);
    el.innerHTML = `
      <div style="display:flex; justify-content:space-between; align-items:center;">
        <strong>Pembayaran Tunai (Cash)</strong>
        <span style="font-size:11px; color:var(--success); font-weight:700;">Tanpa Biaya Admin</span>
      </div>
      <div class="bank-pill-row">
        ${['Bayar di Kasir Toko', 'COD (Bayar ke Kurir)'].map(m => `
          <button type="button" class="bank-pill ${paymentState.cashMode === m ? 'active' : ''}" data-cashmode="${m}">${m}</button>
        `).join('')}
      </div>
      <div class="cash-preset-row" style="align-items:center;">
        <span style="font-size:11px; color:var(--ink-muted);">Uang Anda:</span>
        <button type="button" class="bank-pill ${paymentState.cashPaid === 0 ? 'active' : ''}" data-cashamt="0">Uang Pas</button>
        <button type="button" class="bank-pill ${paymentState.cashPaid === 200000 ? 'active' : ''}" data-cashamt="200000">Rp 200rb</button>
        <button type="button" class="bank-pill ${paymentState.cashPaid === 500000 ? 'active' : ''}" data-cashamt="500000">Rp 500rb</button>
      </div>
      <div style="display:flex; justify-content:space-between; font-size:12px; color:var(--ink-muted);">
        <span>Estimasi Kembalian:</span>
        <strong style="color:var(--ink);">${paid < total ? 'Kurang ' + fmtRp(total - paid) : fmtRp(change)}</strong>
      </div>
    `;
    el.querySelectorAll('[data-cashmode]').forEach(btn => {
      btn.addEventListener('click', () => {
        paymentState.cashMode = btn.dataset.cashmode;
        renderPaymentPreview();
      });
    });
    el.querySelectorAll('[data-cashamt]').forEach(btn => {
      btn.addEventListener('click', () => {
        paymentState.cashPaid = Number(btn.dataset.cashamt);
        renderPaymentPreview();
      });
    });
  }
}

function stopPaymentTimers() {
  if (qrisTimerInterval) {
    clearInterval(qrisTimerInterval);
    qrisTimerInterval = null;
  }
}

function closePaymentModal() {
  stopPaymentTimers();
  closeModal('paymentModal');
}

function buildPendingOrderContext() {
  const metode = document.getElementById('checkoutMethod').value || paymentState.method;
  const baseNote = document.getElementById('checkoutNote').value.trim();
  const total = getCartTotal();
  const refCode = 'TRX-' + new Date().toISOString().slice(2, 10).replace(/-/g, '') + '-' + Math.floor(1000 + Math.random() * 9000);

  const buyer = {
    nama: document.getElementById('coNewNama').value.trim(),
    jenis: document.getElementById('coNewJenis').value,
    telp: document.getElementById('coNewTelp').value.trim(),
    alamat: document.getElementById('coNewAlamat').value.trim(),
  };
  return { metode, baseNote, total, refCode, buyer, items: cart.map(i => ({ ...i })) };
}

function openPaymentGatewayModal(order) {
  stopPaymentTimers();
  const panel = document.getElementById('paymentModalPanel');

  if (order.metode === 'QRIS') {
    const qrPayload = `00020101021226580014ID.TOKOCAT.WWW52045231530336054${order.total}5802ID5912TOKOCAT JAYA6304${order.refCode}`;
    panel.innerHTML = `
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:14px;">
        <div>
          <div class="eyebrow">Pembayaran Instan</div>
          <h3 style="font-size:24px; margin-top:2px;">Scan QRIS</h3>
        </div>
        <button class="arrow-btn" id="closePayModalBtn" style="border-color:var(--hairline); color:var(--ink);">✕</button>
      </div>

      <div class="qris-slip">
        <div class="qris-header-bar">
          <span class="qris-logo-badge">QRIS <span style="font-size:10px;color:var(--ink-muted);font-weight:600;">Standar Nasional</span></span>
          <span class="qris-gpn-badge">GPN</span>
        </div>
        <div style="font-weight:800; font-size:15px;">TOKOCAT JAYA INDONESIA</div>
        <div style="font-size:11px; color:var(--ink-muted); margin-bottom:6px;">NMID: ID1020034891205 · Ref: ${order.refCode}</div>

        <div class="qris-qr-frame">${buildQrisSvg(qrPayload)}</div>

        <div style="margin:6px 0 8px;">
          <div style="font-size:11px; text-transform:uppercase; letter-spacing:0.06em; color:var(--ink-muted);">Total Tagihan</div>
          <div style="font-family:var(--font-display); font-size:28px; font-weight:800;">${fmtRp(order.total)}</div>
        </div>

        <div class="qris-timer-pill">⏱ Berlaku <span id="qrisCountdown">15:00</span></div>

        <div class="ewallet-strip" style="justify-content:center; margin-top:12px;">
          <span class="ewallet-chip">GoPay</span><span class="ewallet-chip">OVO</span><span class="ewallet-chip">DANA</span>
          <span class="ewallet-chip">ShopeePay</span><span class="ewallet-chip">BCA Mobile</span><span class="ewallet-chip">BRImo</span>
        </div>
      </div>

      <div style="display:flex; gap:10px; margin-top:16px;">
        <button type="button" class="pill-btn pill-btn-outline" id="cancelPayBtn" style="flex:1;">Ubah Metode</button>
        <button type="button" class="pill-btn pill-btn-dark" id="confirmPayBtn" style="flex:1.6;">Saya Sudah Bayar ✓</button>
      </div>
    `;

    let secs = 15 * 60;
    qrisTimerInterval = setInterval(() => {
      secs = Math.max(0, secs - 1);
      const mm = String(Math.floor(secs / 60)).padStart(2, '0');
      const ss = String(secs % 60).padStart(2, '0');
      const cdEl = document.getElementById('qrisCountdown');
      if (cdEl) cdEl.textContent = `${mm}:${ss}`;
    }, 1000);
  } else if (order.metode === 'Transfer Bank') {
    const b = BANK_ACCOUNTS[paymentState.bank];
    panel.innerHTML = `
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:14px;">
        <div>
          <div class="eyebrow">Transfer Virtual Account</div>
          <h3 style="font-size:24px; margin-top:2px;">${b.full}</h3>
        </div>
        <button class="arrow-btn" id="closePayModalBtn" style="border-color:var(--hairline); color:var(--ink);">✕</button>
      </div>

      <div class="va-box">
        <div class="bank-pill-row">
          ${Object.keys(BANK_ACCOUNTS).map(k => `
            <button type="button" class="bank-pill ${paymentState.bank === k ? 'active' : ''}" data-modalbank="${k}">${k}</button>
          `).join('')}
        </div>

        <div>
          <div style="font-size:11px; font-weight:700; text-transform:uppercase; color:var(--ink-muted); margin-bottom:4px;">Nomor Virtual Account ${b.label}</div>
          <div class="va-number-row">
            <span class="va-number">${b.va}</span>
            <button type="button" class="copy-mini-btn" id="copyVaBtn">Salin VA</button>
          </div>
        </div>

        <div>
          <div style="font-size:11px; font-weight:700; text-transform:uppercase; color:var(--ink-muted); margin-bottom:4px;">Total Nominal Transfer</div>
          <div class="va-number-row">
            <span class="va-number" style="font-family:var(--font-display);">${fmtRp(order.total)}</span>
            <button type="button" class="copy-mini-btn" id="copyAmtBtn">Salin Nominal</button>
          </div>
        </div>

        <div style="font-size:12px; color:var(--ink-muted); line-height:1.5;">
          Penerima: <strong style="color:var(--ink);">${b.holder}</strong><br>
          Transfer tepat sesuai nominal melalui m-Banking, Internet Banking, atau ATM sebelum 24 jam.
        </div>
      </div>

      <div style="display:flex; gap:10px; margin-top:16px;">
        <button type="button" class="pill-btn pill-btn-outline" id="cancelPayBtn" style="flex:1;">Ubah Metode</button>
        <button type="button" class="pill-btn pill-btn-dark" id="confirmPayBtn" style="flex:1.6;">Konfirmasi Sudah Transfer →</button>
      </div>
    `;
    panel.querySelectorAll('[data-modalbank]').forEach(btn => {
      btn.addEventListener('click', () => {
        paymentState.bank = btn.dataset.modalbank;
        renderPaymentPreview();
        openPaymentGatewayModal(order);
      });
    });
    panel.querySelector('#copyVaBtn').addEventListener('click', () => copyText(b.va.replace(/\s+/g, ''), 'Nomor VA'));
    panel.querySelector('#copyAmtBtn').addEventListener('click', () => copyText(String(order.total), 'Nominal transfer'));
  } else {
    const paid = paymentState.cashPaid > 0 ? paymentState.cashPaid : order.total;
    const change = Math.max(0, paid - order.total);
    panel.innerHTML = `
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:14px;">
        <div>
          <div class="eyebrow">Pembayaran Tunai</div>
          <h3 style="font-size:24px; margin-top:2px;">${paymentState.cashMode}</h3>
        </div>
        <button class="arrow-btn" id="closePayModalBtn" style="border-color:var(--hairline); color:var(--ink);">✕</button>
      </div>

      <div class="va-box">
        <div class="receipt-row"><span>Pembeli</span><strong>${order.buyer.nama}</strong></div>
        <div class="receipt-row"><span>Lokasi Bayar</span><strong>${paymentState.cashMode}</strong></div>
        <div class="receipt-divider"></div>
        <div class="receipt-row"><span>Total Belanja</span><strong style="font-family:var(--font-display); font-size:18px;">${fmtRp(order.total)}</strong></div>
        <div class="receipt-row"><span>Uang Disiapkan</span><strong>${fmtRp(paid)}</strong></div>
        <div class="receipt-row"><span>Kembalian</span><strong style="color:var(--success);">${paid < order.total ? 'Kurang ' + fmtRp(order.total - paid) : fmtRp(change)}</strong></div>
      </div>

      <div style="display:flex; gap:10px; margin-top:16px;">
        <button type="button" class="pill-btn pill-btn-outline" id="cancelPayBtn" style="flex:1;">Ubah Metode</button>
        <button type="button" class="pill-btn pill-btn-dark" id="confirmPayBtn" style="flex:1.6;">Konfirmasi Pesanan Tunai →</button>
      </div>
    `;
  }

  panel.querySelector('#closePayModalBtn').addEventListener('click', closePaymentModal);
  panel.querySelector('#cancelPayBtn').addEventListener('click', closePaymentModal);
  panel.querySelector('#confirmPayBtn').addEventListener('click', () => commitOrder(order));
  openModal('paymentModal');
}

function renderOrderReceipt(order, saleIds) {
  stopPaymentTimers();
  const payLabel = order.metode === 'Transfer Bank'
    ? `Transfer ${paymentState.bank}`
    : order.metode === 'Tunai'
      ? `Tunai (${paymentState.cashMode})`
      : `QRIS (${order.refCode})`;

  const panel = document.getElementById('paymentModalPanel');
  panel.innerHTML = `
    <div style="text-align:center; margin-bottom:14px;">
      <div class="receipt-check">✓</div>
      <h3 style="font-size:26px;">Pembayaran Berhasil!</h3>
      <p style="font-size:13px; color:var(--ink-muted); margin-top:4px;">
        Pesanan telah tersimpan ke database toko &amp; stok langsung diperbarui.
      </p>
    </div>

    <div class="receipt-box">
      <div class="receipt-row"><span>ID Penjualan</span><strong>${saleIds.map(id => `#${id}`).join(', ')}</strong></div>
      <div class="receipt-row"><span>Pembeli</span><strong>${order.buyer.nama} (${order.buyer.jenis})</strong></div>
      <div class="receipt-row"><span>Metode</span><strong>${payLabel}</strong></div>
      <div class="receipt-row">
        <span>Status</span>
        <span class="status-badge status-ok">Lunas</span>
      </div>
      <div class="receipt-divider"></div>
      ${order.items.map(i => `
        <div class="receipt-row">
          <span>${i.nama_cat} (${i.displayColor}) × ${i.qty}</span>
          <strong>${fmtRp(i.qty * Number(i.harga_jual))}</strong>
        </div>
      `).join('')}
      <div class="receipt-divider"></div>
      <div class="receipt-row" style="font-size:16px;">
        <strong>Total</strong>
        <strong style="font-family:var(--font-display); font-size:20px;">${fmtRp(order.total)}</strong>
      </div>
    </div>

    <div style="display:flex; gap:10px; margin-top:16px;">
      <button type="button" class="pill-btn pill-btn-outline" id="receiptOrdersBtn" style="flex:1;">Lihat Pesanan Saya</button>
      <button type="button" class="pill-btn pill-btn-dark" id="receiptDoneBtn" style="flex:1;">Selesai</button>
    </div>
  `;
  panel.querySelector('#receiptDoneBtn').addEventListener('click', closePaymentModal);
  panel.querySelector('#receiptOrdersBtn').addEventListener('click', () => {
    closePaymentModal();
    const sec = document.getElementById('pesanan');
    if (sec) sec.scrollIntoView({ behavior: 'smooth' });
  });
}

async function commitOrder(order) {
  const btn = document.getElementById('confirmPayBtn');
  const cancelBtn = document.getElementById('cancelPayBtn');
  btn.disabled = true;
  if (cancelBtn) cancelBtn.disabled = true;
  btn.textContent = order.metode === 'QRIS' ? 'Memverifikasi QRIS...' : 'Menyimpan transaksi...';

  if (order.metode === 'QRIS') {
    await new Promise(r => setTimeout(r, 700));
  }

  try {
    // Validasi stok terbaru (gabungkan qty jika ada id_cat sama) sebelum menyimpan transaksi
    const latestPaints = await fetchJson('/api/cat');
    const qtyByCat = new Map();
    for (const item of order.items) {
      const k = Number(item.id_cat);
      qtyByCat.set(k, (qtyByCat.get(k) || 0) + Number(item.qty));
    }
    for (const [idCatKey, needQty] of qtyByCat.entries()) {
      const live = latestPaints.find(p => Number(p.id_cat) === idCatKey);
      if (!live) throw new Error(`Produk ID ${idCatKey} tidak ditemukan`);
      if (Number(live.stok) < needQty) {
        throw new Error(`Stok ${live.nama_cat} tidak mencukupi (tersedia: ${live.stok}, diminta: ${needQty})`);
      }
    }
    for (const item of order.items) {
      const live = latestPaints.find(p => Number(p.id_cat) === Number(item.id_cat));
      if (live) item.harga_jual = Number(live.harga_jual);
    }
    order.total = order.items.reduce((s, i) => s + i.qty * Number(i.harga_jual), 0);

    const methodTag = order.metode === 'QRIS'
      ? `QRIS ${order.refCode}`
      : order.metode === 'Transfer Bank'
        ? `Transfer ${paymentState.bank}`
        : `Tunai - ${paymentState.cashMode}`;

    const keterangan = (order.baseNote ? `${order.baseNote} [${methodTag}]` : `[${methodTag}]`).slice(0, 120);

    const res = await fetchJson('/api/penjualan', {
      method: 'POST',
      body: JSON.stringify({
        nama_pelanggan: order.buyer.nama,
        jenis_pelanggan: order.buyer.jenis,
        no_telepon: order.buyer.telp,
        alamat: order.buyer.alamat,
        metode_pembayaran: order.metode,
        status_pembayaran: 'Lunas',
        order_ref: order.refCode,
        keterangan,
        items: order.items.map(item => ({
          id_cat: String(item.id_cat),
          jumlah: String(item.qty),
          warna: item.displayColor,
        })),
      }),
    });

    const idPelanggan = res.id_pelanggan;
    const createdIds = (Array.isArray(res.ids) && res.ids.length) ? res.ids : [res.id_penjualan];
    document.getElementById('coNewNama').value = '';
    document.getElementById('coNewTelp').value = '';
    document.getElementById('coNewAlamat').value = '';

    saveSessionOrder(idPelanggan, order.buyer.nama, order.buyer.jenis);
    activeOrderSearchName = '';
    activeOrderSearchJenis = '';
    const searchInput = document.getElementById('orderSearchInput');
    if (searchInput) searchInput.value = '';
    const searchJenis = document.getElementById('orderSearchJenis');
    if (searchJenis) searchJenis.value = '';
    cart = [];
    renderCart();
    closeModal('cartOverlay');
    await loadPaints();
    await refreshActiveOrdersView();
    renderOrderReceipt(order, createdIds);
    showToast(`Pesanan ${createdIds.map(x => `#${x}`).join(', ')} (${fmtRp(res.total_bayar)}) berhasil!`);
  } catch (err) {
    showToast(err.message);
    btn.disabled = false;
    if (cancelBtn) cancelBtn.disabled = false;
    btn.textContent = 'Coba Lagi →';
  }
}

async function handleCheckout() {
  if (!cart.length) { showToast('Keranjang belanja masih kosong'); return; }
  const nama = document.getElementById('coNewNama').value.trim();
  const telp = document.getElementById('coNewTelp').value.trim();
  const alamat = document.getElementById('coNewAlamat').value.trim();
  if (!nama || !telp || !alamat) {
    showToast('Lengkapi nama, no. HP, dan alamat pembeli');
    return;
  }
  const pendingOrder = buildPendingOrderContext();
  openPaymentGatewayModal(pendingOrder);
}

// =========================================================================
// ORDERS & RETURNS (OTOMATIS PER SESI BELANJA + CARI DENGAN NAMA & KATEGORI)
// =========================================================================
const SESSION_ORDERS_KEY = 'tokocat_session_orders';

function getSessionOrders() {
  try {
    const raw = sessionStorage.getItem(SESSION_ORDERS_KEY);
    if (!raw) return { ids: [], nama: '', jenis: '' };
    const parsed = JSON.parse(raw);
    return {
      ids: Array.isArray(parsed.ids) ? parsed.ids : [],
      nama: parsed.nama || '',
      jenis: parsed.jenis || '',
    };
  } catch (_) {
    return { ids: [], nama: '', jenis: '' };
  }
}

function saveSessionOrder(idPelanggan, nama, jenis) {
  const cur = getSessionOrders();
  const idNum = Number(idPelanggan);
  if (idNum && !cur.ids.includes(idNum)) {
    cur.ids.push(idNum);
  }
  if (nama) cur.nama = nama;
  if (jenis) cur.jenis = jenis;
  sessionStorage.setItem(SESSION_ORDERS_KEY, JSON.stringify(cur));
}

function clearSessionOrders() {
  sessionStorage.removeItem(SESSION_ORDERS_KEY);
  localStorage.removeItem('tokocat_customer_id');
  activeOrderSearchName = '';
  activeOrderSearchJenis = '';
  const inp = document.getElementById('orderSearchInput');
  if (inp) inp.value = '';
  const jns = document.getElementById('orderSearchJenis');
  if (jns) jns.value = '';
}

function extractUserOrderTag(ket = '') {
  const m = String(ket || '').match(/\[((?:TRX|ORD)-[^\]]+)\]/i);
  return m ? m[1] : '';
}

function groupUserOrders(orders) {
  const groups = [];
  const map = new Map();
  orders.forEach(o => {
    const tag = extractUserOrderTag(o.keterangan);
    const key = tag ? `${o.id_pelanggan}|${tag}` : `single|${o.id_penjualan}`;
    if (!map.has(key)) {
      const g = {
        ...o,
        ids: [o.id_penjualan],
        items: [o],
        total_qty: Number(o.jumlah || 0),
        total_bayar_sum: Number(o.total_bayar || 0),
        any_unpaid: o.status_pembayaran !== 'Lunas',
      };
      map.set(key, g);
      groups.push(g);
    } else {
      const g = map.get(key);
      g.ids.push(o.id_penjualan);
      g.items.push(o);
      g.total_qty += Number(o.jumlah || 0);
      g.total_bayar_sum += Number(o.total_bayar || 0);
      if (o.status_pembayaran !== 'Lunas') g.any_unpaid = true;
    }
  });
  groups.forEach(g => {
    g.ids.sort((a, b) => Number(a) - Number(b));
    g.items.sort((a, b) => Number(a.id_penjualan) - Number(b.id_penjualan));
  });
  return groups;
}

function formatOrderItemsHtml(g) {
  const items = Array.isArray(g.items) ? g.items : [g];
  if (items.length > 1) {
    return items.map(d =>
      `<div style="font-size:13px; margin-bottom:2px;">• <strong>${d.nama_cat}</strong> (${d.warna}) × ${d.jumlah} <small style="color:var(--ink-muted);">(${fmtRp(d.total_bayar)})</small></div>`
    ).join('');
  }
  return `<strong>${g.nama_cat}</strong> <span style="color:var(--ink-muted);">(${g.warna})</span>`;
}

function renderOrdersAndReturns(orders, returns, bannerHtml = '', emptyOrderMsg = 'Tidak ada pesanan ditemukan.', visible = false) {
  const groupedOrders = groupUserOrders(orders || []);
  lastDisplayedOrders = groupedOrders;
  const resultsWrap = document.getElementById('ordersResultsWrap');
  const ordersBody = document.getElementById('myOrdersBody');
  const returnsBody = document.getElementById('myReturnsBody');
  const bannerEl = document.getElementById('orderSessionBanner');
  const bannerText = document.getElementById('orderSessionText');

  if (!visible) {
    if (resultsWrap) resultsWrap.style.display = 'none';
    if (ordersBody) ordersBody.innerHTML = '';
    if (returnsBody) returnsBody.innerHTML = '';
    if (bannerEl) bannerEl.style.display = 'none';
    return;
  }

  if (resultsWrap) resultsWrap.style.display = 'block';

  if (bannerHtml) {
    bannerText.innerHTML = bannerHtml;
    bannerEl.style.display = 'flex';
  } else {
    bannerEl.style.display = 'none';
  }

  ordersBody.innerHTML = groupedOrders.length
    ? groupedOrders.map((g, gIdx) => {
      const idLabel = g.ids.map(id => `#${id}`).join(', ');
      const qtyLabel = g.items.length > 1 ? `${g.total_qty} item (${g.items.length} produk)` : `${g.total_qty} ${g.satuan}`;
      const statusText = g.any_unpaid ? 'Belum Lunas' : 'Lunas';
      return `
        <tr>
          <td><strong>${idLabel}</strong><br><small style="color:var(--ink-muted);">${g.nama_pelanggan} · ${g.jenis_pelanggan || 'Umum'}</small></td>
          <td>${fmtDate(g.tanggal_penjualan)}</td>
          <td>${formatOrderItemsHtml(g)}</td>
          <td>${qtyLabel}</td>
          <td><strong>${fmtRp(g.total_bayar_sum)}</strong></td>
          <td>${g.metode_pembayaran}</td>
          <td><span class="status-badge ${statusText === 'Lunas' ? 'status-ok' : 'status-warn'}">${statusText}</span></td>
          <td>
            <button class="pill-btn pill-btn-outline btn-retur-trigger" style="padding:6px 12px; font-size:12px; white-space:nowrap;"
              data-gidx="${gIdx}">
              Ajukan Retur
            </button>
          </td>
        </tr>
      `;
    }).join('')
    : `<tr><td colspan="8" style="color:var(--ink-muted);">${emptyOrderMsg}</td></tr>`;

  ordersBody.querySelectorAll('.btn-retur-trigger').forEach(btn => {
    btn.addEventListener('click', () => {
      openReturModal(Number(btn.dataset.gidx));
    });
  });

  returnsBody.innerHTML = returns.length
    ? returns.map(r => `
      <tr>
        <td><strong>#${r.id_retur}</strong><br><small style="color:var(--ink-muted);">${r.nama_pelanggan} · ${r.jenis_pelanggan || 'Umum'}</small></td>
        <td>#${r.id_penjualan}</td>
        <td>${r.nama_cat}</td>
        <td>${r.jumlah_retur}</td>
        <td><strong>${fmtRp(r.total_harga)}</strong></td>
        <td>${r.alasan_retur}</td>
        <td><span class="status-badge ${r.status_retur === 'Diproses' ? 'status-warn' : 'status-ok'}">${r.status_retur}</span></td>
      </tr>
    `).join('')
    : `<tr><td colspan="7" style="color:var(--ink-muted);">Belum ada pengajuan retur ditampilkan.</td></tr>`;
}

async function refreshActiveOrdersView() {
  if (activeOrderSearchName) {
    const params = new URLSearchParams();
    params.set('nama', activeOrderSearchName);
    if (activeOrderSearchJenis) params.set('jenis', activeOrderSearchJenis);
    const qs = params.toString();
    const [orders, returns] = await Promise.all([
      fetchJson(`/api/penjualan?${qs}`),
      fetchJson(`/api/retur?${qs}`),
    ]);
    const filterDesc = [
      `nama <strong>"${activeOrderSearchName}"</strong>`,
      activeOrderSearchJenis ? `kategori <strong>${activeOrderSearchJenis}</strong>` : '',
    ].filter(Boolean).join(' · ');
    const countOrders = groupUserOrders(orders).length;
    renderOrdersAndReturns(
      orders,
      returns,
      `Hasil pencarian pesanan (${filterDesc}) — ${countOrders} pesanan`,
      `Tidak ditemukan pesanan atas nama "${activeOrderSearchName}"${activeOrderSearchJenis ? ` (${activeOrderSearchJenis})` : ''}.`,
      true
    );
    return;
  }

  const sess = getSessionOrders();
  if (!sess.ids.length) {
    renderOrdersAndReturns([], [], '', '', false);
    return;
  }

  const results = await Promise.all(
    sess.ids.map(async (id) => {
      const [o, r] = await Promise.all([
        fetchJson(`/api/penjualan?id_pelanggan=${id}`),
        fetchJson(`/api/retur?id_pelanggan=${id}`),
      ]);
      return { o, r };
    })
  );
  let allOrders = results.flatMap(x => x.o).sort((a, b) => Number(b.id_penjualan) - Number(a.id_penjualan));
  let allReturns = results.flatMap(x => x.r).sort((a, b) => Number(b.id_retur) - Number(a.id_retur));
  if (!allOrders.length && sess.nama) {
    const p = new URLSearchParams({ nama: sess.nama });
    if (sess.jenis) p.set('jenis', sess.jenis);
    const [oByName, rByName] = await Promise.all([
      fetchJson(`/api/penjualan?${p.toString()}`),
      fetchJson(`/api/retur?${p.toString()}`),
    ]);
    allOrders = oByName.sort((a, b) => Number(b.id_penjualan) - Number(a.id_penjualan));
    allReturns = rByName.sort((a, b) => Number(b.id_retur) - Number(a.id_retur));
  }
  const buyerLabel = sess.nama || (allOrders[0]?.nama_pelanggan || 'Anda');
  const jenisLabel = sess.jenis || (allOrders[0]?.jenis_pelanggan || 'Umum');
  renderOrdersAndReturns(
    allOrders,
    allReturns,
    `Pesanan sesi Anda: <strong>${buyerLabel}</strong> (<span class="status-badge status-ok">${jenisLabel}</span>) · otomatis hilang saat Anda keluar`,
    'Belum ada pesanan pada sesi ini.',
    true
  );
}

function syncReturSelectedItem() {
  const sel = document.getElementById('returIdCat');
  const opt = sel ? sel.selectedOptions[0] : null;
  const qtyEl = document.getElementById('returQty');
  if (!opt) {
    qtyEl.dataset.harga = 0;
    updateReturTotalPreview();
    return;
  }
  document.getElementById('returIdPenjualan').value = opt.value;
  const maxQty = Math.max(1, Number(opt.dataset.max || 1));
  qtyEl.max = maxQty;
  if (Number(qtyEl.value || 1) > maxQty) qtyEl.value = maxQty;
  if (Number(qtyEl.value || 0) < 1) qtyEl.value = 1;
  qtyEl.dataset.harga = Number(opt.dataset.harga || 0);
  updateReturTotalPreview();
}

function updateReturTotalPreview() {
  const qtyEl = document.getElementById('returQty');
  const unitHarga = Number(qtyEl.dataset.harga || 0);
  const qty = Math.max(0, Number(qtyEl.value || 0));
  document.getElementById('returEstTotal').textContent = fmtRp(unitHarga * qty);
}

window.openReturModal = (groupIdx) => {
  const g = lastDisplayedOrders[groupIdx];
  if (!g) return;
  const idLabel = g.ids.map(id => `#${id}`).join(', ');
  document.getElementById('returInfo').value = `ID Jual ${idLabel} · ${g.nama_pelanggan} (${g.jenis_pelanggan || 'Umum'}) · Total: ${fmtRp(g.total_bayar_sum)}`;

  const items = Array.isArray(g.items) && g.items.length ? g.items : [g];
  const sel = document.getElementById('returIdCat');
  sel.innerHTML = items.map(it =>
    `<option value="${it.id_penjualan}" data-max="${it.jumlah}" data-harga="${it.harga_satuan}">#${it.id_penjualan} — ${it.nama_cat} (${it.warna}) · Maks: ${it.jumlah} × ${fmtRp(it.harga_satuan)}</option>`
  ).join('');
  document.getElementById('returQty').value = 1;
  syncReturSelectedItem();
  openModal('returModal');
};

async function loadPaints() {
  allPaints = await fetchJson('/api/cat');
  cart.forEach(item => {
    const fresh = allPaints.find(p => Number(p.id_cat) === Number(item.id_cat));
    if (fresh) {
      item.harga_jual = Number(fresh.harga_jual);
      item.stok = Number(fresh.stok);
    }
  });
  buildStageItems();
  currentScrollStep = -1;
  initStageCans();
  updateScrollStage();
  renderColorRange();
  renderCatalog();
  renderCart();
}

async function loadCustomers() {
  allCustomers = await fetchJson('/api/pelanggan');
  renderCustomerSelects();
}

document.addEventListener('DOMContentLoaded', async () => {
  const revealObserver = new IntersectionObserver((entries) => {
    entries.forEach(entry => {
      if (entry.isIntersecting) {
        entry.target.classList.add('visible');
        revealObserver.unobserve(entry.target);
      }
    });
  }, { threshold: 0.02, rootMargin: '0px 0px -30px 0px' });
  document.querySelectorAll('.reveal').forEach(el => revealObserver.observe(el));

  function updateActiveNav() {
    const sy = window.scrollY;
    const y = sy + 140;
    const track = document.getElementById('koleksi');
    const spotThreshold = track ? track.offsetTop + Math.max(1, track.offsetHeight - window.innerHeight) * 0.14 : 99999;
    let activeHash = '#koleksi';
    if (sy >= spotThreshold) activeHash = '#scroll-warna';
    ['#keunggulan', '#katalog', '#pesanan', '#faq'].forEach(sel => {
      const el = document.querySelector(sel);
      if (el && y >= el.offsetTop) activeHash = sel;
    });
    document.querySelectorAll('.nav-links .nav-link').forEach(link => {
      link.classList.toggle('active', link.getAttribute('href') === activeHash);
    });
  }

  document.querySelectorAll('a[href="#scroll-warna"]').forEach(link => {
    link.addEventListener('click', (e) => {
      e.preventDefault();
      scrollToColorStop(heroIdx);
    });
  });

  document.querySelectorAll('a[href="#koleksi"]').forEach(link => {
    link.addEventListener('click', (e) => {
      e.preventDefault();
      window.scrollTo({ top: 0, behavior: 'smooth' });
    });
  });

  localStorage.removeItem('tokocat_customer_id');
  await loadPaints();
  renderWhy();
  renderCart();
  updateActiveNav();
  await refreshActiveOrdersView();

  let ticking = false;
  window.addEventListener('scroll', () => {
    if (!ticking) {
      window.requestAnimationFrame(() => {
        updateScrollStage();
        updateActiveNav();
        ticking = false;
      });
      ticking = true;
    }
  }, { passive: true });
  window.addEventListener('resize', () => { updateScrollStage(); updateActiveNav(); }, { passive: true });

  const mobileBtn = document.getElementById('mobileMenuBtn');
  const mobileDrawer = document.getElementById('mobileNavDrawer');
  if (mobileBtn && mobileDrawer) {
    mobileBtn.addEventListener('click', () => mobileDrawer.classList.toggle('open'));
    mobileDrawer.querySelectorAll('a').forEach(link => {
      link.addEventListener('click', () => mobileDrawer.classList.remove('open'));
    });
  }

  document.getElementById('heroPrevBtn').addEventListener('click', () => {
    if (!stageItems.length) return;
    heroIdx = (heroIdx - 1 + stageItems.length) % stageItems.length;
    updateScrollStage();
  });

  document.getElementById('heroNextBtn').addEventListener('click', () => {
    if (!stageItems.length) return;
    heroIdx = (heroIdx + 1) % stageItems.length;
    updateScrollStage();
  });

  document.getElementById('whyPrevBtn').addEventListener('click', () => {
    whyIdx = (whyIdx - 1 + WHY_SLIDES.length) % WHY_SLIDES.length;
    renderWhy();
  });

  document.getElementById('whyNextBtn').addEventListener('click', () => {
    whyIdx = (whyIdx + 1) % WHY_SLIDES.length;
    renderWhy();
  });

  document.querySelectorAll('.why-tab').forEach(tab => {
    tab.addEventListener('click', () => {
      whyIdx = Number(tab.dataset.idx);
      renderWhy();
    });
  });

  document.querySelectorAll('#categoryFilters .switcher-pill').forEach(btn => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('#categoryFilters .switcher-pill').forEach(b => b.classList.remove('active'));
      btn.classList.add('active');
      activeCategory = btn.dataset.cat;
      renderCatalog();
    });
  });

  document.getElementById('catalogSearch').addEventListener('input', (e) => {
    searchQuery = e.target.value;
    renderCatalog();
  });

  document.querySelectorAll('#paymentMethodGrid .payment-method-card').forEach(btn => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('#paymentMethodGrid .payment-method-card').forEach(b => b.classList.remove('active'));
      btn.classList.add('active');
      paymentState.method = btn.dataset.method;
      document.getElementById('checkoutMethod').value = btn.dataset.method;
      renderPaymentPreview();
    });
  });

  document.getElementById('openCartBtn').addEventListener('click', () => {
    renderPaymentPreview();
    openModal('cartOverlay');
  });
  document.getElementById('closeCartBtn').addEventListener('click', () => closeModal('cartOverlay'));
  document.getElementById('checkoutBtn').addEventListener('click', handleCheckout);

  document.getElementById('orderSearchForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const nameVal = document.getElementById('orderSearchInput').value.trim();
    const jenisVal = document.getElementById('orderSearchJenis').value;
    if (!nameVal) {
      activeOrderSearchName = '';
      activeOrderSearchJenis = '';
      showToast('Masukkan nama Anda terlebih dahulu lalu klik Cari Pesanan');
      await refreshActiveOrdersView();
      return;
    }
    activeOrderSearchName = nameVal;
    activeOrderSearchJenis = jenisVal;
    await refreshActiveOrdersView();
  });

  document.getElementById('orderSearchInput').addEventListener('input', async (e) => {
    if (!e.target.value.trim() && activeOrderSearchName) {
      activeOrderSearchName = '';
      activeOrderSearchJenis = '';
      await refreshActiveOrdersView();
    }
  });

  document.getElementById('clearOrdersViewBtn').addEventListener('click', async () => {
    clearSessionOrders();
    await refreshActiveOrdersView();
    showToast('Tampilan pesanan ditutup');
  });

  document.getElementById('returIdCat').addEventListener('change', syncReturSelectedItem);
  document.getElementById('returQty').addEventListener('input', updateReturTotalPreview);

  document.getElementById('returForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      const res = await fetchJson('/api/retur', {
        method: 'POST',
        body: JSON.stringify({
          id_penjualan: document.getElementById('returIdPenjualan').value,
          jumlah_retur: document.getElementById('returQty').value,
          alasan_retur: document.getElementById('returAlasan').value,
          status_retur: 'Diproses',
        }),
      });
      closeModal('returModal');
      await refreshActiveOrdersView();
      showToast(`Pengajuan retur #${res.id_retur} (${fmtRp(res.total_harga)}) berhasil dikirim!`);
    } catch (err) { showToast(err.message); }
  });

  document.querySelectorAll('.faq-q').forEach(btn => {
    btn.addEventListener('click', () => {
      const item = btn.closest('.faq-item');
      item.classList.toggle('open');
      btn.querySelector('span').textContent = item.classList.contains('open') ? '−' : '+';
    });
  });

  // Sinkronisasi otomatis katalog & pesanan saat ada perubahan dari admin/tab lain
  let lastUserPaintsSig = JSON.stringify(allPaints);
  let isUserSyncing = false;
  async function syncUserPortal() {
    if (isUserSyncing || document.visibilityState !== 'visible') return;
    isUserSyncing = true;
    try {
      const latestPaints = await fetchJson('/api/cat');
      const nextSig = JSON.stringify(latestPaints);
      if (nextSig !== lastUserPaintsSig) {
        lastUserPaintsSig = nextSig;
        await loadPaints();
      }
      const ordersWrap = document.getElementById('ordersResultsWrap');
      if (ordersWrap && ordersWrap.style.display !== 'none') {
        await refreshActiveOrdersView();
      }
    } catch (_) {
      // Abaikan error jaringan sesaat saat polling latar belakang
    } finally {
      isUserSyncing = false;
    }
  }
  setInterval(syncUserPortal, 4000);
  window.addEventListener('focus', syncUserPortal);
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible') syncUserPortal();
  });
});

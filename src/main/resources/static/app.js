// GroceryGo v1.0 — single-page frontend. Vanilla JS, no build step.
// Mirrors the Phase 1 mockups visually and the use cases functionally.

const $ = sel => document.querySelector(sel);
const root = () => $('#screen-root');

const state = {
  token: localStorage.getItem('gg.token'),
  user:  JSON.parse(localStorage.getItem('gg.user')  || 'null'),
  cart:  null,
  currentStore: null,
  currentScreen: null,
  history: [],
};

// --- API helper ---
async function api(method, path, body) {
  const headers = { 'Content-Type': 'application/json' };
  if (state.token) headers['Authorization'] = 'Bearer ' + state.token;
  const opts = { method, headers };
  if (body !== undefined) opts.body = JSON.stringify(body);
  const resp = await fetch(path, opts);
  let data = null;
  try { data = await resp.json(); } catch (e) { /* empty body */ }
  if (!resp.ok) {
    const msg = (data && data.message) || ('HTTP ' + resp.status);
    throw new Error(msg);
  }
  return data;
}

// --- UI helpers ---
function toast(msg, kind) {
  const t = $('#toast');
  t.textContent = msg;
  t.className = 'toast ' + (kind || '');
  t.hidden = false;
  clearTimeout(toast._t);
  toast._t = setTimeout(() => t.hidden = true, 3000);
}
function setHeader(title, opts = {}) {
  $('#screen-title').textContent = title;
  $('#back-btn').hidden = !opts.back;
  const role = state.user?.role;
  $('#user-chip').hidden = !state.user;
  $('#logout-btn').hidden = !state.user;
  $('#cart-btn').hidden = !(role === 'CUSTOMER');
  if (state.user) {
    const lbl = state.user.role === 'CUSTOMER' ? state.user.name : (state.user.role + ': ' + state.user.name);
    $('#user-chip').textContent = lbl;
  }
}
function renderCartBadge() {
  const b = $('#cart-count');
  const n = state.cart?.itemCount || 0;
  if (n > 0) { b.hidden = false; b.textContent = n; } else { b.hidden = true; }
}
function go(screenFn, ...args) {
  state.history.push(state.currentScreen);
  state.currentScreen = { fn: screenFn, args };
  screenFn(...args);
}
function goBack() {
  const prev = state.history.pop();
  if (!prev) { showLogin(); return; }
  state.currentScreen = prev;
  prev.fn(...prev.args);
}
$('#back-btn').addEventListener('click', goBack);
$('#cart-btn').addEventListener('click', () => go(showCart));
$('#logout-btn').addEventListener('click', async () => {
  try { await api('POST', '/api/auth/logout'); } catch {}
  state.token = null; state.user = null; state.cart = null;
  localStorage.removeItem('gg.token');
  localStorage.removeItem('gg.user');
  state.history = [];
  showLogin();
});

// =====================================================================
// AUTH (UC-03 Register, UC-04 Login)
// =====================================================================
function showLogin() {
  setHeader('GroceryGo v1.0');
  state.history = [];
  root().innerHTML = `
    <div class="center">
      <div class="welcome-icon">🛒</div>
      <h2>Welcome back!</h2>
      <p class="muted">Sign in to start shopping</p>
    </div>
    <div class="field">
      <label>Email</label>
      <input id="email" type="email" value="santhan@example.com" autocomplete="username">
    </div>
    <div class="field">
      <label>Password</label>
      <input id="password" type="password" value="GroceryGo!" autocomplete="current-password">
    </div>
    <button class="btn" id="login-btn">Log In</button>
    <div class="section-gap"></div>
    <button class="btn secondary" id="register-btn">Create new account</button>

    <div class="hint-list">
      <strong>Demo accounts (password is <code>GroceryGo!</code>):</strong><br>
      <code>santhan@example.com</code> — Customer<br>
      <code>alex@grocerygo.com</code> — Store Associate (Jewel-Osco)<br>
      <code>maria@grocerygo.com</code> — Delivery Driver
    </div>
  `;
  $('#login-btn').addEventListener('click', async () => {
    try {
      const r = await api('POST', '/api/auth/login',
        { email: $('#email').value, password: $('#password').value });
      onAuth(r);
    } catch (e) { toast(e.message, 'error'); }
  });
  $('#register-btn').addEventListener('click', () => go(showRegister));
}

function showRegister() {
  setHeader('Create Account', { back: true });
  root().innerHTML = `
    <div class="field"><label>Full name</label><input id="r-name" type="text"></div>
    <div class="field"><label>Email</label><input id="r-email" type="email"></div>
    <div class="field"><label>Password (8+ chars)</label><input id="r-password" type="password"></div>
    <button class="btn" id="r-submit">Register</button>
  `;
  $('#r-submit').addEventListener('click', async () => {
    try {
      const r = await api('POST', '/api/auth/register', {
        name: $('#r-name').value, email: $('#r-email').value, password: $('#r-password').value });
      onAuth(r);
      toast('Welcome to GroceryGo!', 'success');
    } catch (e) { toast(e.message, 'error'); }
  });
}

function onAuth(r) {
  state.token = r.token;
  state.user  = r.user;
  localStorage.setItem('gg.token', r.token);
  localStorage.setItem('gg.user', JSON.stringify(r.user));
  if (r.user.role === 'CUSTOMER')   { state.history = []; refreshCart().then(() => go(showStores)); }
  else if (r.user.role === 'ASSOCIATE') { state.history = []; go(showAssociateConsole); }
  else if (r.user.role === 'DRIVER') { state.history = []; go(showDriverConsole); }
}

async function refreshCart() {
  if (state.user?.role !== 'CUSTOMER') return;
  try { state.cart = await api('GET', '/api/cart'); }
  catch { state.cart = null; }
  renderCartBadge();
}

// =====================================================================
// STORES (UC-01)
// =====================================================================
async function showStores() {
  setHeader('GroceryGo');
  root().innerHTML = `
    <h2>Hi, ${state.user.name}</h2>
    <p class="muted">Stores near you</p>
    <div class="chips" id="filter-chips">
      <span class="chip active" data-r="5">All</span>
      <span class="chip" data-r="1">&lt;1 mi</span>
      <span class="chip" data-r="3">&lt;3 mi</span>
    </div>
    <div id="store-list" class="loading">Loading stores…</div>
    <div class="section-gap"></div>
    <button class="btn secondary" id="orders-link">My Orders</button>
  `;
  $('#orders-link').addEventListener('click', () => go(showOrders));
  let radius = 5;
  const draw = async () => {
    const stores = await api('GET', `/api/stores?radius=${radius}`);
    if (!stores.length) {
      $('#store-list').innerHTML = `<div class="empty">No stores within ${radius} miles.</div>`;
      return;
    }
    $('#store-list').innerHTML = stores.map(s => `
      <div class="card store-card" data-id="${s.id}">
        <div class="store-logo">LOGO</div>
        <div class="store-body">
          <h3>${s.name}</h3>
          <div class="store-meta">${s.distanceMiles} mi · ${s.address}</div>
          <div class="store-rating">★ ${s.rating.toFixed(1)} · ${s.itemCount} items</div>
          <div class="store-modes">${s.modes.join(' · ')}</div>
        </div>
      </div>
    `).join('');
    [...document.querySelectorAll('.store-card')].forEach(el => {
      el.addEventListener('click', () => go(showItems, el.dataset.id));
    });
  };
  document.querySelectorAll('#filter-chips .chip').forEach(c => {
    c.addEventListener('click', () => {
      document.querySelectorAll('#filter-chips .chip').forEach(x => x.classList.remove('active'));
      c.classList.add('active');
      radius = parseInt(c.dataset.r);
      draw();
    });
  });
  draw();
}

// =====================================================================
// ITEMS (UC-02 + add-to-cart UC-05)
// =====================================================================
async function showItems(storeId) {
  setHeader('Catalog', { back: true });
  root().innerHTML = `<div class="loading">Loading catalog…</div>`;
  const data = await api('GET', `/api/stores/${storeId}/items`);
  state.currentStore = data.store;
  setHeader(data.store.name, { back: true });
  const cats = [...new Set(data.items.map(i => i.category))].sort();
  root().innerHTML = `
    <div class="field">
      <input id="q-input" type="search" placeholder="Search items in this store...">
    </div>
    <div class="chips" id="cat-chips">
      <span class="chip active" data-c="">All</span>
      ${cats.map(c => `<span class="chip" data-c="${c}">${c}</span>`).join('')}
    </div>
    <div id="item-grid" class="item-grid"></div>
  `;
  let cat = '';
  let q = '';
  const draw = async () => {
    const params = new URLSearchParams();
    if (cat) params.set('category', cat);
    if (q) params.set('q', q);
    const data2 = await api('GET', `/api/stores/${storeId}/items?${params}`);
    const grid = $('#item-grid');
    if (!data2.items.length) {
      grid.innerHTML = `<div class="empty" style="grid-column:1/-1">No items match.</div>`;
      return;
    }
    grid.innerHTML = data2.items.map(it => `
      <div class="item-card" data-id="${it.id}">
        <div class="item-img">IMG</div>
        <h4>${it.name}</h4>
        <div class="muted">per ${it.unit}</div>
        <div class="item-price">$${it.price.toFixed(2)}</div>
        ${it.stock < 10 && it.available ? `<div class="stock-warn">Only ${it.stock} left</div>` : ''}
        ${!it.available ? `<div class="stock-warn">Out of stock</div>` : ''}
        <button class="add-btn" ${it.available ? '' : 'disabled'} data-id="${it.id}">+</button>
      </div>
    `).join('');
    [...document.querySelectorAll('.add-btn')].forEach(b => {
      b.addEventListener('click', async (e) => {
        e.stopPropagation();
        try {
          state.cart = await api('POST', '/api/cart/items', { storeId, itemId: b.dataset.id, quantity: 1 });
          renderCartBadge();
          toast('Added to cart');
        } catch (e2) { toast(e2.message, 'error'); }
      });
    });
  };
  $('#q-input').addEventListener('input', e => { q = e.target.value; draw(); });
  document.querySelectorAll('#cat-chips .chip').forEach(c => {
    c.addEventListener('click', () => {
      document.querySelectorAll('#cat-chips .chip').forEach(x => x.classList.remove('active'));
      c.classList.add('active');
      cat = c.dataset.c;
      draw();
    });
  });
  draw();
}

// =====================================================================
// CART (UC-05)
// =====================================================================
async function showCart() {
  setHeader('Your Cart', { back: true });
  root().innerHTML = `<div class="loading">Loading cart…</div>`;
  await refreshCart();
  drawCart();
}
function drawCart() {
  const c = state.cart;
  if (!c || !c.lineItems || c.lineItems.length === 0) {
    root().innerHTML = `<div class="empty">Your cart is empty.<br><br>
      <button class="btn secondary small" id="back-to-stores">Browse stores</button></div>`;
    $('#back-to-stores').addEventListener('click', () => { state.history = []; go(showStores); });
    return;
  }
  const rows = c.lineItems.map(li => `
    <div class="cart-row" data-id="${li.itemId}">
      <div class="li-img">IMG</div>
      <div class="li-body">
        <h4>${li.name}</h4>
        <p>${li.quantity} × $${li.price.toFixed(2)} ${li.unit}</p>
        <div class="qty">
          <button class="qty-btn dec">−</button>
          <span>${li.quantity}</span>
          <button class="qty-btn inc">+</button>
        </div>
      </div>
      <div class="li-tail">
        <div class="price">$${li.subtotal.toFixed(2)}</div>
        <button class="remove">Remove</button>
      </div>
    </div>
  `).join('');
  const delivery = 2.99, tax = c.subtotal * 0.08625;
  const total = c.subtotal + delivery + tax;
  root().innerHTML = `
    <p class="muted">From ${c.storeName}</p>
    ${rows}
    <div class="totals">
      <div class="row"><span>Subtotal</span><span>$${c.subtotal.toFixed(2)}</span></div>
      <div class="row"><span>Delivery fee</span><span>$${delivery.toFixed(2)}</span></div>
      <div class="row"><span>Tax</span><span>$${tax.toFixed(2)}</span></div>
      <div class="row total"><span>Total (delivery)</span><span>$${total.toFixed(2)}</span></div>
    </div>
    <button class="btn" id="checkout-btn">Proceed to Checkout</button>
  `;
  document.querySelectorAll('.cart-row').forEach(row => {
    const id = row.dataset.id;
    row.querySelector('.dec').addEventListener('click', () => updateQty(id, -1));
    row.querySelector('.inc').addEventListener('click', () => updateQty(id, +1));
    row.querySelector('.remove').addEventListener('click', () => removeItem(id));
  });
  $('#checkout-btn').addEventListener('click', () => go(showCheckout));
}
async function updateQty(itemId, delta) {
  const li = state.cart.lineItems.find(x => x.itemId === itemId);
  const newQty = li.quantity + delta;
  if (newQty <= 0) return removeItem(itemId);
  try {
    state.cart = await api('PUT', `/api/cart/items/${itemId}`, { quantity: newQty });
    renderCartBadge();
    drawCart();
  } catch (e) { toast(e.message, 'error'); }
}
async function removeItem(itemId) {
  try {
    state.cart = await api('DELETE', `/api/cart/items/${itemId}`);
    renderCartBadge();
    drawCart();
  } catch (e) { toast(e.message, 'error'); }
}

// =====================================================================
// CHECKOUT (UC-06 + UC-07)
// =====================================================================
function showCheckout() {
  setHeader('Checkout', { back: true });
  const c = state.cart;
  if (!c || !c.lineItems.length) { go(showStores); return; }
  const delivery = 2.99, tax = c.subtotal * 0.08625;
  const total = c.subtotal + delivery + tax;
  root().innerHTML = `
    <div class="chips">
      <span class="chip mode-chip active" data-m="DELIVERY">Delivery</span>
      <span class="chip mode-chip" data-m="PICKUP">Pickup</span>
    </div>

    <div id="delivery-section">
      <h3 style="font-size:14px; margin: 12px 0 6px;">Delivery address</h3>
      <div class="card"><strong>Home</strong>
        <div class="muted">2350 N Clifton Ave, Apt 4B</div></div>
    </div>

    <h3 style="font-size:14px; margin: 12px 0 6px;">Delivery time</h3>
    <div class="chips">
      <span class="chip active">Today 4–5 PM</span>
      <span class="chip">Today 5–6 PM</span>
      <span class="chip">Tomorrow 9–10 AM</span>
    </div>

    <h3 style="font-size:14px; margin: 12px 0 6px;">Payment method</h3>
    <div class="card"><strong>Visa ending in 4242</strong>
      <div class="muted">Expires 08/27</div></div>
    <div class="field" style="margin-top: 8px;">
      <label><input type="checkbox" id="decline-toggle">
        Use a card that will be declined (for the demo)</label>
    </div>

    <h3 style="font-size:14px; margin: 12px 0 6px;">Order summary</h3>
    <div class="totals">
      <div class="row"><span>${c.itemCount} items from ${c.storeName}</span><span>$${c.subtotal.toFixed(2)}</span></div>
      <div class="row" id="delivery-row"><span>Delivery fee</span><span>$${delivery.toFixed(2)}</span></div>
      <div class="row"><span>Tax</span><span>$${tax.toFixed(2)}</span></div>
      <div class="row total"><span>Total</span><span id="total-line">$${total.toFixed(2)}</span></div>
    </div>

    <button class="btn" id="place-btn">Place Order</button>
  `;
  let mode = 'DELIVERY';
  document.querySelectorAll('.mode-chip').forEach(ch => {
    ch.addEventListener('click', () => {
      document.querySelectorAll('.mode-chip').forEach(c2 => c2.classList.remove('active'));
      ch.classList.add('active');
      mode = ch.dataset.m;
      const dlv = mode === 'DELIVERY' ? 2.99 : 0;
      $('#delivery-section').style.display = mode === 'DELIVERY' ? '' : 'none';
      $('#delivery-row').innerHTML = `<span>Delivery fee</span><span>$${dlv.toFixed(2)}</span>`;
      $('#total-line').textContent = '$' + (c.subtotal + dlv + tax).toFixed(2);
    });
  });
  $('#place-btn').addEventListener('click', async () => {
    $('#place-btn').disabled = true;
    $('#place-btn').textContent = 'Placing order…';
    try {
      const token = $('#decline-toggle').checked ? 'tok_decline_test' : 'tok_visa_4242';
      const order = await api('POST', '/api/orders', { mode, paymentToken: token });
      state.cart = await api('GET', '/api/cart');
      renderCartBadge();
      go(showConfirmation, order);
    } catch (e) {
      toast(e.message, 'error');
      $('#place-btn').disabled = false;
      $('#place-btn').textContent = 'Place Order';
    }
  });
}

function showConfirmation(order) {
  setHeader('Order Placed');
  state.history = [];
  root().innerHTML = `
    <div class="center">
      <div class="welcome-icon" style="background:var(--green-light); color:var(--green);">✓</div>
      <h2>Order placed!</h2>
      <p class="muted">Order <strong>${order.id}</strong></p>
    </div>
    <div class="card">
      <div class="muted" style="font-size:11px; font-weight:700; letter-spacing: 0.5px;">ESTIMATED ${order.mode === 'PICKUP' ? 'PICKUP' : 'DELIVERY'}</div>
      <div style="font-size:18px; font-weight:700; margin-top: 4px;">${order.timeWindow || 'Within 30 minutes'}</div>
      <div class="muted" style="color: var(--green); font-weight:600; margin-top:4px;">${order.storeName}</div>
    </div>
    <button class="btn" id="track-btn">Track Order →</button>
    <div class="section-gap"></div>
    <button class="btn secondary" id="more-btn">Keep Shopping</button>
  `;
  $('#track-btn').addEventListener('click', () => go(showTracking, order.id));
  $('#more-btn').addEventListener('click', () => { state.history = []; go(showStores); });
}

// =====================================================================
// TRACKING + RATING + CANCEL (UC-08 / UC-10 / UC-09)
// =====================================================================
async function showTracking(orderId) {
  setHeader('Order', { back: true });
  root().innerHTML = `<div class="loading">Loading order…</div>`;
  try {
    const o = await api('GET', `/api/orders/${orderId}`);
    drawTracking(o);
  } catch (e) { toast(e.message, 'error'); }
}
function drawTracking(o) {
  setHeader(o.id, { back: true });
  const steps = o.mode === 'PICKUP'
    ? ['CONFIRMED', 'PREPARING', 'READY']
    : ['CONFIRMED', 'PREPARING', 'AWAITING_DRIVER', 'OUT_FOR_DELIVERY', 'DELIVERED'];
  const labels = {
    CONFIRMED: 'Order confirmed', PREPARING: 'Being prepared',
    READY: 'Ready for pickup', AWAITING_DRIVER: 'Awaiting driver',
    OUT_FOR_DELIVERY: 'Out for delivery', DELIVERED: 'Delivered'
  };
  const currentIndex = steps.indexOf(o.status);
  const cancelled = o.status === 'CANCELLED';
  let html = '';
  if (cancelled) {
    html += `<div class="eta-banner" style="background:#fde0e0;">
      <div class="lbl" style="color:var(--red)">CANCELLED</div>
      <div class="val">This order was cancelled</div></div>`;
  } else if (o.status === 'DELIVERED') {
    html += `<div class="eta-banner" style="background:var(--green-light);">
      <div class="lbl" style="color:var(--green)">DELIVERED</div>
      <div class="val">Enjoy your groceries!</div></div>`;
  } else {
    html += `<div class="eta-banner">
      <div class="lbl">${o.mode === 'PICKUP' ? 'PICKUP IN' : 'ARRIVING'}</div>
      <div class="val">${o.timeWindow || 'Soon'}</div>
      <div class="sub">${o.storeName}</div></div>`;
  }

  html += `<div class="timeline">`;
  steps.forEach((s, i) => {
    let cls = 'pending';
    if (cancelled) cls = i === 0 ? 'done' : 'pending';
    else if (i < currentIndex) cls = 'done';
    else if (i === currentIndex) cls = 'active';
    html += `<div class="tl-step ${cls}">
      <div class="tl-marker"></div>
      <div class="tl-body"><h4>${labels[s]}</h4></div></div>`;
  });
  html += `</div>`;

  if (o.driver) {
    html += `<div class="card"><strong>${o.driver.name}</strong> · ★ ${o.driver.rating.toFixed(1)}
      <div class="muted">${o.driver.vehicle}</div></div>`;
  }

  html += `<div class="totals">
    <div class="row"><span>Subtotal</span><span>$${o.subtotal.toFixed(2)}</span></div>
    <div class="row"><span>Delivery fee</span><span>$${o.deliveryFee.toFixed(2)}</span></div>
    <div class="row"><span>Tax</span><span>$${o.tax.toFixed(2)}</span></div>
    <div class="row total"><span>Total</span><span>$${o.total.toFixed(2)}</span></div>
  </div>`;

  if (o.isCancellable && !cancelled) {
    html += `<button class="btn danger" id="cancel-btn">Cancel Order</button>
             <p class="muted center" style="margin-top:8px;">Cancellable until preparation starts.</p>`;
  }
  if (o.status === 'DELIVERED' && !o.rating) {
    html += `<div class="card">
      <h3 style="font-size:14px; margin: 0 0 6px;">Rate this order</h3>
      <div class="stars" id="stars" data-v="0">
        <span class="star" data-i="1">★</span><span class="star" data-i="2">★</span>
        <span class="star" data-i="3">★</span><span class="star" data-i="4">★</span>
        <span class="star" data-i="5">★</span>
      </div>
      <div class="field" style="margin-top:8px;">
        <textarea id="comment" rows="2" placeholder="Tell us how it went (optional)"></textarea>
      </div>
      <button class="btn small" id="submit-rating">Submit rating</button></div>`;
  }
  if (o.rating) {
    html += `<div class="card">
      <strong>Your rating: ${'★'.repeat(o.rating.stars)}${'☆'.repeat(5 - o.rating.stars)}</strong>
      ${o.rating.comment ? `<div class="muted">"${o.rating.comment}"</div>` : ''}</div>`;
  }
  html += `<div class="section-gap"></div>
    <button class="btn secondary" id="orders-link">All my orders</button>`;
  root().innerHTML = html;

  $('#orders-link')?.addEventListener('click', () => go(showOrders));
  $('#cancel-btn')?.addEventListener('click', async () => {
    if (!confirm('Cancel this order? Your payment will be refunded.')) return;
    try {
      await api('POST', `/api/orders/${o.id}/cancel`);
      toast('Order cancelled', 'success');
      showTracking(o.id);
    } catch (e) { toast(e.message, 'error'); }
  });
  if ($('#stars')) {
    const stars = $('#stars');
    document.querySelectorAll('#stars .star').forEach(st => {
      st.addEventListener('click', () => {
        const v = parseInt(st.dataset.i);
        stars.dataset.v = v;
        document.querySelectorAll('#stars .star').forEach((s, i) =>
          s.classList.toggle('on', i < v));
      });
    });
    $('#submit-rating').addEventListener('click', async () => {
      const v = parseInt(stars.dataset.v);
      if (!v) { toast('Pick a star rating first', 'error'); return; }
      try {
        await api('POST', `/api/orders/${o.id}/rating`, { stars: v, comment: $('#comment').value });
        toast('Thanks for rating!', 'success');
        showTracking(o.id);
      } catch (e) { toast(e.message, 'error'); }
    });
  }
}

// =====================================================================
// MY ORDERS
// =====================================================================
async function showOrders() {
  setHeader('My Orders', { back: true });
  root().innerHTML = `<div class="loading">Loading…</div>`;
  const orders = await api('GET', '/api/orders');
  if (!orders.length) {
    root().innerHTML = `<div class="empty">No orders yet.</div>`;
    return;
  }
  const active = orders.filter(o => !['DELIVERED', 'CANCELLED'].includes(o.status));
  const past = orders.filter(o =>  ['DELIVERED', 'CANCELLED'].includes(o.status));
  let html = '';
  if (active.length) {
    html += '<h3 style="font-size:14px;">Active</h3>';
    html += active.map(orderCardHtml).join('');
  }
  if (past.length) {
    html += '<h3 style="font-size:14px; margin-top:16px;">Past</h3>';
    html += past.map(orderCardHtml).join('');
  }
  root().innerHTML = html;
  document.querySelectorAll('.order-card').forEach(el => {
    el.addEventListener('click', () => go(showTracking, el.dataset.id));
  });
}
function orderCardHtml(o) {
  return `<div class="card order-card" data-id="${o.id}">
    <span class="status-pill status-${o.status}">${o.status.replace('_', ' ')}</span>
    <h4 style="margin: 8px 0 4px;">${o.storeName}</h4>
    <div class="muted">${o.lineItems.length} items · $${o.total.toFixed(2)}</div>
    <div class="muted" style="margin-top:4px; font-size:11px;">${o.id}</div>
  </div>`;
}

// =====================================================================
// ASSOCIATE CONSOLE (UC-11)
// =====================================================================
async function showAssociateConsole() {
  setHeader('Fulfillment — ' + state.user.name);
  state.history = [];
  root().innerHTML = `<div class="loading">Loading queue…</div>`;
  const orders = await api('GET', '/api/fulfillment/queue');
  if (!orders.length) { root().innerHTML = `<div class="empty">No orders yet.</div>`; return; }
  const groups = { CONFIRMED: [], PREPARING: [], READY: [], AWAITING_DRIVER: [], OTHER: [] };
  for (const o of orders) (groups[o.status] || groups.OTHER).push(o);
  let html = '';
  for (const [label, list] of [
    ['Confirmed — to be picked', groups.CONFIRMED],
    ['Currently preparing',       groups.PREPARING],
    ['Ready for pickup',          groups.READY],
    ['Awaiting driver',           groups.AWAITING_DRIVER],
    ['Completed / cancelled',     groups.OTHER],
  ]) {
    if (!list.length) continue;
    html += `<h3 style="font-size:13px; margin: 16px 0 6px;">${label}</h3>`;
    html += list.map(o => associateOrderCard(o)).join('');
  }
  html += `<div class="section-gap"></div>
    <button class="btn secondary" id="refresh">Refresh queue</button>`;
  root().innerHTML = html;
  $('#refresh').addEventListener('click', showAssociateConsole);
  bindAssociateButtons();
}
function associateOrderCard(o) {
  const lis = o.lineItems.map(li => `
    <div style="display:flex; align-items:center; gap:8px; padding:4px 0; font-size:13px;">
      ${li.picked ? '✅' : '⬜'}
      <div style="flex:1;">${li.name} <span class="muted">× ${li.quantity}</span></div>
      ${(o.status === 'CONFIRMED' || o.status === 'PREPARING') && !li.picked ? `
        <button class="btn small" data-action="pick" data-order="${o.id}" data-item="${li.itemId}">Pick</button>
      ` : ''}
    </div>
  `).join('');
  const showReady = o.status === 'PREPARING' && o.lineItems.every(li => li.picked);
  return `<div class="card">
    <span class="status-pill status-${o.status}">${o.status.replace('_', ' ')}</span>
    <h4 style="margin: 8px 0 4px;">${o.id} — ${o.customerName}</h4>
    <div class="muted">${o.mode} · $${o.total.toFixed(2)}</div>
    <div class="divider"></div>
    ${lis}
    ${showReady ? `<button class="btn small" style="margin-top:8px;" data-action="ready" data-order="${o.id}">Mark Ready</button>` : ''}
  </div>`;
}
function bindAssociateButtons() {
  document.querySelectorAll('[data-action="pick"]').forEach(b => {
    b.addEventListener('click', async () => {
      try {
        await api('POST', `/api/fulfillment/orders/${b.dataset.order}/pick`, { itemId: b.dataset.item });
        showAssociateConsole();
      } catch (e) { toast(e.message, 'error'); }
    });
  });
  document.querySelectorAll('[data-action="ready"]').forEach(b => {
    b.addEventListener('click', async () => {
      try {
        await api('POST', `/api/fulfillment/orders/${b.dataset.order}/ready`, {});
        toast('Marked ready', 'success');
        showAssociateConsole();
      } catch (e) { toast(e.message, 'error'); }
    });
  });
}

// =====================================================================
// DRIVER CONSOLE (UC-12)
// =====================================================================
async function showDriverConsole() {
  setHeader('Delivery — ' + state.user.name);
  state.history = [];
  root().innerHTML = `<div class="loading">Loading…</div>`;
  let active = await api('GET', '/api/delivery/active');
  if (!active || !active.id) {
    root().innerHTML = `<div class="empty">
      No active delivery.<br><br>
      <button class="btn" id="accept-btn">Accept next delivery</button>
    </div>`;
    $('#accept-btn').addEventListener('click', async () => {
      try {
        const o = await api('POST', '/api/delivery/accept', {});
        if (!o.id) toast('No orders awaiting a driver right now', 'error');
        else showDriverConsole();
      } catch (e) { toast(e.message, 'error'); }
    });
    return;
  }
  const o = active;
  let html = `<div class="card">
    <span class="status-pill status-${o.status}">${o.status.replace('_', ' ')}</span>
    <h4 style="margin: 8px 0 4px;">${o.id} — ${o.customerName}</h4>
    <div class="muted">${o.lineItems.length} items · $${o.total.toFixed(2)}</div>
    <div class="divider"></div>
    <strong>Pickup at</strong>
    <div class="muted">${o.storeName}</div>
    <div style="margin-top:8px;"><strong>Deliver to</strong></div>
    <div class="muted">${o.deliveryAddress || '—'}</div>
  </div>`;

  if (o.status === 'AWAITING_DRIVER') {
    html += `<button class="btn" id="picked-btn">Picked Up</button>`;
  } else if (o.status === 'OUT_FOR_DELIVERY') {
    html += `<button class="btn" id="delivered-btn">Mark Delivered</button>`;
  } else {
    html += `<div class="empty">Order ${o.status.toLowerCase().replace('_', ' ')} — nothing to do.</div>`;
  }
  html += `<div class="section-gap"></div>
    <button class="btn secondary" id="refresh">Refresh</button>`;
  root().innerHTML = html;
  $('#refresh').addEventListener('click', showDriverConsole);
  $('#picked-btn')?.addEventListener('click', async () => {
    try {
      await api('POST', `/api/delivery/orders/${o.id}/picked-up`, {});
      toast('Picked up', 'success');
      showDriverConsole();
    } catch (e) { toast(e.message, 'error'); }
  });
  $('#delivered-btn')?.addEventListener('click', async () => {
    try {
      await api('POST', `/api/delivery/orders/${o.id}/delivered`, {});
      toast('Delivered!', 'success');
      showDriverConsole();
    } catch (e) { toast(e.message, 'error'); }
  });
}

// =====================================================================
// Boot
// =====================================================================
async function boot() {
  if (state.token && state.user) {
    try {
      const u = await api('GET', '/api/me');
      state.user = u;
      localStorage.setItem('gg.user', JSON.stringify(u));
      if (u.role === 'CUSTOMER') { await refreshCart(); go(showStores); }
      else if (u.role === 'ASSOCIATE') go(showAssociateConsole);
      else if (u.role === 'DRIVER') go(showDriverConsole);
      return;
    } catch (e) {
      // session expired
      state.token = null; state.user = null;
      localStorage.removeItem('gg.token');
      localStorage.removeItem('gg.user');
    }
  }
  showLogin();
}
boot();

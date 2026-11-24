(() => {
  'use strict';

  function getCsrfHeaders() {
    const token = document.querySelector('meta[name="_csrf"]')?.content;
    const header = document.querySelector('meta[name="_csrf_header"]')?.content || 'X-CSRF-TOKEN';
    const headers = {
      'Content-Type': 'application/json',
      'Accept': 'application/json'
    };
    if (token) {
      headers[header] = token;
    }
    return headers;
  }

  function formatMoney(value) {
    const num = Number(value || 0);
    return num.toLocaleString('uk-UA', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + ' ₴';
  }

  function showToast(message, isError = false) {
    const container = document.getElementById('toast-region');
    if (!container) return;
    const el = document.createElement('div');
    el.className = isError ? 'toast toast-error' : 'toast';
    el.setAttribute('role', isError ? 'alert' : 'status');
    el.textContent = message;
    container.appendChild(el);
    setTimeout(() => el.remove(), 4000);
  }

  function updateHeaderBadge(count) {
    document.querySelectorAll('[data-cart-badge]').forEach((badge) => {
      badge.textContent = String(count);
    });
  }

  async function apiRequest(url, method, body) {
    const options = {
      method,
      headers: getCsrfHeaders(),
      credentials: 'same-origin'
    };
    if (body !== undefined) {
      options.body = JSON.stringify(body);
    }
    const response = await fetch(url, options);
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      const msg = data.message || 'Помилка виконання запиту (' + response.status + ')';
      throw new Error(msg);
    }
    return data;
  }

  const burgerBtn = document.getElementById('mobile-menu-toggle');
  const mobileNav = document.getElementById('mobile-nav');
  if (burgerBtn && mobileNav) {
    burgerBtn.addEventListener('click', () => {
      const expanded = mobileNav.classList.toggle('open');
      burgerBtn.setAttribute('aria-expanded', String(expanded));
    });
  }

  document.addEventListener('click', async (event) => {
    const addBtn = event.target.closest('[data-add-to-cart]');
    if (!addBtn) return;

    const productId = Number(addBtn.dataset.productId);
    const qtyInputId = addBtn.dataset.qtyInput;
    let quantity = 1;
    if (qtyInputId) {
      const input = document.getElementById(qtyInputId);
      quantity = Number(input?.value || 1);
    }

    if (!Number.isInteger(quantity) || quantity <= 0) {
      showToast('Кількість товару має бути не менше 1', true);
      return;
    }

    addBtn.disabled = true;
    try {
      const cart = await apiRequest('/api/cart/items', 'POST', { productId, quantity });
      updateHeaderBadge(cart.totalItemsCount);
      showToast('Товар додано до кошика');
    } catch (err) {
      showToast(err.message, true);
    } finally {
      addBtn.disabled = false;
    }
  });

  function renderCartPage(cart) {
    const root = document.getElementById('cart-page-root');
    if (!root) return;

    updateHeaderBadge(cart.totalItemsCount);

    const itemsContainer = document.getElementById('cart-items-list');
    const emptyBlock = document.getElementById('cart-empty-state');
    const filledLayout = document.getElementById('cart-filled-layout');

    if (!cart.items || cart.items.length === 0) {
      if (itemsContainer) itemsContainer.innerHTML = '';
      if (emptyBlock) emptyBlock.hidden = false;
      if (filledLayout) filledLayout.hidden = true;
      return;
    }

    if (emptyBlock) emptyBlock.hidden = true;
    if (filledLayout) filledLayout.hidden = false;

    if (itemsContainer) {
      itemsContainer.innerHTML = '';
      cart.items.forEach((item) => {
        const row = document.createElement('div');
        row.className = 'cart-item-row';
        row.dataset.productId = String(item.productId);

        const img = document.createElement('img');
        img.src = item.imageUrl || '/images/cpu.svg';
        img.alt = item.name;
        img.style.width = '72px';
        img.style.height = '56px';
        img.style.objectFit = 'contain';

        const info = document.createElement('div');
        const link = document.createElement('a');
        link.href = '/products/' + item.productId;
        link.className = 'product-title';
        link.textContent = item.name;
        info.appendChild(link);

        const meta = document.createElement('div');
        meta.className = 'form-hint';
        meta.textContent = 'Модель: ' + item.model + ' • На складі: ' + item.availableStock + ' шт.';
        info.appendChild(meta);

        const unitPrice = document.createElement('div');
        unitPrice.className = 'form-hint';
        unitPrice.textContent = 'Ціна: ' + formatMoney(item.currentPrice);
        info.appendChild(unitPrice);

        if (item.priceChanged) {
          const warn = document.createElement('div');
          warn.className = 'badge badge-warn';
          warn.style.marginTop = '0.35rem';
          warn.textContent = 'Ціна змінилася: було ' + formatMoney(item.addedPrice);
          info.appendChild(warn);
        }

        const qtyWrap = document.createElement('div');
        qtyWrap.className = 'qty-control';

        const minusBtn = document.createElement('button');
        minusBtn.type = 'button';
        minusBtn.className = 'qty-btn';
        minusBtn.setAttribute('aria-label', 'Зменшити кількість ' + item.name);
        minusBtn.textContent = '−';
        minusBtn.dataset.cartQtyChange = String(item.quantity - 1);
        minusBtn.dataset.productId = String(item.productId);

        const qtyVal = document.createElement('span');
        qtyVal.className = 'qty-value';
        qtyVal.textContent = String(item.quantity);

        const plusBtn = document.createElement('button');
        plusBtn.type = 'button';
        plusBtn.className = 'qty-btn';
        plusBtn.setAttribute('aria-label', 'Збільшити кількість ' + item.name);
        plusBtn.textContent = '+';
        plusBtn.dataset.cartQtyChange = String(item.quantity + 1);
        plusBtn.dataset.productId = String(item.productId);

        qtyWrap.append(minusBtn, qtyVal, plusBtn);

        const rightCol = document.createElement('div');
        rightCol.style.display = 'flex';
        rightCol.style.flexDirection = 'column';
        rightCol.style.alignItems = 'flex-end';
        rightCol.style.gap = '0.4rem';

        const totalEl = document.createElement('strong');
        totalEl.textContent = formatMoney(item.lineTotal);

        const removeBtn = document.createElement('button');
        removeBtn.type = 'button';
        removeBtn.className = 'btn btn-secondary btn-sm';
        removeBtn.textContent = 'Видалити';
        removeBtn.dataset.cartRemove = 'true';
        removeBtn.dataset.productId = String(item.productId);

        rightCol.append(totalEl, removeBtn);
        row.append(img, info, qtyWrap, rightCol);
        itemsContainer.appendChild(row);
      });
    }

    const subtotalEl = document.getElementById('cart-subtotal');
    const discountRow = document.getElementById('cart-discount-row');
    const discountEl = document.getElementById('cart-discount');
    const totalEl = document.getElementById('cart-total');
    const promoAppliedBox = document.getElementById('promo-applied-box');
    const promoCodeLabel = document.getElementById('promo-code-label');
    const promoWarningEl = document.getElementById('promo-warning');

    if (subtotalEl) subtotalEl.textContent = formatMoney(cart.subtotalAmount);
    if (totalEl) totalEl.textContent = formatMoney(cart.totalAmount);
    if (discountEl) discountEl.textContent = '−' + formatMoney(cart.discountAmount);
    if (discountRow) discountRow.hidden = Number(cart.discountAmount) <= 0;

    if (promoAppliedBox && promoCodeLabel) {
      promoAppliedBox.hidden = !cart.promoCode;
      promoCodeLabel.textContent = cart.promoCode || '';
    }
    if (promoWarningEl) {
      promoWarningEl.hidden = !cart.promoWarning;
      promoWarningEl.textContent = cart.promoWarning || '';
    }
  }

  const cartRoot = document.getElementById('cart-page-root');
  if (cartRoot) {
    cartRoot.addEventListener('click', async (event) => {
      const qtyBtn = event.target.closest('[data-cart-qty-change]');
      if (qtyBtn) {
        const productId = Number(qtyBtn.dataset.productId);
        const newQty = Number(qtyBtn.dataset.cartQtyChange);
        if (newQty <= 0) {
          try {
            const cart = await apiRequest('/api/cart/items/' + productId, 'DELETE');
            renderCartPage(cart);
            showToast('Позицію видалено з кошика');
          } catch (err) {
            showToast(err.message, true);
          }
          return;
        }
        try {
          const cart = await apiRequest('/api/cart/items/' + productId, 'PATCH', { quantity: newQty });
          renderCartPage(cart);
        } catch (err) {
          showToast(err.message, true);
        }
        return;
      }

      const removeBtn = event.target.closest('[data-cart-remove]');
      if (removeBtn) {
        const productId = Number(removeBtn.dataset.productId);
        try {
          const cart = await apiRequest('/api/cart/items/' + productId, 'DELETE');
          renderCartPage(cart);
          showToast('Товар видалено з кошика');
        } catch (err) {
          showToast(err.message, true);
        }
      }
    });

    const promoForm = document.getElementById('promo-form');
    if (promoForm) {
      promoForm.addEventListener('submit', async (event) => {
        event.preventDefault();
        const codeInput = document.getElementById('promo-code-input');
        const code = codeInput?.value?.trim() || '';
        if (!code) {
          showToast('Введіть промокод', true);
          return;
        }
        try {
          const cart = await apiRequest('/api/cart/promo', 'POST', { code });
          renderCartPage(cart);
          showToast('Промокод застосовано');
          if (codeInput) codeInput.value = '';
        } catch (err) {
          showToast(err.message, true);
        }
      });
    }

    const removePromoBtn = document.getElementById('remove-promo-btn');
    if (removePromoBtn) {
      removePromoBtn.addEventListener('click', async () => {
        try {
          const cart = await apiRequest('/api/cart/promo', 'DELETE');
          renderCartPage(cart);
          showToast('Промокод скасовано');
        } catch (err) {
          showToast(err.message, true);
        }
      });
    }
  }

  const checkoutForm = document.getElementById('checkout-form');
  if (checkoutForm) {
    checkoutForm.addEventListener('submit', () => {
      const submitBtn = checkoutForm.querySelector('button[type="submit"]');
      if (submitBtn) {
        submitBtn.disabled = true;
        submitBtn.textContent = 'Оформлюємо замовлення...';
      }
    });
  }
})();

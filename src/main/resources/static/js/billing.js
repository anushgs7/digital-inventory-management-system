/*
 * The billing page: keeps the cart, looks up scanned barcodes and sends the sale.
 *
 * Prices shown here are for display only. The server charges its own prices and
 * checks stock again at checkout.
 */
(() => {
    'use strict';

    const page = document.getElementById('billing');
    const { currency, lookupUrl, checkoutUrl, receiptUrl } = page.dataset;
    const csrfToken = document.querySelector('meta[name="_csrf"]').content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]').content;

    const byId = id => document.getElementById(id);
    const STORAGE_KEY = 'stockwise-cart';

    // Kept in the tab's storage so that reloading the page does not lose the bill.
    let cart = JSON.parse(sessionStorage.getItem(STORAGE_KEY) || '[]');

    const money = value => (currency || '₹') + value.toLocaleString('en-US',
        { minimumFractionDigits: 2, maximumFractionDigits: 2 });

    function showMessage(text, kind) {
        const box = byId('message');
        box.textContent = text;
        box.className = 'alert mt-2 alert-' + kind;
    }

    function cell(content, className) {
        const td = document.createElement('td');
        if (className) {
            td.className = className;
        }
        td.append(content);
        return td;
    }

    /* Redraws the table. Text is added as text, never as HTML. */
    function render() {
        byId('cart').replaceChildren(...cart.map(item => {
            const quantity = document.createElement('input');
            quantity.type = 'number';
            quantity.className = 'form-control form-control-sm';
            quantity.min = 1;
            quantity.max = item.available;
            quantity.value = item.quantity;
            quantity.setAttribute('aria-label', 'Quantity of ' + item.name);
            quantity.addEventListener('change', () => {
                const wanted = Math.floor(Number(quantity.value)) || 1;
                item.quantity = Math.min(Math.max(wanted, 1), item.available);
                if (wanted > item.available) {
                    showMessage('Only ' + item.available + ' of ' + item.name + ' in stock.', 'warning');
                }
                render();
            });

            const remove = document.createElement('button');
            remove.type = 'button';
            remove.className = 'btn-close';
            remove.setAttribute('aria-label', 'Remove ' + item.name);
            remove.addEventListener('click', () => {
                cart = cart.filter(other => other !== item);
                render();
            });

            const row = document.createElement('tr');
            row.append(cell(item.name), cell(money(item.price)), cell(quantity),
                cell(money(item.price * item.quantity), 'text-end'), cell(remove));
            return row;
        }));

        byId('total').textContent = money(cart.reduce((sum, item) => sum + item.price * item.quantity, 0));
        byId('empty').classList.toggle('d-none', cart.length > 0);
        byId('checkout').disabled = cart.length === 0;
        sessionStorage.setItem(STORAGE_KEY, JSON.stringify(cart));
    }

    /* Reads the server's JSON reply, turning failures into readable errors. */
    async function call(url, options) {
        const response = await fetch(url, options);
        const isJson = (response.headers.get('content-type') || '').includes('json');
        if (response.status === 401 || response.status === 403 || response.redirected || !isJson) {
            throw new Error('You may have been logged out. Reload the page and try again.');
        }
        const body = await response.json();
        if (!response.ok) {
            throw new Error(body.message || 'Something went wrong.');
        }
        return body;
    }

    async function addByBarcode(code) {
        try {
            const product = await call(lookupUrl + '?code=' + encodeURIComponent(code));
            let item = cart.find(other => other.id === product.id);
            const wanted = (item ? item.quantity : 0) + 1;
            if (wanted > product.available) {
                showMessage(product.available === 0
                    ? product.name + ' is out of stock or expired.'
                    : 'Only ' + product.available + ' of ' + product.name + ' in stock.', 'warning');
                return;
            }
            if (!item) {
                item = { id: product.id };
                cart.push(item);
            }
            Object.assign(item, {
                name: product.name,
                price: product.sellingPrice,
                available: product.available,
                quantity: wanted
            });
            render();
            showMessage('Added ' + product.name, 'success');
        } catch (error) {
            showMessage(error.message, 'danger');
        }
    }

    // Scans can arrive faster than the server answers, so they are handled in order.
    let queue = Promise.resolve();
    const enqueue = code => { queue = queue.then(() => addByBarcode(code)); };

    byId('add-form').addEventListener('submit', event => {
        event.preventDefault();          // also catches Enter from a USB scanner
        const input = byId('barcode');
        const code = input.value.trim();
        input.value = '';
        input.focus();
        if (code) {
            enqueue(code);
        }
    });

    byId('clear').addEventListener('click', () => {
        cart = [];
        render();
    });

    byId('checkout').addEventListener('click', async () => {
        const button = byId('checkout');
        button.disabled = true;          // prevents billing twice on a double tap
        try {
            const result = await call(checkoutUrl, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', [csrfHeader]: csrfToken },
                body: JSON.stringify({
                    items: cart.map(item => ({ productId: item.id, quantity: item.quantity }))
                })
            });
            sessionStorage.removeItem(STORAGE_KEY);
            window.location.assign(receiptUrl + result.saleId);
        } catch (error) {
            showMessage(error.message, 'danger');
            button.disabled = false;
        }
    });

    StockWiseScanner.attach({ button: 'scan-button', view: 'scanner', onCode: enqueue });
    render();
})();

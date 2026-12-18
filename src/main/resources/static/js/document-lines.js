/*
 * Редактор строк документа: приёмка, списание, касса (шаблон fragments/lines.html).
 *
 * Главная идея: строки — это обычные поля HTML-формы. Скрипт только помогает:
 *   1) ищет товар через /api/products?q=… и /api/products/barcode/{код};
 *   2) добавляет строку, копируя <template id="line-template">;
 *   3) перед отправкой даёт полям имена lines[0].productId, lines[0].quantity…
 *      строго подряд — Spring соберёт из них список form.lines;
 *   4) считает суммы (только для показа — сервер всё равно считает сам).
 * Проведение документа — обычный POST формы (ADR-012).
 */
(function () {
    'use strict';

    var root = document.querySelector('[data-document-lines]');
    if (!root) {
        return;
    }

    var mode = root.dataset.mode;                 // receipt | write-off | sale
    var form = root.closest('form');
    var tbody = root.querySelector('[data-rows]');
    var template = document.getElementById('line-template');
    var search = root.querySelector('[data-search]');
    var results = root.querySelector('[data-results]');
    var message = root.querySelector('[data-search-message]');
    var emptyNote = root.querySelector('[data-empty]');
    var totalCell = root.querySelector('[data-total]');

    var money = new Intl.NumberFormat('ru-RU', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
    var qty = new Intl.NumberFormat('ru-RU', { maximumFractionDigits: 3 });

    // ---------- строки ----------

    function rows() {
        return Array.prototype.slice.call(tbody.querySelectorAll('[data-row]'));
    }

    function field(row, name) {
        return row.querySelector('[data-field="' + name + '"]');
    }

    /** Имена полей по порядку строк: lines[0].x, lines[1].x … и номера строк. */
    function renumber() {
        rows().forEach(function (row, i) {
            row.querySelectorAll('[data-field]').forEach(function (input) {
                input.name = 'lines[' + i + '].' + input.dataset.field;
            });
            row.querySelector('[data-index]').textContent = String(i + 1);
        });
        emptyNote.hidden = rows().length > 0;
        recalc();
    }

    function recalc() {
        if (!totalCell) {
            return;
        }
        var total = 0;
        rows().forEach(function (row) {
            var q = parseFloat(field(row, 'quantity').value) || 0;
            var p = parseFloat(field(row, 'price').value) || 0;
            var sum = q * p;
            total += sum;
            row.querySelector('[data-sum]').textContent = money.format(sum) + ' ₽';
        });
        totalCell.textContent = money.format(total) + ' ₽';
    }

    function findRow(productId) {
        return rows().find(function (row) {
            return field(row, 'productId').value === String(productId);
        });
    }

    /** Добавить товар (hit — объект из /api/products). */
    function addProduct(hit) {
        var existing = findRow(hit.id);
        if (existing) {
            var quantity = field(existing, 'quantity');
            if (mode === 'sale') {
                // В кассе повторный скан того же товара = +1 к количеству.
                quantity.value = String((parseFloat(quantity.value) || 0) + 1);
                recalc();
            }
            quantity.focus();
            quantity.select();
            return;
        }

        var row = template.content.firstElementChild.cloneNode(true);
        var label = hit.article + ' — ' + hit.name;
        field(row, 'productId').value = hit.id;
        field(row, 'label').value = label;
        field(row, 'unitCode').value = hit.unitCode;
        row.querySelector('[data-label-text]').textContent = label;
        row.querySelector('[data-unit-text]').textContent = hit.unitCode;
        if (mode !== 'receipt') {
            row.querySelector('[data-hint]').textContent = 'на складе: ' + qty.format(hit.balance || 0) + ' ' + hit.unitCode;
        }
        if (mode === 'sale') {
            field(row, 'price').value = hit.price;
            row.querySelector('[data-price-text]').textContent = money.format(hit.price) + ' ₽';
        }
        tbody.appendChild(row);
        renumber();

        var focusField = mode === 'sale' ? search : field(row, 'quantity');
        focusField.focus();
        if (focusField.select) {
            focusField.select();
        }
    }

    tbody.addEventListener('click', function (event) {
        var button = event.target.closest('[data-remove]');
        if (button) {
            button.closest('[data-row]').remove();
            renumber();
            search.focus();
        }
    });

    tbody.addEventListener('input', recalc);

    form.addEventListener('submit', function (event) {
        renumber();
        if (rows().length === 0) {
            event.preventDefault();
            message.textContent = 'Добавьте хотя бы одну строку.';
            search.focus();
        }
    });

    // ---------- поиск ----------

    var timer = null;
    var lastHits = [];

    function hideResults() {
        results.classList.add('hidden');
        results.innerHTML = '';
        lastHits = [];
    }

    function showResults(hits) {
        lastHits = hits;
        results.innerHTML = '';
        if (hits.length === 0) {
            var none = document.createElement('div');
            none.className = 'px-3 py-2 text-sm text-slate-500';
            none.textContent = 'Ничего не найдено';
            results.appendChild(none);
        }
        hits.forEach(function (hit) {
            var item = document.createElement('button');
            item.type = 'button';
            item.className = 'flex w-full items-center justify-between gap-4 px-3 py-2 text-left text-sm hover:bg-slate-100';
            var left = document.createElement('span');
            left.textContent = hit.article + ' — ' + hit.name;
            var right = document.createElement('span');
            right.className = 'whitespace-nowrap text-slate-500';
            right.textContent = qty.format(hit.balance || 0) + ' ' + hit.unitCode + ' · ' + money.format(hit.price) + ' ₽';
            item.appendChild(left);
            item.appendChild(right);
            item.addEventListener('click', function () {
                addProduct(hit);
                search.value = '';
                hideResults();
            });
            results.appendChild(item);
        });
        results.classList.remove('hidden');
    }

    function getJson(url) {
        return fetch(url, { headers: { 'Accept': 'application/json' } }).then(function (response) {
            if (response.status === 404) {
                return null;
            }
            if (!response.ok) {
                throw new Error('HTTP ' + response.status);
            }
            return response.json();
        });
    }

    search.addEventListener('input', function () {
        clearTimeout(timer);
        message.textContent = '';
        var q = search.value.trim();
        if (q.length < 2) {
            hideResults();
            return;
        }
        // Ждём паузу 250 мс, чтобы не делать запрос на каждую букву.
        timer = setTimeout(function () {
            getJson('/api/products?q=' + encodeURIComponent(q))
                .then(function (hits) {
                    if (search.value.trim() === q) {
                        showResults(hits || []);
                    }
                })
                .catch(function () { message.textContent = 'Поиск не удался, попробуйте ещё раз.'; });
        }, 250);
    });

    // Enter в поле поиска: штрихкод (одни цифры) — ищем точный товар; иначе берём первый из списка.
    // Сканер штрихкодов «печатает» цифры и нажимает Enter — это тот же случай.
    search.addEventListener('keydown', function (event) {
        if (event.key === 'Escape') {
            hideResults();
            return;
        }
        if (event.key !== 'Enter') {
            return;
        }
        event.preventDefault(); // не отправлять форму
        var q = search.value.trim();
        if (!q) {
            return;
        }
        if (/^\d{8,14}$/.test(q)) {
            clearTimeout(timer);
            getJson('/api/products/barcode/' + encodeURIComponent(q))
                .then(function (hit) {
                    if (hit) {
                        addProduct(hit);
                        search.value = '';
                        hideResults();
                    } else {
                        message.textContent = 'Товар со штрихкодом ' + q + ' не найден';
                        search.select();
                    }
                })
                .catch(function () { message.textContent = 'Поиск не удался, попробуйте ещё раз.'; });
        } else if (lastHits.length > 0) {
            addProduct(lastHits[0]);
            search.value = '';
            hideResults();
        }
    });

    document.addEventListener('click', function (event) {
        if (!root.contains(event.target)) {
            hideResults();
        }
    });

    renumber();
})();

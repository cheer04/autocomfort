/*
 * Мелочи для всех страниц (ADR-018: обычный JS без фреймворков).
 *  - data-autosubmit: выпадающий список сам отправляет форму при выборе.
 *    data-reset="a,b" — какие поля очистить перед отправкой (сменили марку —
 *    модель и поколение больше не подходят).
 *  - data-once: кнопка блокируется после отправки формы, чтобы двойной щелчок
 *    не провёл документ дважды.
 */
(function () {
    'use strict';

    document.querySelectorAll('[data-autosubmit]').forEach(function (select) {
        select.addEventListener('change', function () {
            var form = select.form;
            (select.dataset.reset || '').split(',').filter(Boolean).forEach(function (name) {
                var field = form.elements[name.trim()];
                if (field) {
                    field.value = '';
                }
            });
            form.submit();
        });
    });

    document.querySelectorAll('form').forEach(function (form) {
        form.addEventListener('submit', function () {
            // submit срабатывает только если браузерная проверка (required, min) прошла.
            form.querySelectorAll('[data-once]').forEach(function (button) {
                // Блокируем на следующем шаге: иначе заблокированная кнопка не попадёт в отправку.
                setTimeout(function () { button.disabled = true; }, 0);
            });
        });
    });
})();

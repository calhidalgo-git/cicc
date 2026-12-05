// Editor de teoría: agregar, quitar y reordenar bloques. El orden se guarda en el campo oculto
// «position» de cada bloque; el servidor vuelve a numerarlos desde 1 al guardar.
(() => {
    const form = document.querySelector('[data-section-editor]');
    if (!form) return;
    const list = form.querySelector('[data-blocks]');
    const template = form.querySelector('[data-empty-block]');
    const total = form.querySelector('input[name="blocks-TOTAL_FORMS"]');

    const renumber = () => {
        list.querySelectorAll('[data-block]').forEach((block, index) => {
            const position = block.querySelector('[data-position]');
            if (position) position.value = String(index + 1);
            const label = block.querySelector('[data-block-label]');
            if (label) label.textContent = `#${index + 1}`;
        });
    };

    list.addEventListener('click', (event) => {
        const button = event.target.closest('[data-move]');
        if (!button) return;
        const block = button.closest('[data-block]');
        if (button.dataset.move === '-1' && block.previousElementSibling) {
            list.insertBefore(block, block.previousElementSibling);
        } else if (button.dataset.move === '1' && block.nextElementSibling) {
            list.insertBefore(block.nextElementSibling, block);
        }
        renumber();
        button.focus();
    });

    list.addEventListener('change', (event) => {
        if (event.target.name && event.target.name.endsWith('-DELETE')) {
            event.target.closest('[data-block]').style.opacity = event.target.checked ? '0.5' : '';
        }
    });

    form.querySelector('[data-add-block]')?.addEventListener('click', () => {
        const index = Number(total.value);
        const html = template.innerHTML.replaceAll('__prefix__', String(index));
        list.insertAdjacentHTML('beforeend', html);
        total.value = String(index + 1);
        renumber();
        list.lastElementChild.querySelector('input:not([type="hidden"])')?.focus();
    });

    renumber();
})();

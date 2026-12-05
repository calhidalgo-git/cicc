// Comportamiento del marco de la aplicación: tema, menú lateral, submenús y menú del usuario.
// Las preferencias se guardan en localStorage con las mismas claves que usaba Angular
// (cicc.theme) y otras nuevas (cicc.sidebar, cicc.nav-open). Sin almacenamiento, todo sigue
// funcionando con los valores por defecto.
(() => {
    const root = document.documentElement;
    const shell = document.querySelector('.shell');
    const store = {
        get(key) {
            try {
                return localStorage.getItem(key);
            } catch (_) {
                return null;
            }
        },
        set(key, value) {
            try {
                localStorage.setItem(key, value);
            } catch (_) {}
        },
    };

    // Tema claro u oscuro.
    const themeButton = document.querySelector('[data-theme-toggle]');
    const paintThemeButton = () => {
        if (!themeButton) return;
        const dark = root.classList.contains('theme-dark');
        themeButton.textContent = dark ? '☀' : '☾';
        themeButton.setAttribute('aria-label', dark ? themeButton.dataset.light : themeButton.dataset.dark);
        themeButton.title = themeButton.getAttribute('aria-label');
    };
    paintThemeButton();
    themeButton?.addEventListener('click', () => {
        const dark = root.classList.toggle('theme-dark');
        store.set('cicc.theme', dark ? 'dark' : 'light');
        paintThemeButton();
    });

    // Idioma: el selector envía su formulario al cambiar.
    document.querySelectorAll('[data-language-select]').forEach((select) => {
        select.addEventListener('change', () => select.form.submit());
    });

    if (!shell) return;

    // Menú lateral: en escritorio se colapsa a iconos; en pantallas angostas se abre como panel.
    const narrow = window.matchMedia('(max-width: 900px)');
    document.querySelector('[data-sidebar-toggle]')?.addEventListener('click', () => {
        if (narrow.matches) {
            shell.classList.toggle('mobile-open');
            return;
        }
        const collapsed = root.classList.toggle('sidebar-collapsed');
        store.set('cicc.sidebar', collapsed ? 'collapsed' : 'expanded');
    });
    document.querySelector('.scrim')?.addEventListener('click', () => shell.classList.remove('mobile-open'));
    document.addEventListener('keydown', (event) => {
        if (event.key === 'Escape') shell.classList.remove('mobile-open');
    });

    // Submenús (Biblioteca): abiertos si contienen la sección actual o si la persona los abrió.
    let open = [];
    try {
        open = JSON.parse(store.get('cicc.nav-open') || '[]');
    } catch (_) {}
    document.querySelectorAll('[data-nav-toggle]').forEach((button) => {
        const slug = button.dataset.navToggle;
        const children = document.getElementById(button.getAttribute('aria-controls'));
        if (!children) return;
        const expanded = button.dataset.current === 'true' || open.includes(slug);
        children.hidden = !expanded;
        button.setAttribute('aria-expanded', String(expanded));
        button.addEventListener('click', (event) => {
            event.preventDefault();
            const next = children.hidden;
            children.hidden = !next;
            button.setAttribute('aria-expanded', String(next));
            open = open.filter((item) => item !== slug);
            if (next) open.push(slug);
            store.set('cicc.nav-open', JSON.stringify(open));
        });
    });

    // El menú conserva su desplazamiento entre páginas.
    const sidebar = document.querySelector('.sidebar');
    const scrollKey = 'cicc:menu-scroll';
    try {
        const saved = Number(sessionStorage.getItem(scrollKey));
        if (Number.isFinite(saved)) sidebar.scrollTop = saved;
    } catch (_) {}
    const saveScroll = () => {
        try {
            sessionStorage.setItem(scrollKey, String(sidebar.scrollTop));
        } catch (_) {}
    };
    sidebar.addEventListener('scroll', saveScroll, {passive: true});
    window.addEventListener('pagehide', saveScroll);

    // Menú del usuario: se cierra al hacer clic fuera o con Escape.
    const userMenu = document.querySelector('.user-menu');
    if (userMenu) {
        document.addEventListener('click', (event) => {
            if (!userMenu.contains(event.target)) userMenu.open = false;
        });
        document.addEventListener('keydown', (event) => {
            if (event.key === 'Escape') userMenu.open = false;
        });
    }
})();

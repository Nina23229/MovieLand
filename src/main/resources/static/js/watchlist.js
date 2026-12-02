// Watchlist: dodavanje i uklanjanje naslova bez ponovnog učitavanja stranice.
// Podatke (prijavljen ili ne, CSRF token) čita iz #watchlist-config u zaglavlju.
const watchlistConfig = document.querySelector('#watchlist-config');
const isLoggedIn = watchlistConfig?.dataset.loggedIn === 'true';
const toast = document.querySelector('#toast');
let toastTimer;

// Prikazuje malu poruku dole na ekranu.
// parts je lista delova: običan tekst ili {text, href} za link.
// Tekst se dodaje kao textContent, pa naziv naslova ne može da "pokvari" HTML.
function showToast(parts, kind) {
    toast.replaceChildren();
    parts.forEach((part) => {
        if (typeof part === 'string') {
            toast.append(part);
        } else if (part.href) {
            const link = document.createElement('a');
            link.href = part.href;
            link.textContent = part.text;
            toast.append(link);
        } else {
            const strong = document.createElement('strong');
            strong.textContent = part.text;
            toast.append(strong);
        }
    });
    toast.className = `toast toast--${kind} is-visible`;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toast.classList.remove('is-visible'), 5000);
}

function showLoginToast() {
    showToast([
        { text: 'You are not logged in.' },
        ' Please ',
        { text: 'log in', href: '/login' },
        ' or ',
        { text: 'sign up', href: '/registracija' },
        ' to have your own Watchlist.'
    ], 'info');
}

// Menja izgled svih dugmadi za isti naslov (na stranici ih može biti više).
function updateButtons(key, saved) {
    document.querySelectorAll('.watchlist-add').forEach((button) => {
        if (button.dataset.key !== key) return;
        button.classList.toggle('is-saved', saved);
        button.setAttribute('aria-pressed', String(saved));
        button.querySelector('.watchlist-add-label').textContent = saved ? 'In Watchlist' : 'Add to Watchlist';
    });
}

// Brojač pored dugmeta Watchlist u zaglavlju.
function updateCount(count) {
    const badge = document.querySelector('.watchlist-count');
    if (!badge) return;
    badge.textContent = count;
    badge.classList.toggle('is-empty', count === 0);
}

// Na stranici /watchlist uklonjen naslov odmah nestaje sa liste.
function removeCard(button) {
    if (!document.body.classList.contains('watchlist-page')) return;
    button.closest('.card')?.remove();

    const left = document.querySelectorAll('.cards .card').length;
    const total = document.querySelector('#watchlist-total');
    if (total) total.textContent = `${left} ${left === 1 ? 'title' : 'titles'}`;
    if (left === 0) document.querySelector('.watchlist-empty')?.removeAttribute('hidden');
}

async function toggleWatchlist(button) {
    const key = button.dataset.key;
    const title = button.dataset.title;
    const saved = button.classList.contains('is-saved');
    const headers = {};
    if (watchlistConfig.dataset.csrfHeader) {
        headers[watchlistConfig.dataset.csrfHeader] = watchlistConfig.dataset.csrfToken;
    }

    button.disabled = true;
    try {
        const response = await fetch(`/api/watchlist/${encodeURIComponent(key)}`, {
            method: saved ? 'DELETE' : 'POST',
            headers
        });
        // Sesija je istekla u međuvremenu: korisnik više nije prijavljen.
        if (response.status === 401) {
            showLoginToast();
            return;
        }
        if (!response.ok) throw new Error(`HTTP ${response.status}`);

        const data = await response.json();
        updateButtons(key, data.inWatchlist);
        updateCount(data.count);

        if (data.inWatchlist) {
            showToast([{ text: title }, ' was added to your ', { text: 'Watchlist', href: '/watchlist' }, '.'], 'success');
        } else {
            removeCard(button);
            showToast([{ text: title }, ' was removed from your Watchlist.'], 'success');
        }
    } catch (error) {
        showToast(['Something went wrong. Refresh the page and try again.'], 'error');
    } finally {
        button.disabled = false;
    }
}

document.addEventListener('click', (event) => {
    // Dugme Watchlist u zaglavlju za gosta.
    if (event.target.closest('.watchlist-guest')) {
        showLoginToast();
        return;
    }

    const button = event.target.closest('.watchlist-add');
    if (!button) return;

    if (!isLoggedIn) {
        showLoginToast();
        return;
    }
    toggleWatchlist(button);
});

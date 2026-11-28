const catalogMenu = document.querySelector('#catalog-menu');
const catalogMenuButton = document.querySelector('.catalog-menu-button');
const cards = [...document.querySelectorAll('#katalog .card')];

catalogMenuButton.addEventListener('click', () => catalogMenu.showModal());
catalogMenu.addEventListener('click', (event) => {
    if (event.target !== catalogMenu) return;

    const bounds = catalogMenu.getBoundingClientRect();
    if (event.clientX > bounds.right) catalogMenu.close();
});

const genreOf = (card) => card.querySelector('.card-content p').textContent.split('·')[1]?.trim();
const genres = [...new Set(cards.map(genreOf).filter(Boolean))];
genres.sort((first, second) => first.localeCompare(second, 'sr-Latn'));

const genreOptions = catalogMenu.querySelector('.genre-options');
for (const genre of genres) {
    const link = document.createElement('a');
    link.href = '/?' + new URLSearchParams({ zanr: genre }) + '#katalog';
    link.textContent = genre;
    genreOptions.append(link);
}

const filters = new URLSearchParams(location.search);
const genre = filters.get('zanr');
const category = filters.get('kategorija');
const types = { filmovi: 'Film', serije: 'Serija' };
const type = Object.hasOwn(types, category) ? types[category] : null;
const topRated = category === 'najbolje-ocenjeno';

if (cards.length && (genre || type || topRated)) {
    for (const card of cards) {
        card.hidden = topRated ||
            Boolean(genre && genreOf(card) !== genre) ||
            Boolean(type && card.querySelector('.badge').textContent.trim() !== type);
    }

    const heading = document.querySelector('#katalog h2');
    heading.textContent = genre || ({ filmovi: 'Filmovi', serije: 'Serije' }[category]) || 'Najbolje ocenjeno';

    const status = document.querySelector('.catalog-status');
    if (cards.every((card) => card.hidden)) {
        status.textContent = topRated ? 'Ocene još nisu dostupne.' : 'Nema naslova za izabrane filtere.';
        status.hidden = false;
    }

    const reset = document.createElement('a');
    reset.href = '/#katalog';
    reset.textContent = 'Prikaži ceo katalog';
    document.querySelector('#katalog .section-heading span').replaceChildren(reset);
}
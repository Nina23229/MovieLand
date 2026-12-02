// Admin forma: pregled postera pre slanja i dodavanje/uklanjanje blokova za nove sezone.
const MAX_POSTER_BYTES = 5 * 1024 * 1024;
const POSTER_TYPES = ['image/jpeg', 'image/png', 'image/webp'];

const posterInput = document.querySelector('#poster-file');
const posterPreview = document.querySelector('#poster-preview');
const posterEmpty = document.querySelector('#poster-empty');
const posterName = document.querySelector('#poster-name');
const posterError = document.querySelector('#poster-error');

// Kad admin izabere sliku: proveri tip i veličinu, pa je odmah prikaži.
posterInput?.addEventListener('change', () => {
    const file = posterInput.files[0];
    posterError.hidden = true;
    if (!file) {
        posterName.textContent = 'No file selected';
        return;
    }
    let problem = null;
    if (!POSTER_TYPES.includes(file.type)) problem = 'The poster must be a JPG, PNG or WEBP image.';
    else if (file.size > MAX_POSTER_BYTES) problem = 'The poster can be at most 5 MB.';
    if (problem) {
        posterError.textContent = problem;
        posterError.hidden = false;
        posterInput.value = '';
        posterName.textContent = 'No file selected';
        return;
    }
    posterName.textContent = file.name;
    posterPreview.src = URL.createObjectURL(file);
    posterPreview.hidden = false;
    posterEmpty.hidden = true;
});

const seasonList = document.querySelector('#season-list');
const seasonTemplate = document.querySelector('#season-template');

// Blokovi se numerišu posle sezona koje serija već ima (data-first-number).
function numberSeasons() {
    const first = Number(seasonList.dataset.firstNumber || 1);
    seasonList.querySelectorAll('.admin-season-title').forEach((title, index) => {
        title.textContent = `Season ${first + index}`;
    });
}

if (seasonList && seasonTemplate) {
    document.querySelector('#add-season').addEventListener('click', () => {
        seasonList.append(seasonTemplate.content.cloneNode(true));
        numberSeasons();
        seasonList.lastElementChild.querySelector('textarea').focus();
    });
    seasonList.addEventListener('click', (event) => {
        const remove = event.target.closest('[data-remove-season]');
        if (!remove) return;
        remove.closest('.admin-season').remove();
        numberSeasons();
    });
    numberSeasons();
}

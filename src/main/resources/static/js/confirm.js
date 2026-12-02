// Forme sa atributom data-confirm (npr. brisanje) pre slanja traže potvrdu.
document.addEventListener('submit', (event) => {
    const form = event.target;
    if (form.dataset.confirm && !window.confirm(form.dataset.confirm)) {
        event.preventDefault();
    }
});

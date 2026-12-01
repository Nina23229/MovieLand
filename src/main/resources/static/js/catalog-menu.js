const catalogMenu = document.querySelector('#catalog-menu');
const catalogMenuButton = document.querySelector('.catalog-menu-button');

catalogMenuButton.addEventListener('click', () => catalogMenu.showModal());
catalogMenu.addEventListener('click', (event) => {
    if (event.target !== catalogMenu) return;

    const bounds = catalogMenu.getBoundingClientRect();
    if (event.clientX > bounds.right) catalogMenu.close();
});

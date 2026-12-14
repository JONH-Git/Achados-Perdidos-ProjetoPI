$(document).ready(function () {
    var form = $('#formFiltro');

    // Busca a tabela no servidor (Objetos.filtrar) e troca só essa parte da página
    function filtrar() {
        $.get(form.data('url'), form.serialize())
            .done(function (html) {
                $('#areaTabela').html(html);
            })
            .fail(function () {
                $('#areaTabela').html('<p class="empty-message">Não foi possível carregar os objetos. Tente novamente.</p>');
            });
    }

    // Mudou o status: filtra na hora
    $('#filtroStatus').on('change', filtrar);

    // Clicou em "Buscar" (ou apertou Enter): filtra sem recarregar a página
    form.on('submit', function (event) {
        event.preventDefault();
        filtrar();
    });
});
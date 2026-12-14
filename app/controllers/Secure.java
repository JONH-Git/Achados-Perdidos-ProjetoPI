package controllers;

import models.Status;
import models.Usuario;
import play.mvc.Before;
import play.mvc.Controller;

public class Secure extends Controller {

    // Páginas públicas (não exigem login): lista de objetos (e o filtro ajax) e cadastro de usuário.
    // Dentro de Usuarios.salvar o controller confere se é cadastro novo ou edição.
    @Before(unless = {"Objetos.listar", "Objetos.filtrar", "Usuarios.form", "Usuarios.salvar"})
    static void autenticar() {
        if (usuarioLogado() == null) {
            session.clear();
            flash.error("Login necessário!");
            Login.form();
        }
    }

    @Before(only = {"Usuarios.listar"})
    static void verificarAdm() {
        Usuario usuario = usuarioLogado();
        if (usuario == null || !usuario.isAdm()) {
            flash.error("O usuário não tem permissão para esta operação!");
            Application.index();
        }
    }

    // Devolve o usuário logado (ou null se for visitante / conta removida).
    // Sempre consulta o banco, então se o usuário for removido ou deixar de ser ADM, vale na hora.
    static Usuario usuarioLogado() {
        String id = session.get("usuarioId");
        if (id == null) {
            return null;
        }
        return Usuario.find("id = ?1 and status = ?2", Long.parseLong(id), Status.ATIVO).first();
    }
}
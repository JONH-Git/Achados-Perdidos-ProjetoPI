package controllers;

import models.Status;
import models.Usuario;
import play.mvc.Controller;

public class Login extends Controller {

    public static void form() {
        render();
    }

    public static void logar(String email, String senha) {

        if (email == null || email.trim().isEmpty() || senha == null || senha.trim().isEmpty()) {
            flash.error("As credenciais devem ser informadas!");
            form();
        }

        Usuario usuario = Usuario.find("email = ?1 and senha = ?2 and status = ?3", email.trim(), senha, Status.ATIVO).first();

        if (usuario == null) {
            flash.error("Credenciais inválidas!");
            form();
        }

        // Limpa qualquer sessão anterior (evita sobrar a marca de ADM de outro login)
        session.clear();
        session.put("usuarioId", usuario.id);

        if (usuario.isAdm()) {
            session.put("ADM", true);
        }

        flash.success("Saudações, " + usuario.nome);

        Application.index();
    }

    public static void deslogar() {

        if (session.contains("usuarioId")) {
            flash.put("info", "Usuario deslogado");
        }

        session.clear();
        Application.index();
    }

}
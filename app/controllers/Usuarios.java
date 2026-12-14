package controllers;

import models.Objeto;
import models.Status;
import models.TipoUsuario;
import models.Usuario;
import play.data.validation.Valid;
import play.data.validation.Validation;
import play.mvc.Controller;
import play.mvc.With;

import java.util.List;

@With(Secure.class)
public class Usuarios extends Controller {

    public static void form() {
        Usuario usuarioLogado = Secure.usuarioLogado();

        // Quem já está logado (e não é ADM) não precisa se cadastrar de novo
        if (usuarioLogado != null && !usuarioLogado.isAdm()) {
            flash.put("info", "Você já possui cadastro!");
            Application.index();
        }

        render();
    }

    public static void salvar(@Valid Usuario usuario) {
        Usuario usuarioLogado = Secure.usuarioLogado();
        boolean novo = (usuario.id == null);

        if (novo) {
            // Cadastro novo: visitante se cadastra, ADM cadastra outros, usuário comum logado não
            if (usuarioLogado != null && !usuarioLogado.isAdm()) {
                flash.error("Você já possui cadastro!");
                Application.index();
            }
        } else {
            // Edição: precisa estar logado e ser o dono da conta (ou ADM)
            if (usuarioLogado == null) {
                usuario.refresh();
                flash.error("Login necessário!");
                Login.form();
            }
            if (usuario.status != Status.ATIVO || !usuario.podeSerAlteradoPor(usuarioLogado)) {
                usuario.refresh(); // descarta qualquer alteração que veio do formulário
                flash.error("O usuário não tem permissão para esta operação!");
                perfil(null);
            }
        }

        if (Validation.hasErrors()) {
            flash.now("error", "Falha no cadastro!");
            renderTemplate("Usuarios/form.html", usuario);
        }

        usuario.save();

        // Visitante que acabou de se cadastrar: vai para o login
        if (novo && usuarioLogado == null) {
            flash.success("Boas vindas, " + usuario.nome + "!");
            flash.put("info", "Realize o login!");
            Login.form();
        }

        // ADM cadastrando outra pessoa
        if (novo) {
            flash.success("Usuário cadastrado com sucesso!");
            listar(null);
        }

        // Edição
        flash.success("Informações atualizadas!");
        if (usuario.id.equals(usuarioLogado.id)) {
            perfil(null);
        }
        listar(null);
    }

    // perfil() sem id = perfil de quem está logado; perfil(id) = perfil de outro usuário
    public static void perfil(Long id) {
        Usuario usuarioLogado = Secure.usuarioLogado();
        Usuario usuario;

        if (id == null) {
            usuario = usuarioLogado;
        } else {
            usuario = Usuario.find("id = ?1 and status = ?2", id, Status.ATIVO).first();
        }

        if (usuario == null) {
            flash.error("Usuário não encontrado!");
            Application.index();
        }

        if (!usuario.podeSerVistoPor(usuarioLogado)) {
            flash.error("Você não tem permissão para ver este perfil!");
            Application.index();
        }

        boolean meuPerfil = usuario.id.equals(usuarioLogado.id);
        List<Objeto> objetos = Objeto.find("usuario = ?1 and status = ?2 order by id desc", usuario, Status.ATIVO).fetch();

        render(usuario, usuarioLogado, meuPerfil, objetos);
    }

    public static void listar(String filtro) {
        List<Usuario> usuarios;
        if (filtro != null && !filtro.trim().isEmpty()) {
            String termo = "%" + filtro.trim().toLowerCase() + "%";
            usuarios = Usuario.find("status = ?1 and lower(nome) like ?2", Status.ATIVO, termo).fetch();
        } else {
            usuarios = Usuario.find("status = ?1", Status.ATIVO).fetch();
        }

        render(usuarios, filtro);
    }

    public static void editar(Long id) {
        Usuario usuarioLogado = Secure.usuarioLogado();
        Usuario usuario = Usuario.find("id = ?1 and status = ?2", id, Status.ATIVO).first();

        if (usuario == null) {
            flash.error("Usuário não encontrado!");
            perfil(null);
        }

        if (!usuario.podeSerAlteradoPor(usuarioLogado)) {
            flash.error("O usuário não tem permissão para esta operação!");
            perfil(null);
        }

        renderTemplate("Usuarios/form.html", usuario);
    }

    public static void remover(Long id) {
        Usuario usuarioLogado = Secure.usuarioLogado();
        Usuario usuario = Usuario.find("id = ?1 and status = ?2", id, Status.ATIVO).first();

        if (usuario == null) {
            flash.error("Usuário não encontrado!");
            perfil(null);
        }

        // Usuário comum só remove a própria conta; ADM pode remover qualquer uma
        if (!usuario.podeSerAlteradoPor(usuarioLogado)) {
            flash.error("O usuário não tem permissão para esta operação!");
            perfil(null);
        }

        // Evita ficar sem nenhum administrador no sistema
        if (usuario.isAdm() && Usuario.count("tipoUsuario = ?1 and status = ?2", TipoUsuario.ADM, Status.ATIVO) <= 1) {
            flash.error("Não é possível remover o único administrador do sistema!");
            perfil(null);
        }

        // Exclusão lógica
        usuario.status = Status.INATIVO;
        usuario.save();

        flash.success("Conta removida com sucesso!");

        if (usuario.id.equals(usuarioLogado.id)) {
            Login.deslogar();
        }

        listar(null);
    }
}
package models;

import play.data.binding.NoBinding;
import play.data.validation.*;
import play.db.jpa.Model;

import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;

@Entity
public class Usuario extends Model {

    @Required(message = "Informe o seu nome.")
    @MinSize(value = 4, message = "O nome deve ter pelo menos 4 caracteres.")
    public String nome;

    @Required(message = "Informe uma senha.")
    @MinSize(value = 6, message = "A senha deve ter pelo menos 6 caracteres.")
    public String senha;

    @Required(message = "Informe o seu e-mail.")
    @Email(message = "E-mail inválido. Use o formato nome@exemplo.com.")
    @Unique(message = "Este e-mail já está cadastrado.")
    public String email;

    // Opcional (o formulário diz "Turma (opcional)"; os ADMs não têm turma)
    public String turma;

    @Required(message = "Informe o seu telefone.")
    @MinSize(value = 9, message = "O telefone deve ter exatamente 9 caracteres, no formato 9999-9999.")
    @MaxSize(value = 9, message = "O telefone deve ter exatamente 9 caracteres, no formato 9999-9999.")
    @Unique(message = "Este telefone já está cadastrado.")
    public String telefone;

    // @NoBinding nos dois campos abaixo: ninguém pode se tornar ADM
    // nem reativar uma conta mexendo no formulário.
    @NoBinding
    @Enumerated(EnumType.STRING)
    public Status status;

    @NoBinding
    @Enumerated(EnumType.STRING)
    public TipoUsuario tipoUsuario;

    public Usuario() {
        this.status = Status.ATIVO;
        this.tipoUsuario = TipoUsuario.USUARIO;
    }

    public Usuario(String nome, String senha, String email, String telefone, TipoUsuario tipoUsuario) {
        this.nome = nome;
        this.senha = senha;
        this.email = email;
        this.telefone = telefone;
        this.status = Status.ATIVO;
        this.tipoUsuario = tipoUsuario;
    }

    public boolean isAdm() {
        return tipoUsuario == TipoUsuario.ADM;
    }

    // Perfil de ADM só pode ser visto por ADM (ou pelo próprio ADM).
    // Perfil de usuário comum pode ser visto por qualquer usuário logado.
    public boolean podeSerVistoPor(Usuario quem) {
        if (quem == null) {
            return false;
        }
        if (quem.isAdm() || quem.id.equals(this.id)) {
            return true;
        }
        return !this.isAdm();
    }

    // Só o próprio usuário ou um ADM pode editar/remover esta conta.
    public boolean podeSerAlteradoPor(Usuario quem) {
        if (quem == null) {
            return false;
        }
        return quem.isAdm() || quem.id.equals(this.id);
    }
}
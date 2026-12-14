package models;

import play.data.binding.NoBinding;
import play.data.validation.InPast;
import play.data.validation.MinSize;
import play.data.validation.Required;
import play.db.jpa.Model;

import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.ManyToOne;
import java.util.Date;

@Entity
public class Objeto extends Model {

    @Required(message = "Informe o nome do objeto.")
    @MinSize(value = 4, message = "O nome do objeto deve ter pelo menos 4 caracteres.")
    public String nome;

    @Required(message = "Informe a descrição do objeto.")
    @MinSize(value = 10, message = "A descrição deve ter pelo menos 10 caracteres. Conte um pouco mais sobre o objeto.")
    public String descricao;

    @Required(message = "Informe o local onde o objeto foi encontrado ou perdido.")
    @MinSize(value = 10, message = "O local deve ter pelo menos 10 caracteres. Ex: Biblioteca, perto das mesas.")
    public String local;

    @InPast(message = "A data não pode estar no futuro.")
    public Date dataAchado;

    // Nome do arquivo da foto (o arquivo fica na pasta data/fotos). Nulo = objeto sem foto.
    // @NoBinding: o nome do arquivo é definido só pelo servidor, nunca pelo formulário.
    @NoBinding
    public String fotoArquivo;

    // Exclusão lógica (ATIVO / INATIVO).
    // @NoBinding: impede que alguém mude este campo mexendo no formulário.
    @NoBinding
    @Enumerated(EnumType.STRING)
    public Status status;

    // Situação do objeto: ACHADO, PERDIDO ou DEVOLVIDO
    @Required(message = "Escolha a situação do objeto.")
    @Enumerated(EnumType.STRING)
    public StatusObjeto statusObjeto;

    // Dono do registro. Também protegido contra alteração pelo formulário.
    @NoBinding
    @ManyToOne
    public Usuario usuario;

    public Objeto() {
        this.status = Status.ATIVO;
        this.statusObjeto = StatusObjeto.ACHADO;
    }

    public boolean temFoto() {
        return fotoArquivo != null && !fotoArquivo.isEmpty();
    }

    // Regra única de permissão: só o dono do objeto ou um ADM pode editar/remover/devolver.
    // Controllers e views usam este mesmo método.
    public boolean podeSerGerenciadoPor(Usuario quem) {
        if (quem == null) {
            return false;
        }
        if (quem.isAdm()) {
            return true;
        }
        return usuario != null && usuario.id.equals(quem.id);
    }

    public void devolver() {
        this.statusObjeto = StatusObjeto.DEVOLVIDO;
        this.save();
    }
}
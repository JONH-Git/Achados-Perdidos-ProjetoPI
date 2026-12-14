package controllers;

import models.Objeto;
import models.Status;
import models.StatusObjeto;
import models.Usuario;
import play.Play;
import play.data.validation.Valid;
import play.data.validation.Validation;
import play.mvc.Controller;
import play.mvc.With;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

@With(Secure.class)
public class Objetos extends Controller {

    // Foto: tamanho máximo permitido (2 MB)
    private static final long TAMANHO_MAXIMO_FOTO = 2 * 1024 * 1024;

    public static void form() {
        render();
    }

    public static void salvar(@Valid Objeto objeto, File foto, boolean removerFoto) {
        Usuario usuarioLogado = Secure.usuarioLogado();
        boolean novo = (objeto.id == null);

        // Edição: só o dono do objeto ou um ADM pode alterar
        if (!novo && (objeto.status != Status.ATIVO || !objeto.podeSerGerenciadoPor(usuarioLogado))) {
            objeto.refresh(); // descarta qualquer alteração que veio do formulário
            flash.error("Você não tem permissão para alterar este objeto!");
            listar(null, null);
        }

        // Um objeto novo não pode nascer como "devolvido"
        if (novo && objeto.statusObjeto == StatusObjeto.DEVOLVIDO) {
            Validation.addError("objeto.statusObjeto", "Um objeto novo não pode começar como devolvido");
        }

        // A foto é opcional. Se foi enviada, confere o tamanho e se é mesmo uma imagem
        boolean temFoto = (foto != null && foto.length() > 0);
        String formato = null;
        if (temFoto) {
            if (foto.length() > TAMANHO_MAXIMO_FOTO) {
                Validation.addError("foto", "A foto deve ter no máximo 2 MB.");
            } else {
                formato = detectarFormato(foto);
                if (formato == null) {
                    Validation.addError("foto", "O arquivo escolhido não é uma imagem válida. Use JPG, PNG ou GIF.");
                }
            }
        }

        if (Validation.hasErrors()) {
            flash.now("error", "Falha ao salvar o objeto!");
            renderTemplate("Objetos/form.html", objeto);
        }

        // O dono só é definido no cadastro; na edição (feita pelo dono ou por um ADM) ele não muda
        if (novo) {
            objeto.usuario = usuarioLogado;
        }

        // Foto: guarda a nova, ou remove a atual se o usuário marcou a opção de remover
        String fotoAntiga = objeto.fotoArquivo;
        if (temFoto) {
            try {
                objeto.fotoArquivo = guardarFoto(foto, formato);
            } catch (IOException e) {
                Validation.addError("foto", "Não foi possível guardar a foto. Tente novamente.");
                flash.now("error", "Falha ao salvar o objeto!");
                renderTemplate("Objetos/form.html", objeto);
            }
        } else if (removerFoto) {
            objeto.fotoArquivo = null;
        }

        objeto.save();

        // Só apaga o arquivo da foto antiga depois que o objeto foi salvo
        if (fotoAntiga != null && !fotoAntiga.equals(objeto.fotoArquivo)) {
            apagarFoto(fotoAntiga);
        }

        if (novo) {
            flash.success("Objeto registrado com sucesso!");
            listar(null, null);
        }

        flash.success("Objeto atualizado com sucesso!");
        detalhar(objeto.id);
    }

    // Lista completa (carregamento normal da página)
    public static void listar(String filtro, StatusObjeto statusObjeto) {
        List<Objeto> objetos = buscar(filtro, statusObjeto);
        Usuario usuarioLogado = Secure.usuarioLogado();

        render(objetos, usuarioLogado, filtro, statusObjeto);
    }

    // Chamado pelo ajax: devolve só a tabela (Objetos/tabela.html), sem a página inteira
    public static void filtrar(String filtro, StatusObjeto statusObjeto) {
        List<Objeto> objetos = buscar(filtro, statusObjeto);
        Usuario usuarioLogado = Secure.usuarioLogado();

        renderTemplate("Objetos/tabela.html", objetos, usuarioLogado);
    }

    // "Perfil" do objeto: qualquer usuário logado pode ver; os botões só aparecem para o dono ou ADM
    public static void detalhar(Long id) {
        Usuario usuarioLogado = Secure.usuarioLogado();
        Objeto objeto = Objeto.find("id = ?1 and status = ?2", id, Status.ATIVO).first();

        if (objeto == null) {
            flash.error("Objeto não encontrado!");
            listar(null, null);
        }

        // O dono só aparece (com link e telefone) se este usuário puder ver o perfil dele
        boolean donoVisivel = objeto.usuario != null
                && objeto.usuario.status == Status.ATIVO
                && objeto.usuario.podeSerVistoPor(usuarioLogado);

        render(objeto, usuarioLogado, donoVisivel);
    }

    // Entrega a imagem da foto (usada pelo <img> da página de detalhes). Exige login, como a página.
    // A URL usa o nome do arquivo, então quando a foto é trocada o endereço muda e o navegador não mostra a antiga.
    public static void foto(String arquivo) {
        Objeto objeto = Objeto.find("fotoArquivo = ?1 and status = ?2", arquivo, Status.ATIVO).first();

        if (objeto == null || !objeto.temFoto()) {
            notFound();
        }

        File imagem = new File(pastaFotos(), objeto.fotoArquivo);

        if (!imagem.exists()) {
            notFound();
        }

        renderBinary(imagem);
    }

    public static void devolver(Long id) {
        Usuario usuarioLogado = Secure.usuarioLogado();
        Objeto objeto = Objeto.find("id = ?1 and status = ?2", id, Status.ATIVO).first();

        if (objeto == null) {
            flash.error("Objeto não encontrado!");
        } else if (!objeto.podeSerGerenciadoPor(usuarioLogado)) {
            flash.error("Você não tem permissão para devolver este objeto!");
        } else if (objeto.statusObjeto == StatusObjeto.DEVOLVIDO) {
            flash.put("info", "Este objeto já foi devolvido.");
        } else {
            objeto.devolver();
            flash.success("Objeto marcado como devolvido!");
        }

        listar(null, null);
    }

    public static void editar(Long id) {
        Usuario usuarioLogado = Secure.usuarioLogado();
        Objeto objeto = Objeto.find("id = ?1 and status = ?2", id, Status.ATIVO).first();

        if (objeto == null) {
            flash.error("Objeto não encontrado!");
            listar(null, null);
        }

        if (!objeto.podeSerGerenciadoPor(usuarioLogado)) {
            flash.error("Você não tem permissão para editar este objeto!");
            listar(null, null);
        }

        renderTemplate("Objetos/form.html", objeto);
    }

    public static void remover(Long id) {
        Usuario usuarioLogado = Secure.usuarioLogado();
        Objeto objeto = Objeto.find("id = ?1 and status = ?2", id, Status.ATIVO).first();

        if (objeto == null) {
            flash.error("Objeto não encontrado!");
            listar(null, null);
        }

        if (!objeto.podeSerGerenciadoPor(usuarioLogado)) {
            flash.error("Você não tem permissão para remover este objeto!");
            listar(null, null);
        }

        // Exclusão lógica: o registro (e a foto) continuam guardados, só deixa de aparecer
        objeto.status = Status.INATIVO;
        objeto.save();

        flash.put("info", "Objeto removido com sucesso!");
        listar(null, null);
    }

    // Monta a consulta conforme os filtros que foram preenchidos (nome e/ou status do objeto)
    private static List<Objeto> buscar(String filtro, StatusObjeto statusObjeto) {
        String consulta = "status = ?1";
        List<Object> parametros = new ArrayList<Object>();
        parametros.add(Status.ATIVO);

        if (filtro != null && !filtro.trim().isEmpty()) {
            parametros.add("%" + filtro.trim().toLowerCase() + "%");
            consulta += " and lower(nome) like ?" + parametros.size();
        }

        if (statusObjeto != null) {
            parametros.add(statusObjeto);
            consulta += " and statusObjeto = ?" + parametros.size();
        }

        consulta += " order by id desc";

        return Objeto.find(consulta, parametros.toArray()).fetch();
    }

    // ===== Métodos de apoio para a foto =====

    // Pasta onde as fotos ficam guardadas (fora da pasta public, só o controller entrega)
    private static File pastaFotos() {
        return Play.getFile("data/fotos");
    }

    // Copia a foto enviada para a pasta de fotos com um nome gerado pelo sistema.
    // O nome original do arquivo nunca é usado, então ninguém consegue escolher onde gravar.
    private static String guardarFoto(File origem, String extensao) throws IOException {
        File pasta = pastaFotos();
        pasta.mkdirs();

        String nome = UUID.randomUUID().toString() + "." + extensao;
        Files.copy(origem.toPath(), new File(pasta, nome).toPath());
        return nome;
    }

    private static void apagarFoto(String nome) {
        if (nome != null) {
            new File(pastaFotos(), nome).delete();
        }
    }

    // Descobre o formato olhando o conteúdo do arquivo (e não o nome dele).
    // Devolve "jpg", "png" ou "gif"; devolve null se não for uma imagem desses tipos.
    private static String detectarFormato(File arquivo) {
        try {
            ImageInputStream entrada = ImageIO.createImageInputStream(arquivo);
            if (entrada == null) {
                return null;
            }
            try {
                Iterator<ImageReader> leitores = ImageIO.getImageReaders(entrada);
                if (!leitores.hasNext()) {
                    return null;
                }
                ImageReader leitor = leitores.next();
                String formato = leitor.getFormatName().toLowerCase();
                leitor.dispose();

                if (formato.equals("jpeg")) {
                    return "jpg";
                }
                if (formato.equals("png") || formato.equals("gif")) {
                    return formato;
                }
                return null;
            } finally {
                entrada.close();
            }
        } catch (IOException e) {
            return null;
        }
    }
}
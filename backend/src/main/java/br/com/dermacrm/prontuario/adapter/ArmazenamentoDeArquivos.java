package br.com.dermacrm.prontuario.adapter;

/**
 * Bucket privado de arquivos clínicos. O navegador nunca recebe a chave nem acesso direto: só uma URL
 * assinada que expira em 5 minutos.
 */
public interface ArmazenamentoDeArquivos {

    void guardar(String chave, byte[] conteudo, String tipoConteudo);

    String urlTemporaria(String chave);

    /** Como {@link #urlTemporaria(String)}, mas o S3 responde como download de PDF com este nome. */
    String urlDeDownload(String chave, String nomeDoArquivo, String tipoConteudo);

    byte[] ler(String chave);

    /** Objeto do bucket como a listagem o vê. */
    record Objeto(String chave, long tamanhoBytes, java.time.Instant modificadoEm) {
    }

    /** Todos os objetos cuja chave começa com o prefixo. */
    java.util.List<Objeto> listar(String prefixo);

    void remover(String chave);
}

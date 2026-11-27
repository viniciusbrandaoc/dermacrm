package br.com.dermacrm.prontuario.adapter;

/**
 * Bucket privado de arquivos clínicos. O navegador nunca recebe a chave nem acesso direto: só uma URL
 * assinada que expira em 5 minutos.
 */
public interface ArmazenamentoDeArquivos {

    void guardar(String chave, byte[] conteudo, String tipoConteudo);

    String urlTemporaria(String chave);

    byte[] ler(String chave);
}

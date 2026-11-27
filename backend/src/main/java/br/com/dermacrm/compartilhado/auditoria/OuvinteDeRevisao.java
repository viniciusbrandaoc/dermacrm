package br.com.dermacrm.compartilhado.auditoria;

import br.com.dermacrm.compartilhado.seguranca.UsuarioAtual;
import org.hibernate.envers.RevisionListener;

/** Grava na revisão quem alterou (vazio em operação de sistema, como o seed). */
public class OuvinteDeRevisao implements RevisionListener {

    @Override
    public void newRevision(Object revisao) {
        UsuarioAtual.talvez().ifPresent(u -> ((Revisao) revisao).setUsuarioId(u.id()));
    }
}

package br.com.dermacrm.administracao.service;

import br.com.dermacrm.administracao.domain.Clinica;
import br.com.dermacrm.administracao.domain.ParametroClinica;
import br.com.dermacrm.administracao.domain.ParametroConhecido;
import br.com.dermacrm.administracao.repository.ClinicaRepository;
import br.com.dermacrm.administracao.repository.ParametroClinicaRepository;
import br.com.dermacrm.compartilhado.seguranca.UsuarioAtual;
import br.com.dermacrm.compartilhado.web.Erros;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Dados da clínica do usuário e seus parâmetros. A clínica vem sempre do token. */
@Service
@Transactional
public class ClinicaService {

    public record Parametro(String chave, String valor, String padrao, String descricao) {
    }

    private final ClinicaRepository clinicas;
    private final ParametroClinicaRepository parametros;

    ClinicaService(ClinicaRepository clinicas, ParametroClinicaRepository parametros) {
        this.clinicas = clinicas;
        this.parametros = parametros;
    }

    @Transactional(readOnly = true)
    public Clinica atual() {
        return clinicas.findById(UsuarioAtual.obrigatorio().clinicaId())
                .orElseThrow(() -> new Erros.NaoEncontrado("Clínica"));
    }

    public Clinica atualizar(String nome, String cnpj, String telefone, String email, String dpoNome,
            String dpoEmail) {
        Clinica c = atual();
        c.atualizar(nome, cnpj, telefone, email, dpoNome, dpoEmail);
        return c;
    }

    @Transactional(readOnly = true)
    public List<Parametro> parametros() {
        Map<String, String> gravados = parametros.findAll().stream()
                .collect(Collectors.toMap(ParametroClinica::getChave, ParametroClinica::getValor));
        return Arrays.stream(ParametroConhecido.values())
                .map(p -> new Parametro(p.chave(), gravados.getOrDefault(p.chave(), p.padrao()), p.padrao(),
                        p.descricao()))
                .toList();
    }

    public Parametro alterarParametro(String chave, String valor) {
        ParametroConhecido conhecido = ParametroConhecido.porChave(chave)
                .orElseThrow(() -> new Erros.NaoEncontrado("Parâmetro"));
        if (!conhecido.aceita(valor)) {
            throw new Erros.RegraViolada("valor-invalido", "Valor inválido para " + chave + ".");
        }
        parametros.findByChave(chave).ifPresentOrElse(p -> p.alterar(valor),
                () -> parametros.save(new ParametroClinica(chave, valor)));
        return new Parametro(chave, valor, conhecido.padrao(), conhecido.descricao());
    }
}

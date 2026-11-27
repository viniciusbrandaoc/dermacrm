package br.com.dermacrm.pacientes.service;

import br.com.dermacrm.compartilhado.seguranca.Cifrador;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.pacientes.domain.Cpf;
import br.com.dermacrm.pacientes.domain.Paciente;
import br.com.dermacrm.pacientes.repository.PacienteRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cadastro de pacientes. Busca por nome, CPF (pelo hash, sem decifrar nada) ou telefone. Tudo já
 * filtrado pela clínica do usuário.
 */
@Service
@Transactional
public class PacienteService {

    private final PacienteRepository pacientes;
    private final Cifrador cifrador;
    private final Clock relogio;

    PacienteService(PacienteRepository pacientes, Cifrador cifrador, Clock relogio) {
        this.pacientes = pacientes;
        this.cifrador = cifrador;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public Page<Paciente> buscar(String busca, boolean incluirInativos, int pagina, int tamanho) {
        String termo = "";
        String telefone = "";
        String cpfHash = "";
        String b = busca == null ? "" : busca.trim();
        String digitos = b.replaceAll("\\D", "");
        if (!b.isEmpty()) {
            if (digitos.length() == 11 && Cpf.valido(digitos) && b.matches("^[\\d.\\-\\s]+$")) {
                cpfHash = cifrador.hashDeBusca(digitos);
            } else if (digitos.length() >= 4 && b.matches("^[\\d()+\\-\\s]+$")) {
                telefone = "%" + digitos + "%";
            } else {
                termo = "%" + b.toLowerCase() + "%";
            }
        }
        return pacientes.buscar(termo, telefone, cpfHash, incluirInativos, PageRequest.of(Math.max(0, pagina), Math
                .clamp(tamanho, 1, 100)));
    }

    @Transactional(readOnly = true)
    public Paciente obter(UUID id) {
        return pacientes.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Paciente"));
    }

    public Paciente criar(Paciente.Dados dados, String cpf) {
        String[] c = cpfCifradoEHash(cpf, new UUID(0, 0));
        return pacientes.save(validar(() -> new Paciente(dados, c[0], c[1], relogio.instant())));
    }

    public Paciente atualizar(UUID id, Paciente.Dados dados, String cpf) {
        Paciente p = obter(id);
        String[] c = cpfCifradoEHash(cpf, id);
        validar(() -> {
            p.aplicar(dados, c[0], c[1], relogio.instant());
            return p;
        });
        return p;
    }

    public String cpfDe(Paciente p) {
        return p.getCpfCifrado() == null ? null : Cpf.de(cifrador.decifrar(p.getCpfCifrado())).formatado();
    }

    /** CPF é opcional (bebês, estrangeiros), mas quando informado é válido e único na clínica. */
    private String[] cpfCifradoEHash(String cpf, UUID id) {
        if (cpf == null || cpf.isBlank()) {
            return new String[]{null, null};
        }
        if (!Cpf.valido(cpf)) {
            throw new Erros.RegraViolada("cpf-invalido", "CPF inválido.");
        }
        String digitos = Cpf.de(cpf).digitos();
        String hash = cifrador.hashDeBusca(digitos);
        if (pacientes.existsByCpfHashAndIdNot(hash, id)) {
            throw new Erros.Conflito("cpf-em-uso", "Já existe um paciente com este CPF.");
        }
        return new String[]{cifrador.cifrar(digitos), hash};
    }

    private static Paciente validar(java.util.function.Supplier<Paciente> bloco) {
        try {
            return bloco.get();
        } catch (IllegalArgumentException e) {
            throw new Erros.RegraViolada("dados-invalidos", e.getMessage() + ".");
        }
    }
}

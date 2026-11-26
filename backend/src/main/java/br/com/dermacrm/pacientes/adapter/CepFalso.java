package br.com.dermacrm.pacientes.adapter;

import java.util.Map;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Implementação falsa para testes e demo sem internet: alguns CEPs fictícios conhecidos. */
@Component
@ConditionalOnProperty(name = "dermacrm.integracoes.viacep", havingValue = "falso")
class CepFalso implements ConsultaCep {

    private static final Map<String, Endereco> CEPS = Map.of(
            "70390000", new Endereco("70390000", "SHCS Quadra 103", "Asa Sul", "Brasília", "DF"),
            "71900000", new Endereco("71900000", "Avenida das Araucárias", "Águas Claras", "Brasília", "DF"),
            "01310100", new Endereco("01310100", "Avenida Paulista", "Bela Vista", "São Paulo", "SP"));

    @Override
    public Optional<Endereco> buscar(String cep) {
        return Optional.ofNullable(CEPS.get(cep));
    }
}

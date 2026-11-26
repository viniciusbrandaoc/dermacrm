package br.com.dermacrm.pacientes.adapter;

import java.util.Optional;

/** Endereço a partir do CEP (ViaCEP, seção 5.2), atrás de adaptador para trocar de fornecedor. */
public interface ConsultaCep {

    record Endereco(String cep, String logradouro, String bairro, String cidade, String uf) {
    }

    Optional<Endereco> buscar(String cep);
}

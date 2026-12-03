package br.com.dermacrm.prontuario.service;

import br.com.dermacrm.compartilhado.dominio.LinhaDeExportacao;
import br.com.dermacrm.prontuario.ProntuarioApi;
import br.com.dermacrm.prontuario.repository.AnamneseRepository;
import br.com.dermacrm.prontuario.repository.AtestadoRepository;
import br.com.dermacrm.prontuario.repository.EvolucaoRepository;
import br.com.dermacrm.prontuario.repository.FotoClinicaRepository;
import br.com.dermacrm.prontuario.repository.LaudoRepository;
import br.com.dermacrm.prontuario.repository.LesaoRepository;
import br.com.dermacrm.prontuario.repository.ReceitaRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ProntuarioApiImpl implements ProntuarioApi {

    private final AnamneseRepository anamneses;
    private final EvolucaoRepository evolucoes;
    private final LesaoRepository lesoes;
    private final FotoClinicaRepository fotos;
    private final ReceitaRepository receitas;
    private final AtestadoRepository atestados;
    private final LaudoRepository laudos;

    ProntuarioApiImpl(AnamneseRepository anamneses, EvolucaoRepository evolucoes, LesaoRepository lesoes,
            FotoClinicaRepository fotos, ReceitaRepository receitas, AtestadoRepository atestados,
            LaudoRepository laudos) {
        this.anamneses = anamneses;
        this.evolucoes = evolucoes;
        this.lesoes = lesoes;
        this.fotos = fotos;
        this.receitas = receitas;
        this.atestados = atestados;
        this.laudos = laudos;
    }

    @Override
    public Map<String, List<Map<String, Object>>> dadosDoTitular(UUID pacienteId) {
        Map<String, List<Map<String, Object>>> secoes = new LinkedHashMap<>();
        secoes.put("anamnese", anamneses.findByPacienteId(pacienteId).stream()
                .map(a -> LinhaDeExportacao.de("id", a.getId(), "dados", a.getDados())).toList());
        secoes.put("evolucoes", evolucoes.findByPacienteIdOrderByCriadoEmDesc(pacienteId).stream()
                .map(e -> LinhaDeExportacao.de("id", e.getId(), "status", e.getStatus(), "queixa", e.getQueixa(),
                        "exameFisico", e.getExameFisico(), "hipoteseCid", e.getHipoteseCid(), "hipoteseDescricao",
                        e.getHipoteseDescricao(), "conduta", e.getConduta(), "prescricao", e.getPrescricao(),
                        "assinadaEm", e.getAssinadaEm(), "invalidadaEm", e.getInvalidadaEm(), "motivoInvalidacao",
                        e.getMotivoInvalidacao()))
                .toList());
        secoes.put("lesoes", lesoes.findByPacienteIdOrderByCriadoEm(pacienteId).stream()
                .map(l -> LinhaDeExportacao.de("id", l.getId(), "vista", l.getVista(), "regiao", l.getRegiao(),
                        "descricao", l.getDescricao(), "situacao", l.getSituacao()))
                .toList());
        secoes.put("fotos", fotos.findByPacienteId(pacienteId).stream()
                .map(f -> LinhaDeExportacao.de("id", f.getId(), "lesaoId", f.getLesaoId(), "tipo", f.getTipo(),
                        "tiradaEm", f.getTiradaEm(), "largura", f.getLargura(), "altura", f.getAltura(),
                        "tamanhoBytes", f.getTamanhoBytes(), "observacao", f.getObservacao()))
                .toList());
        secoes.put("receitas", receitas.findByPacienteIdOrderByEmitidaEmDesc(pacienteId).stream()
                .map(r -> LinhaDeExportacao.de("id", r.getId(), "emitidaEm", r.getEmitidaEm(), "itens", r.getItens(),
                        "observacao", r.getObservacao()))
                .toList());
        secoes.put("atestados", atestados.findByPacienteIdOrderByEmitidoEmDesc(pacienteId).stream()
                .map(a -> LinhaDeExportacao.de("id", a.getId(), "emitidoEm", a.getEmitidoEm(), "diasAfastamento", a
                        .getDiasAfastamento(), "data", a.getDataAtestado(), "cid", a.getCid(), "observacao",
                        a
                                .getObservacao()))
                .toList());
        secoes.put("laudos", laudos.findByPacienteIdOrderByCriadoEmDesc(pacienteId).stream()
                .map(l -> LinhaDeExportacao.de("id", l.getId(), "titulo", l.getTitulo(), "tamanhoBytes", l
                        .getTamanhoBytes(), "enviadoEm", l.getCriadoEm()))
                .toList());
        return secoes;
    }
}

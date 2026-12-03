import { createBrowserRouter, type RouteObject } from 'react-router';
import { Shell } from '@/app/layout/Shell';
import { PaginaInicial } from '@/app/PaginaInicial';
import { RotaProtegida } from '@/app/RotaProtegida';
import { PaginaAuditoria } from '@/features/admin/PaginaAuditoria';
import { PaginaClinica } from '@/features/admin/PaginaClinica';
import { PaginaAgenda } from '@/features/agenda/PaginaAgenda';
import { PaginaEquipamentos } from '@/features/admin/PaginaEquipamentos';
import { PaginaParametros } from '@/features/admin/PaginaParametros';
import { PaginaSalas } from '@/features/admin/PaginaSalas';
import { PaginaUnidades } from '@/features/admin/PaginaUnidades';
import { PaginaUsuarios } from '@/features/admin/PaginaUsuarios';
import { PaginaLgpd } from '@/features/lgpd/PaginaLgpd';
import { PaginaLeads } from '@/features/leads/PaginaLeads';
import { PaginaMensagens } from '@/features/mensagens/PaginaMensagens';
import { PaginaCampanhas } from '@/features/relacionamento/PaginaCampanhas';
import { PaginaRelacionamento } from '@/features/relacionamento/PaginaRelacionamento';
import { PaginaEntrar } from '@/features/auth/PaginaEntrar';
import { PaginaFinanceiro } from '@/features/financeiro/PaginaFinanceiro';
import { PaginaProcedimentos } from '@/features/procedimentos/PaginaProcedimentos';
import { PaginaProntuario } from '@/features/prontuario/PaginaProntuario';
import { PaginaPaciente } from '@/features/pacientes/PaginaPaciente';
import { PaginaPacientes } from '@/features/pacientes/PaginaPacientes';
import { PaginaEsqueciSenha, PaginaRedefinirSenha } from '@/features/auth/PaginasSenha';

export const definicaoDeRotas: RouteObject[] = [
  { path: '/entrar', element: <PaginaEntrar /> },
  { path: '/esqueci-senha', element: <PaginaEsqueciSenha /> },
  { path: '/redefinir-senha', element: <PaginaRedefinirSenha /> },
  {
    path: '/',
    element: (
      <RotaProtegida>
        <Shell />
      </RotaProtegida>
    ),
    children: [
      { index: true, element: <PaginaInicial /> },
      {
        path: 'agenda',
        element: (
          <RotaProtegida permissao="AGENDA_LER">
            <PaginaAgenda />
          </RotaProtegida>
        ),
      },
      {
        path: 'pacientes',
        element: (
          <RotaProtegida permissao="PACIENTE_LER">
            <PaginaPacientes />
          </RotaProtegida>
        ),
      },
      {
        path: 'pacientes/:id',
        element: (
          <RotaProtegida permissao="PACIENTE_LER">
            <PaginaPaciente />
          </RotaProtegida>
        ),
      },
      {
        path: 'pacientes/:id/prontuario',
        element: (
          <RotaProtegida permissao={['PRONTUARIO_LER', 'PRONTUARIO_LER_LIMITADO']}>
            <PaginaProntuario />
          </RotaProtegida>
        ),
      },
      {
        path: 'procedimentos',
        element: (
          <RotaProtegida permissao="CATALOGO_LER">
            <PaginaProcedimentos />
          </RotaProtegida>
        ),
      },
      {
        path: 'leads',
        element: (
          <RotaProtegida permissao="LEAD_LER">
            <PaginaLeads />
          </RotaProtegida>
        ),
      },
      {
        path: 'financeiro',
        element: (
          <RotaProtegida permissao={['ORCAMENTO_LER', 'COBRANCA_LER', 'FINANCEIRO_LER']}>
            <PaginaFinanceiro />
          </RotaProtegida>
        ),
      },
      {
        path: 'mensagens',
        element: (
          <RotaProtegida permissao="LEAD_LER">
            <RotaProtegida permissao="PACIENTE_LER">
              <PaginaMensagens />
            </RotaProtegida>
          </RotaProtegida>
        ),
      },
      {
        path: 'relacionamento',
        element: (
          <RotaProtegida permissao="LEAD_LER">
            <RotaProtegida permissao="PACIENTE_LER">
              <PaginaRelacionamento />
            </RotaProtegida>
          </RotaProtegida>
        ),
      },
      {
        path: 'campanhas',
        element: (
          <RotaProtegida permissao="LEAD_LER">
            <PaginaCampanhas />
          </RotaProtegida>
        ),
      },
      {
        path: 'admin/clinica',
        element: (
          <RotaProtegida permissao="CLINICA_EDITAR">
            <PaginaClinica />
          </RotaProtegida>
        ),
      },
      {
        path: 'admin/unidades',
        element: (
          <RotaProtegida permissao="ESTRUTURA_EDITAR">
            <PaginaUnidades />
          </RotaProtegida>
        ),
      },
      {
        path: 'admin/salas',
        element: (
          <RotaProtegida permissao="ESTRUTURA_EDITAR">
            <PaginaSalas />
          </RotaProtegida>
        ),
      },
      {
        path: 'admin/equipamentos',
        element: (
          <RotaProtegida permissao="ESTRUTURA_EDITAR">
            <PaginaEquipamentos />
          </RotaProtegida>
        ),
      },
      {
        path: 'admin/usuarios',
        element: (
          <RotaProtegida permissao="USUARIO_LER">
            <PaginaUsuarios />
          </RotaProtegida>
        ),
      },
      {
        path: 'admin/parametros',
        element: (
          <RotaProtegida permissao="PARAMETRO_LER">
            <PaginaParametros />
          </RotaProtegida>
        ),
      },
      {
        path: 'admin/lgpd',
        element: (
          <RotaProtegida permissao="LGPD_ADMINISTRAR">
            <PaginaLgpd />
          </RotaProtegida>
        ),
      },
      {
        path: 'admin/auditoria',
        element: (
          <RotaProtegida permissao="AUDITORIA_LER">
            <PaginaAuditoria />
          </RotaProtegida>
        ),
      },
    ],
  },
];

export const criarRoteador = () => createBrowserRouter(definicaoDeRotas);

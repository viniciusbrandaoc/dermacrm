import {
  Building2,
  CalendarDays,
  Contact,
  DoorOpen,
  Heart,
  Megaphone,
  Home,
  MessageSquare,
  Target,
  Syringe,
  Wallet,
  ScrollText,
  ShieldCheck,
  Settings,
  Stethoscope,
  Users,
  Zap,
} from 'lucide-react';
import type { Permissao } from '@/stores/sessao';

export type GrupoDoMenu = 'Atendimento' | 'Gestão';

export type ItemDoMenu = {
  grupo: GrupoDoMenu;
  para: string;
  rotulo: string;
  icone: typeof Home;
  permissao?: Permissao;
  /** Segunda permissão exigida junto com a primeira (a API também exige as duas). */
  tambem?: Permissao;
};

export const GRUPOS_DO_MENU: GrupoDoMenu[] = ['Atendimento', 'Gestão'];

/** Itens do menu e a permissão que cada um exige (só experiência: quem decide é a API). */
export const ITENS_DO_MENU: ItemDoMenu[] = [
  { para: '/', grupo: 'Atendimento', rotulo: 'Início', icone: Home },
  { para: '/agenda', grupo: 'Atendimento', rotulo: 'Agenda', icone: CalendarDays, permissao: 'AGENDA_LER' },
  {
    para: '/pacientes',
    grupo: 'Atendimento',
    rotulo: 'Pacientes',
    icone: Contact,
    permissao: 'PACIENTE_LER',
  },
  {
    para: '/procedimentos',
    grupo: 'Atendimento',
    rotulo: 'Procedimentos',
    icone: Syringe,
    permissao: 'CATALOGO_LER',
  },
  { para: '/financeiro', grupo: 'Gestão', rotulo: 'Financeiro', icone: Wallet, permissao: 'ORCAMENTO_LER' },
  { para: '/leads', grupo: 'Atendimento', rotulo: 'Leads', icone: Target, permissao: 'LEAD_LER' },
  {
    para: '/mensagens',
    grupo: 'Atendimento',
    rotulo: 'Mensagens',
    icone: MessageSquare,
    permissao: 'LEAD_LER',
    tambem: 'PACIENTE_LER',
  },
  {
    para: '/relacionamento',
    grupo: 'Atendimento',
    rotulo: 'Relacionamento',
    icone: Heart,
    permissao: 'LEAD_LER',
    tambem: 'PACIENTE_LER',
  },
  { para: '/campanhas', grupo: 'Atendimento', rotulo: 'Campanhas', icone: Megaphone, permissao: 'LEAD_LER' },
  {
    para: '/admin/clinica',
    grupo: 'Gestão',
    rotulo: 'Clínica',
    icone: Stethoscope,
    permissao: 'CLINICA_EDITAR',
  },
  {
    para: '/admin/unidades',
    grupo: 'Gestão',
    rotulo: 'Unidades',
    icone: Building2,
    permissao: 'ESTRUTURA_EDITAR',
  },
  { para: '/admin/salas', grupo: 'Gestão', rotulo: 'Salas', icone: DoorOpen, permissao: 'ESTRUTURA_EDITAR' },
  {
    para: '/admin/equipamentos',
    grupo: 'Gestão',
    rotulo: 'Equipamentos',
    icone: Zap,
    permissao: 'ESTRUTURA_EDITAR',
  },
  { para: '/admin/usuarios', grupo: 'Gestão', rotulo: 'Usuários', icone: Users, permissao: 'USUARIO_LER' },
  {
    para: '/admin/parametros',
    grupo: 'Gestão',
    rotulo: 'Parâmetros',
    icone: Settings,
    permissao: 'PARAMETRO_LER',
  },
  {
    para: '/admin/auditoria',
    grupo: 'Gestão',
    rotulo: 'Auditoria',
    icone: ScrollText,
    permissao: 'AUDITORIA_LER',
  },
  { para: '/admin/lgpd', grupo: 'Gestão', rotulo: 'LGPD', icone: ShieldCheck, permissao: 'LGPD_ADMINISTRAR' },
];

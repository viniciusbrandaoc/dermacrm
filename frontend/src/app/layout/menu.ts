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

export type ItemDoMenu = {
  para: string;
  rotulo: string;
  icone: typeof Home;
  permissao?: Permissao;
  /** Segunda permissão exigida junto com a primeira (a API também exige as duas). */
  tambem?: Permissao;
};

/** Itens do menu e a permissão que cada um exige (só experiência: quem decide é a API). */
export const ITENS_DO_MENU: ItemDoMenu[] = [
  { para: '/', rotulo: 'Início', icone: Home },
  { para: '/agenda', rotulo: 'Agenda', icone: CalendarDays, permissao: 'AGENDA_LER' },
  { para: '/pacientes', rotulo: 'Pacientes', icone: Contact, permissao: 'PACIENTE_LER' },
  { para: '/procedimentos', rotulo: 'Procedimentos', icone: Syringe, permissao: 'CATALOGO_LER' },
  { para: '/financeiro', rotulo: 'Financeiro', icone: Wallet, permissao: 'ORCAMENTO_LER' },
  { para: '/leads', rotulo: 'Leads', icone: Target, permissao: 'LEAD_LER' },
  {
    para: '/mensagens',
    rotulo: 'Mensagens',
    icone: MessageSquare,
    permissao: 'LEAD_LER',
    tambem: 'PACIENTE_LER',
  },
  {
    para: '/relacionamento',
    rotulo: 'Relacionamento',
    icone: Heart,
    permissao: 'LEAD_LER',
    tambem: 'PACIENTE_LER',
  },
  { para: '/campanhas', rotulo: 'Campanhas', icone: Megaphone, permissao: 'LEAD_LER' },
  { para: '/admin/clinica', rotulo: 'Clínica', icone: Stethoscope, permissao: 'CLINICA_EDITAR' },
  { para: '/admin/unidades', rotulo: 'Unidades', icone: Building2, permissao: 'ESTRUTURA_EDITAR' },
  { para: '/admin/salas', rotulo: 'Salas', icone: DoorOpen, permissao: 'ESTRUTURA_EDITAR' },
  { para: '/admin/equipamentos', rotulo: 'Equipamentos', icone: Zap, permissao: 'ESTRUTURA_EDITAR' },
  { para: '/admin/usuarios', rotulo: 'Usuários', icone: Users, permissao: 'USUARIO_LER' },
  { para: '/admin/parametros', rotulo: 'Parâmetros', icone: Settings, permissao: 'PARAMETRO_LER' },
  { para: '/admin/auditoria', rotulo: 'Auditoria', icone: ScrollText, permissao: 'AUDITORIA_LER' },
  { para: '/admin/lgpd', rotulo: 'LGPD', icone: ShieldCheck, permissao: 'LGPD_ADMINISTRAR' },
];

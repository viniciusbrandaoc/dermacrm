import {
  Building2,
  CalendarDays,
  Contact,
  DoorOpen,
  Home,
  Wallet,
  Syringe,
  ScrollText,
  Settings,
  Stethoscope,
  Users,
  Zap,
} from 'lucide-react';
import type { Permissao } from '@/stores/sessao';

export type ItemDoMenu = { para: string; rotulo: string; icone: typeof Home; permissao?: Permissao };

/** Itens do menu e a permissão que cada um exige (só experiência: quem decide é a API). */
export const ITENS_DO_MENU: ItemDoMenu[] = [
  { para: '/', rotulo: 'Início', icone: Home },
  { para: '/agenda', rotulo: 'Agenda', icone: CalendarDays, permissao: 'AGENDA_LER' },
  { para: '/pacientes', rotulo: 'Pacientes', icone: Contact, permissao: 'PACIENTE_LER' },
  { para: '/procedimentos', rotulo: 'Procedimentos', icone: Syringe, permissao: 'CATALOGO_LER' },
  { para: '/financeiro', rotulo: 'Financeiro', icone: Wallet, permissao: 'ORCAMENTO_LER' },
  { para: '/admin/clinica', rotulo: 'Clínica', icone: Stethoscope, permissao: 'CLINICA_EDITAR' },
  { para: '/admin/unidades', rotulo: 'Unidades', icone: Building2, permissao: 'ESTRUTURA_EDITAR' },
  { para: '/admin/salas', rotulo: 'Salas', icone: DoorOpen, permissao: 'ESTRUTURA_EDITAR' },
  { para: '/admin/equipamentos', rotulo: 'Equipamentos', icone: Zap, permissao: 'ESTRUTURA_EDITAR' },
  { para: '/admin/usuarios', rotulo: 'Usuários', icone: Users, permissao: 'USUARIO_LER' },
  { para: '/admin/parametros', rotulo: 'Parâmetros', icone: Settings, permissao: 'PARAMETRO_LER' },
  { para: '/admin/auditoria', rotulo: 'Auditoria', icone: ScrollText, permissao: 'AUDITORIA_LER' },
];

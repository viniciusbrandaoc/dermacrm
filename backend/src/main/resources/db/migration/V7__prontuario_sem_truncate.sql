-- Revisão de segurança da fase 3: TRUNCATE não dispara o trigger de DELETE. Também é recusado.
CREATE TRIGGER tg_anamnese_sem_truncate BEFORE TRUNCATE ON anamnese FOR EACH STATEMENT EXECUTE FUNCTION prontuario_sem_exclusao();
CREATE TRIGGER tg_evolucao_sem_truncate BEFORE TRUNCATE ON evolucao FOR EACH STATEMENT EXECUTE FUNCTION prontuario_sem_exclusao();
CREATE TRIGGER tg_lesao_sem_truncate BEFORE TRUNCATE ON lesao FOR EACH STATEMENT EXECUTE FUNCTION prontuario_sem_exclusao();
CREATE TRIGGER tg_foto_sem_truncate BEFORE TRUNCATE ON foto_clinica FOR EACH STATEMENT EXECUTE FUNCTION prontuario_sem_exclusao();

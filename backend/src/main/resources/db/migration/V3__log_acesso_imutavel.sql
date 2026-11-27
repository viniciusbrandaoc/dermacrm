-- Revisão de segurança da fase 1: a trilha de acesso não se altera nem se apaga, nem por SQL direto.
CREATE FUNCTION log_acesso_imutavel() RETURNS trigger AS
$$
BEGIN
    RAISE EXCEPTION 'log_acesso é imutável';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER tg_log_acesso_imutavel
    BEFORE UPDATE OR DELETE
    ON log_acesso
    FOR EACH ROW
EXECUTE FUNCTION log_acesso_imutavel();

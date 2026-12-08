-- Um item da folha por descrição e usuário (sem diferenciar maiúsculas nem espaços nas pontas).
-- TipoItemService.validarDescricaoUnica dá a mensagem; o índice segura gravações simultâneas.
CREATE UNIQUE INDEX IF NOT EXISTS uk_tipo_itens_usuario_descricao
    ON tipo_itens (usuario, lower(trim(descricao)));

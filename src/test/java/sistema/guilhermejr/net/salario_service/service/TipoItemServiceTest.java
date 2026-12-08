package sistema.guilhermejr.net.salario_service.service;

import net.guilhermejr.seguranca.jwt.AuthenticationCurrentUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sistema.guilhermejr.net.salario_service.api.mapper.TipoItemMapper;
import sistema.guilhermejr.net.salario_service.api.request.TipoItemRequest;
import sistema.guilhermejr.net.salario_service.domain.entity.TipoItem;
import sistema.guilhermejr.net.salario_service.domain.repository.ItemRepository;
import sistema.guilhermejr.net.salario_service.domain.repository.TipoItemRepository;
import sistema.guilhermejr.net.salario_service.exception.ExceptionDefault;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TipoItemServiceTest {

    private static final UUID USUARIO = UUID.randomUUID();

    private TipoItemRepository tipoItemRepository;
    private TipoItemMapper tipoItemMapper;
    private TipoItemService service;

    @BeforeEach
    void setUp() {
        tipoItemRepository = mock(TipoItemRepository.class);
        tipoItemMapper = mock(TipoItemMapper.class);
        AuthenticationCurrentUserService auth = mock(AuthenticationCurrentUserService.class, RETURNS_DEEP_STUBS);
        when(auth.getCurrentUser().getId()).thenReturn(USUARIO);
        service = new TipoItemService(tipoItemRepository, mock(ItemRepository.class), tipoItemMapper, auth);
        when(tipoItemRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private TipoItem existente(long id, char tipo, boolean ativo) {
        return TipoItem.builder().id(id).descricao("HE EN 50% + FN").tipo(tipo).ativo(ativo).usuario(USUARIO).build();
    }

    private TipoItemRequest request(String descricao, char tipo) {
        return TipoItemRequest.builder().descricao(descricao).tipo(tipo).build();
    }

    @Test
    void inserirRecusaDescricaoQueJaExiste() {
        when(tipoItemRepository.findAllComMesmaDescricao(USUARIO, " he en 50% + fn "))
                .thenReturn(List.of(existente(66, 'P', true)));

        assertThatThrownBy(() -> service.inserir(request(" he en 50% + fn ", 'P')))
                .isInstanceOf(ExceptionDefault.class)
                .hasMessage("Já existe o provento \"HE EN 50% + FN\".");
        verify(tipoItemRepository, never()).save(any());
    }

    @Test
    void inserirAvisaQuandoOExistenteEstaDesativado() {
        when(tipoItemRepository.findAllComMesmaDescricao(USUARIO, "HE EN 50% + FN"))
                .thenReturn(List.of(existente(66, 'D', false)));

        assertThatThrownBy(() -> service.inserir(request("HE EN 50% + FN", 'P')))
                .isInstanceOf(ExceptionDefault.class)
                .hasMessageContaining("desconto")
                .hasMessageContaining("reative-o");
    }

    @Test
    void inserirGravaDescricaoSemEspacosNasPontas() {
        when(tipoItemRepository.findAllComMesmaDescricao(any(), any())).thenReturn(List.of());
        when(tipoItemMapper.mapObject(any(TipoItemRequest.class)))
                .thenAnswer(i -> TipoItem.builder().descricao(((TipoItemRequest) i.getArgument(0)).getDescricao()).tipo('P').build());

        service.inserir(request("  NOVO ITEM  ", 'P'));

        verify(tipoItemRepository).save(argThat(t -> t.getDescricao().equals("NOVO ITEM") && t.getUsuario().equals(USUARIO)));
    }

    @Test
    void atualizarAceitaManterAPropriaDescricao() {
        TipoItem item = existente(66, 'P', true);
        when(tipoItemRepository.findByIdAndUsuario(66L, USUARIO)).thenReturn(Optional.of(item));
        when(tipoItemRepository.findAllComMesmaDescricao(USUARIO, "HE EN 50% + FN")).thenReturn(List.of(item));

        service.atualizar(66L, request("HE EN 50% + FN", 'P'));

        verify(tipoItemRepository).save(item);
    }

    @Test
    void atualizarRecusaDescricaoDeOutroItem() {
        when(tipoItemRepository.findByIdAndUsuario(70L, USUARIO)).thenReturn(Optional.of(existente(70, 'P', true)));
        when(tipoItemRepository.findAllComMesmaDescricao(USUARIO, "HE EN 50% + FN"))
                .thenReturn(List.of(existente(66, 'P', true)));

        assertThatThrownBy(() -> service.atualizar(70L, request("HE EN 50% + FN", 'P')))
                .isInstanceOf(ExceptionDefault.class);
        verify(tipoItemRepository, never()).save(any());
    }
}
